package io.github.aevorineon.atlantafxpuls.controls;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.*;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.Node;
import javafx.scene.input.KeyCode;
import javafx.scene.shape.SVGPath;
import javafx.scene.shape.Rectangle;
import javafx.scene.image.*;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;

/**
 * 本地队列与拖放目标；实际传输由宿主应用明确提供。
 * 控件和选择器在 JavaFX 应用线程上调用。用户传入的传输
 * 工厂及确认函数须及时返回，进度回调和完成状态
 * 可从任意线程报告。没有宿主传输实现时，本类不会上传。
 */
public final class Upload extends VBox {
    public enum Status { READY, QUEUED, CHECKING, RUNNING, COMPLETE, FAILED, CANCELED }
    public enum ListType { TEXT, PICTURE, PICTURE_CARD }
    public enum RejectReason { LIMIT, SIZE, TYPE, DUPLICATE, UNREADABLE, REMOVAL_BLOCKED }
    public enum ExceedPolicy { REJECT, REPLACE_SINGLE }
    public enum QueueAction { ADD, CONTROLLED, REPLACE, REMOVE, CLEAR }
    public enum RemovalDenial { VETO, BUSY, APPROVAL_ERROR }
    public record QueueChange(QueueAction action, List<Entry> before, List<Entry> after) {
        public QueueChange { before = List.copyOf(before); after = List.copyOf(after); }
    }
    public record RemovalRejection(Entry entry, RemovalDenial reason) {}
    public record Rejection(Path path, RejectReason reason) {}
    public record UploadTask(CompletionStage<Void> result, Runnable cancel) {
        public UploadTask { Objects.requireNonNull(result); }
    }
    @FunctionalInterface public interface CancellableUploader {
        UploadTask upload(Path path, DoubleConsumer progress);
    }
    @FunctionalInterface public interface ProgressUploader {
        CompletionStage<Void> upload(Path path, DoubleConsumer progress);
    }
    public static final class Entry {
        private final Path path;
        private final long size;
        private final ReadOnlyObjectWrapper<Status> status=new ReadOnlyObjectWrapper<>(this,"status",Status.READY);
        private final ReadOnlyDoubleWrapper progress=new ReadOnlyDoubleWrapper(this,"progress",-1);
        private final ReadOnlyObjectWrapper<Throwable> failure=new ReadOnlyObjectWrapper<>(this,"failure");
        private final javafx.beans.property.ReadOnlyBooleanWrapper cancellable=new javafx.beans.property.ReadOnlyBooleanWrapper(this,"cancellable");
        private final javafx.beans.property.ReadOnlyBooleanWrapper awaitingRemoval=new javafx.beans.property.ReadOnlyBooleanWrapper(this,"awaitingRemoval");
        private Runnable cancellation;
        private long attempt;
        private Entry(Path path,long size) { this.path=path; this.size=size; }
        public Path getPath() { return path; }
        public long getSize() { return size; }
        public double getProgress() { return progress.get(); }
        public ReadOnlyDoubleProperty progressProperty() { return progress.getReadOnlyProperty(); }
        public Throwable getFailure() { return failure.get(); }
        public ReadOnlyObjectProperty<Throwable> failureProperty() { return failure.getReadOnlyProperty(); }
        public boolean isCancellable() { return cancellable.get(); }
        public javafx.beans.property.ReadOnlyBooleanProperty cancellableProperty() { return cancellable.getReadOnlyProperty(); }
        public boolean isAwaitingRemoval() { return awaitingRemoval.get(); }
        public javafx.beans.property.ReadOnlyBooleanProperty awaitingRemovalProperty() { return awaitingRemoval.getReadOnlyProperty(); }
        public Status getStatus() { return status.get(); }
        public ReadOnlyObjectProperty<Status> statusProperty() { return status.getReadOnlyProperty(); }
    }
    private static final PseudoClass DRAGGING=PseudoClass.getPseudoClass("dragging");
    private final ObservableList<Entry> entries=FXCollections.observableArrayList();
    private final ObservableList<Entry> readonly=FXCollections.unmodifiableObservableList(entries);
    private final ListView<Entry> list=new ListView<>(entries);
    private final Node cloud=icon("M5 20 H19 A5 5 0 0 0 20 10 A8 8 0 0 0 5 9 A5.5 5.5 0 0 0 5 20 M12 17 V9 M8 13 L12 9 L16 13","puls-upload-cloud");
    private final Label message=new Label("点击选择，或将文件拖到这里");
    private final Button upload=new Button("提交");
    private final Button choose=new Button("选择文件");
    private final Button cardAdd=new Button("＋\n选择文件");
    private final FlowPane cards=new FlowPane(9,9);
    private final ScrollPane cardScroll=new ScrollPane(cards);
    private final ObservableList<Entry> queueView=readonly;
    private final LinkedHashSet<Entry> waiting=new LinkedHashSet<>();
    private final javafx.beans.property.ReadOnlyObjectWrapper<ListType> listType=
        new javafx.beans.property.ReadOnlyObjectWrapper<>(this,"listType",ListType.TEXT);
    private Function<Entry,CompletionStage<Boolean>> preflight;
    private Consumer<Entry> onStatusChanged;
    private Consumer<Entry> onPreview;
    private long previewRequest;
    private Consumer<QueueChange> onQueueChanged;
    private Consumer<RemovalRejection> onRemovalRejected;
    private Function<Entry,CompletionStage<Boolean>> removalCheck;
    private final Map<Entry,CompletableFuture<Boolean>> removalPending=new IdentityHashMap<>();
    private ExceedPolicy exceedPolicy=ExceedPolicy.REJECT;
    private int drainPauses;
    private boolean showFileList=true;
    private boolean draining;
    private int parallelism=Integer.MAX_VALUE;
    private int cardCount=24;
    private final FileChooser picker=new FileChooser();
    private Predicate<Path> accept=path -> true;
    private CancellableUploader uploader;
    private Predicate<Entry> beforeUpload=entry -> true;
    private Predicate<Entry> beforeRemove=entry -> true;
    private Consumer<List<Rejection>> onRejected;
    private boolean automatic;
    private boolean multiple=true;
    private boolean dragEnabled=true;
    private long maxBytes=Long.MAX_VALUE;
    private int maxFiles=Integer.MAX_VALUE;

    public Upload() {
        super(8);
        getStyleClass().add("puls-upload");
        message.setWrapText(true);
        choose.setId("puls-upload-choose");
        upload.setId("puls-upload-submit");
        message.getStyleClass().add("puls-upload-description");
        choose.setOnAction(e -> chooseFiles());
        upload.setOnAction(e -> submit());
        cardAdd.getStyleClass().add("puls-upload-card-add");
        cardAdd.setAccessibleText("选择文件");
        cardAdd.setOnAction(e -> chooseFiles());
        cards.getStyleClass().add("puls-upload-cards");
        cardScroll.setFitToWidth(true);
        cardScroll.setPrefViewportHeight(190);
        cardScroll.getStyleClass().add("puls-upload-card-scroll");
        upload.setDisable(true);
        picker.setTitle("选择文件");
        var operations=new FlowPane(7,7,choose,upload);
        operations.getStyleClass().add("puls-upload-operations");
        var drop=new VBox(8,cloud,message,operations);
        drop.setAlignment(Pos.CENTER);
        drop.setPickOnBounds(true);
        drop.setOnMouseClicked(e -> {
            if (dragEnabled && e.getButton()==javafx.scene.input.MouseButton.PRIMARY &&
                (e.getTarget()==drop || e.getTarget()==cloud || e.getTarget()==message)) chooseFiles();
        });
        drop.getStyleClass().add("puls-upload-drop");
        drop.setOnDragOver(e -> {
            if (dragEnabled && e.getDragboard().hasFiles()) { e.acceptTransferModes(TransferMode.COPY); drop.pseudoClassStateChanged(DRAGGING,true); e.consume(); }
        });
        drop.setOnDragExited(e -> drop.pseudoClassStateChanged(DRAGGING,false));
        drop.setOnDragDropped(e -> {
            if (!dragEnabled) { e.setDropCompleted(false); e.consume(); return; }
            var files=e.getDragboard().getFiles();
            boolean changed=addFiles(files.stream().map(java.io.File::toPath).toList())>0;
            e.setDropCompleted(changed);
            drop.pseudoClassStateChanged(DRAGGING,false);
            e.consume();
        });
        list.setPrefHeight(125);
        list.setFixedCellSize(30);
        list.getStyleClass().add("puls-upload-file-list");
        list.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED,e -> {
            if (e.getCode()==KeyCode.DELETE && e.getTarget() instanceof Node target && !(target instanceof Button)) {
                var entry=list.getFocusModel().getFocusedItem();
                if (entry!=null) { requestRemove(entry); e.consume(); }
            }
        });
        list.setPlaceholder(new Label("无待处理文件"));
        list.setAccessibleText("文件队列");
        list.setCellFactory(owner -> new EntryCell());
        entries.addListener((ListChangeListener<Entry>) change -> {
            updateSubmit();
            if (getListType()==ListType.PICTURE_CARD && showFileList) rebuildCards();
        });
        listType.addListener(o -> presentList());
        getChildren().addAll(drop,list,cardScroll);
        presentList();
    }
    public ObservableList<Entry> getEntries() { return queueView; }
    public ListType getListType() { return listType.get(); }
    public ReadOnlyObjectProperty<ListType> listTypeProperty() { return listType.getReadOnlyProperty(); }
    public void setListType(ListType type) { listType.set(Objects.requireNonNull(type)); }
    public void setShowFileList(boolean show) { showFileList=show; presentList(); }
    public void setParallelism(int limit) {
        if (limit<1) throw new IllegalArgumentException("Parallelism must be positive");
        parallelism=limit; drain();
    }
    public void setBeforeUploadAsync(Function<Entry,CompletionStage<Boolean>> check) { preflight=check; }
    public void setOnStatusChanged(Consumer<Entry> listener) { onStatusChanged=listener; }
    private Function<Entry,Node> thumbnailFactory;

    /** 图片缩略图的宿主工厂，每次返回一个新节点。 */
    public void setThumbnailFactory(Function<Entry,Node> factory) {
        thumbnailFactory=factory; list.refresh();
        if (getListType()==ListType.PICTURE_CARD && showFileList) rebuildCards();
    }
    private Node thumbnail(Entry entry,int size) {
        if (thumbnailFactory==null) return UploadImages.artwork(entry,size);
        return Objects.requireNonNull(thumbnailFactory.apply(entry),"缩略图工厂返回空值");
    }
    /** 后台扫描目录，并在 FX 线程按普通队列规则添加。不跟随符号链接。 */
    public CompletionStage<Integer> addDirectory(Path directory,int maxDepth) {
        Objects.requireNonNull(directory);
        if (maxDepth<1 || maxDepth>8) throw new IllegalArgumentException("目录深度应在 1 到 8 之间");
        var added=new CompletableFuture<Integer>();
        CompletableFuture.supplyAsync(() -> {
            if (!Files.isDirectory(directory,LinkOption.NOFOLLOW_LINKS)) throw new IllegalArgumentException("不是可扫描的目录");
            try (var tree=Files.walk(directory,maxDepth)) {
                return tree.limit(2500).filter(path -> Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS)).limit(200).toList();
            } catch (java.io.IOException failure) { throw new CompletionException(failure); }
        }).whenComplete((paths,failure) -> Platform.runLater(() -> {
            if (failure!=null) { added.completeExceptionally(failure); return; }
            try { added.complete(addFiles(paths)); } catch (RuntimeException rejected) { added.completeExceptionally(rejected); }
        }));
        return added;
    }

    public void setOnPreview(Consumer<Entry> listener) { onPreview=listener; }
    public void preview(Entry entry) {
        if (entry==null || !entries.contains(entry)) return;
        if (onPreview!=null) { onPreview.accept(entry); return; }
        if (!UploadImages.mayPreview(entry)) return;
        long request=++previewRequest;
        var expectedScene=getScene();
        var owner=expectedScene==null?null:expectedScene.getWindow();
        UploadImages.load(entry,1100,result -> {
            // 异步解码返回时，已离开页面或被移除的条目不能重新打开预览。
            if (request!=previewRequest || getScene()!=expectedScene || !entries.contains(entry) ||
                owner!=null && !owner.isShowing()) return;
            if (result==null) {
                message.setText("文件不是受支持的图片或超出预览限制");
                return;
            }
            var viewer=new ImageViewPane(List.of(new ImageViewPane.Item(result,entry.path.getFileName().toString())));
            if (expectedScene!=null && (expectedScene.getRoot() instanceof StackPane ||
                expectedScene.getRoot() instanceof AnchorPane)) {
                viewer.showOverlay(owner);
                return;
            }
            // 非标准宿主不替换或移动页面节点；独立窗口仍然使用同一预览工具栏。
            var fallback=new javafx.stage.Stage(javafx.stage.StageStyle.UNDECORATED);
            if (owner!=null) {
                fallback.initOwner(owner);
                fallback.initModality(javafx.stage.Modality.WINDOW_MODAL);
            }
            fallback.setTitle("预览 · "+entry.path.getFileName());
            var host=new StackPane();
            host.getStyleClass().add("puls-upload-preview-host");
            var stageScene=new javafx.scene.Scene(host,700,470);
            if (expectedScene!=null) {
                stageScene.getStylesheets().setAll(expectedScene.getStylesheets());
                stageScene.setUserAgentStylesheet(expectedScene.getUserAgentStylesheet());
            }
            fallback.setScene(stageScene);
            fallback.setOnShown(event -> {
                if (viewer.showOverlay(host)) {
                    host.getChildren().addListener((ListChangeListener<Node>) change -> {
                        if (host.getChildren().isEmpty()) fallback.hide();
                    });
                } else {
                    fallback.hide();
                }
            });
            fallback.setOnHidden(event -> fallback.setScene(null));
            fallback.show();
        });
    }

    public ObservableList<FileChooser.ExtensionFilter> getExtensionFilters() { return picker.getExtensionFilters(); }
    public void setAccept(Predicate<Path> accept) { this.accept=Objects.requireNonNull(accept); }
    public void setMaxBytes(long bytes) {
        if (bytes<0) throw new IllegalArgumentException("maxBytes cannot be negative");
        maxBytes=bytes;
    }
    public void setMaxFiles(int files) {
        if (files<0) throw new IllegalArgumentException("maxFiles cannot be negative");
        maxFiles=files;
    }
    public void setUploader(Function<Path,CompletionStage<Void>> uploader) {
        setProgressUploader(uploader==null ? null : (path,ignored) -> uploader.apply(path));
    }
    /** 从任意线程报告 0 至 1 的进度；宿主负责传输和 I/O。 */
    public void setProgressUploader(ProgressUploader uploader) {
        setCancellableUploader(uploader==null?null:(path,progress) -> new UploadTask(uploader.upload(path,progress),null));
    }
    public void setCancellableUploader(CancellableUploader uploader) { this.uploader=uploader; updateSubmit(); }
    public void setBeforeUpload(Predicate<Entry> rule) { beforeUpload=Objects.requireNonNull(rule); }
    public void setBeforeRemove(Predicate<Entry> rule) { beforeRemove=Objects.requireNonNull(rule); }
    public void setOnRejected(Consumer<List<Rejection>> listener) { onRejected=listener; }
    public void setOnQueueChanged(Consumer<QueueChange> listener) { onQueueChanged=listener; }
    public void setOnRemovalRejected(Consumer<RemovalRejection> listener) { onRemovalRejected=listener; }
    /** 确认提供器在 FX 线程调用，须及时返回。 */
    public void setBeforeRemoveAsync(Function<Entry,CompletionStage<Boolean>> rule) { removalCheck=rule; }
    public void setExceedPolicy(ExceedPolicy value) { exceedPolicy=Objects.requireNonNull(value); }
    public ExceedPolicy getExceedPolicy() { return exceedPolicy; }
    public void setPickerLabel(String text) {
        choose.setText(Objects.requireNonNull(text));
        cardAdd.setText("＋\n"+text);
        cardAdd.setAccessibleText(text);
    }
    public void setSubmitButtonVisible(boolean show) { upload.setVisible(show); upload.setManaged(show); }
    public void setAutoUpload(boolean enabled) { automatic=enabled; }
    public void setMultiple(boolean enabled) { multiple=enabled; }
    public void setDragEnabled(boolean enabled) {
        dragEnabled=enabled;
        cloud.setVisible(enabled); cloud.setManaged(enabled);
        pseudoClassStateChanged(PseudoClass.getPseudoClass("picker-only"), !enabled);
        if (!enabled) {
            var target=lookup(".puls-upload-drop");
            if (target!=null) target.pseudoClassStateChanged(DRAGGING,false);
        }
    }
    private int limit() { return multiple?maxFiles:Math.min(maxFiles,1); }
    private void chooseFiles() {
        var owner=getScene()==null?null:getScene().getWindow();
        if (multiple) {
            var result=picker.showOpenMultipleDialog(owner);
            if (result!=null) addFiles(result.stream().map(java.io.File::toPath).toList());
        } else {
            var result=picker.showOpenDialog(owner);
            if (result!=null) addFiles(List.of(result.toPath()));
        }
    }
    public int addFiles(Collection<Path> files) {
        Objects.requireNonNull(files);
        if (exceedPolicy==ExceedPolicy.REPLACE_SINGLE && limit()==1 && !entries.isEmpty())
            return replaceSingle(files);
        var before=List.copyOf(entries);
        var next=new LinkedHashMap<Path,Entry>();
        for (var entry:entries) next.put(entry.path,entry);
        var rejected=new ArrayList<Rejection>();
        var added=new ArrayList<Entry>();
        for (var candidate:files) {
            Entry entry=tryAdd(next,normalize(candidate),rejected);
            if (entry!=null) added.add(entry);
        }
        if (!added.isEmpty()) {
            entries.addAll(added);
            if (automatic) enqueue(added);
        }
        publishChange(QueueAction.ADD,before);
        reportSelection(added.size(),rejected);
        updateSubmit();
        return added.size();
    }

    /** 选择无效或超限时，不丢弃现有封面。 */
    private int replaceSingle(Collection<Path> files) {
        var before=List.copyOf(entries);
        var rejected=new ArrayList<Rejection>();
        if (files.isEmpty()) return 0;
        var first=normalize(files.iterator().next());
        var validated=new LinkedHashMap<Path,Entry>();
        if (before.stream().anyMatch(entry -> entry.path.equals(first))) rejected.add(new Rejection(first,RejectReason.DUPLICATE));
        Entry replacement=rejected.isEmpty() ? tryAdd(validated,first,rejected) : null;
        if (replacement!=null && before.stream().anyMatch(entry -> busy(entry) || removalCheck!=null || !approveRemoval(entry))) {
            rejected.add(new Rejection(first,RejectReason.REMOVAL_BLOCKED));
            replacement=null;
        }
        boolean skipFirst=true;
        for (Path path:files) {
            if (skipFirst) skipFirst=false;
            else rejected.add(new Rejection(normalize(path),RejectReason.LIMIT));
        }
        if (replacement!=null) {
            entries.setAll(replacement);
            if (automatic) enqueue(List.of(replacement));
            publishChange(QueueAction.REPLACE,before);
        }
        reportSelection(replacement==null ? 0 : 1,rejected);
        return replacement==null ? 0 : 1;
    }

    /** 原子替换或重排路径，不启动上传，也不放弃应保留的尝试。 */
    public boolean setFiles(Collection<Path> files) {
        Objects.requireNonNull(files);
        var before=List.copyOf(entries);
        var next=new LinkedHashMap<Path,Entry>();
        var existing=new HashMap<Path,Entry>();
        for (var entry:before) existing.put(entry.path,entry);
        var rejected=new ArrayList<Rejection>();
        for (var candidate:files) {
            var path=normalize(candidate);
            if (next.containsKey(path)) { rejected.add(new Rejection(path,RejectReason.DUPLICATE)); continue; }
            var retained=existing.get(path);
            if (retained!=null && next.size()<limit()) next.put(path,retained);
            else tryAdd(next,path,rejected);
        }
        if (!rejected.isEmpty()) { reportSelection(0,rejected); return false; }
        for (var entry:before) if (!next.containsKey(entry.path) &&
            (busy(entry) || removalCheck!=null || !approveRemoval(entry))) {
            deny(entry,busy(entry) ? RemovalDenial.BUSY : RemovalDenial.VETO);
            return false;
        }
        if (!entries.equals(List.copyOf(next.values()))) entries.setAll(next.values());
        publishChange(QueueAction.CONTROLLED,before);
        reportSelection(entries.size(),rejected);
        return true;
    }
    private static Path normalize(Path path) { return path==null?null:path.toAbsolutePath().normalize(); }
    private Entry tryAdd(Map<Path,Entry> next,Path path,List<Rejection> rejected) {
        RejectReason error=null;
        if (path==null) error=RejectReason.UNREADABLE;
        else if (next.containsKey(path)) error=RejectReason.DUPLICATE;
        else if (next.size()>=limit()) error=RejectReason.LIMIT;
        else {
            try {
                if (!Files.isRegularFile(path) || !Files.isReadable(path)) error=RejectReason.UNREADABLE;
                else if (!accept.test(path)) error=RejectReason.TYPE;
                else {
                    long bytes=Files.size(path);
                    if (bytes>maxBytes) error=RejectReason.SIZE;
                    else {
                        var entry=new Entry(path,bytes);
                        next.put(path,entry);
                        return entry;
                    }
                }
            } catch (java.io.IOException | SecurityException skipped) { error=RejectReason.UNREADABLE; }
        }
        rejected.add(new Rejection(path,error));
        return null;
    }
    private void reportSelection(int added,List<Rejection> rejected) {
        message.setText("已加入 " + added + " 个文件" + (rejected.isEmpty() ? "" : "，未加入 " + rejected.size() + " 个"));
        if (!rejected.isEmpty()) notifyObserver(onRejected,List.copyOf(rejected));
    }
    private void publishChange(QueueAction action,List<Entry> before) {
        if (!before.equals(entries)) notifyObserver(onQueueChanged,new QueueChange(action,before,entries));
    }
    private void deny(Entry entry,RemovalDenial reason) {
        notifyObserver(onRemovalRejected,new RemovalRejection(entry,reason));
    }
    private boolean approveRemoval(Entry entry) {
        try { return beforeRemove.test(entry); }
        catch (RuntimeException error) { return false; }
    }
    public boolean remove(Entry entry) {
        if (entry==null || !entries.contains(entry)) return false;
        if (removalCheck!=null || !approveRemoval(entry)) { deny(entry,RemovalDenial.VETO); return false; }
        return removeApproved(entry,true);
    }
    private boolean removeApproved(Entry entry,boolean fire) {
        var before=List.copyOf(entries);
        if (busy(entry) && !abort(entry)) { deny(entry,RemovalDenial.BUSY); return false; }
        boolean removed=entries.remove(entry);
        if (fire && removed) publishChange(QueueAction.REMOVE,before);
        return removed;
    }

    /** 在应用作出决定前，反复调用会返回同一待处理请求。 */
    public CompletionStage<Boolean> requestRemove(Entry entry) {
        if (entry==null || !entries.contains(entry)) return CompletableFuture.completedFuture(false);
        var existing=removalPending.get(entry);
        if (existing!=null) return existing;
        if (removalCheck==null) return CompletableFuture.completedFuture(remove(entry));
        if (!approveRemoval(entry)) { deny(entry,RemovalDenial.VETO); return CompletableFuture.completedFuture(false); }
        var decision=new CompletableFuture<Boolean>();
        removalPending.put(entry,decision);
        entry.awaitingRemoval.set(true);
        try {
            Objects.requireNonNull(removalCheck.apply(entry)).whenComplete((allowed,failure) -> {
                Runnable settle=() -> {
                    if (!removalPending.remove(entry,decision)) return;
                    entry.awaitingRemoval.set(false);
                    try {
                        if (failure!=null) { deny(entry,RemovalDenial.APPROVAL_ERROR); decision.complete(false); }
                        else if (!Boolean.TRUE.equals(allowed)) { deny(entry,RemovalDenial.VETO); decision.complete(false); }
                        else decision.complete(entries.contains(entry) && removeApproved(entry,true));
                    } catch (RuntimeException error) { decision.completeExceptionally(error); }
                };
                if (Platform.isFxApplicationThread()) settle.run(); else Platform.runLater(settle);
            });
        } catch (RuntimeException failure) {
            removalPending.remove(entry,decision);
            entry.awaitingRemoval.set(false);
            decision.complete(false); deny(entry,RemovalDenial.APPROVAL_ERROR);
        }
        return decision;
    }
    public int clearFiles() {
        if (removalCheck!=null) return 0;
        var before=List.copyOf(entries);
        int count=0; boolean previous=draining; draining=true;
        try {
            for (var entry:before) {
                if (!approveRemoval(entry)) deny(entry,RemovalDenial.VETO);
                else if (removeApproved(entry,false)) count++;
            }
        } finally { draining=previous; drain(); }
        publishChange(QueueAction.CLEAR,before);
        return count;
    }

    /** 异步清空期间暂停启动队列；被拒绝移除的条目将保留。 */
    public CompletionStage<Integer> clearFilesAsync() {
        if (removalCheck==null) return CompletableFuture.completedFuture(clearFiles());
        drainPauses++;
        var decisions=List.copyOf(entries).stream().map(this::requestRemove).map(CompletionStage::toCompletableFuture).toList();
        return CompletableFuture.allOf(decisions.toArray(CompletableFuture[]::new)).handle((unused,failure) -> {
            drainPauses--; drain();
            return (int)decisions.stream().filter(f -> !f.isCompletedExceptionally() && Boolean.TRUE.equals(f.getNow(false))).count();
        });
    }
    private static boolean busy(Entry entry) {
        return entry.getStatus()==Status.RUNNING || entry.getStatus()==Status.CHECKING || entry.getStatus()==Status.QUEUED;
    }
    public boolean abort(Entry entry) {
        if (entry==null || !entries.contains(entry) || !busy(entry)) return false;
        if (entry.getStatus()==Status.RUNNING) {
            if (!entry.isCancellable()) return false;
            try { entry.cancellation.run(); } catch (RuntimeException failure) { entry.failure.set(failure); return false; }
        }
        waiting.remove(entry);
        entry.attempt++;
        entry.cancellation=null;
        entry.cancellable.set(false);
        status(entry,Status.CANCELED);
        drain();
        return true;
    }
    public int abort() {
        int stopped=0; boolean previous=draining; draining=true;
        try { for (var entry:List.copyOf(entries)) if (busy(entry) && abort(entry)) stopped++; }
        finally { draining=previous; drain(); }
        return stopped;
    }
    private static boolean eligible(Entry entry) {
        return switch (entry.getStatus()) { case READY, FAILED, CANCELED -> true; default -> false; };
    }
    public boolean retry(Entry entry) {
        if (entry==null || entry.getStatus()==Status.READY || !eligible(entry) || !entries.contains(entry) || uploader==null) return false;
        enqueue(List.of(entry)); return true;
    }
    public void submit() { enqueue(List.copyOf(entries)); }
    private void enqueue(Collection<Entry> items) {
        if (uploader==null) return;
        for (var entry:items) if (entries.contains(entry) && eligible(entry)) {
            waiting.add(entry);
            entry.failure.set(null);
            entry.progress.set(-1);
            status(entry,Status.QUEUED);
        }
        drain();
    }
    private void drain() {
        if (draining || drainPauses>0) return;
        draining=true;
        try {
            while (!waiting.isEmpty() && entries.stream().filter(e -> e.getStatus()==Status.RUNNING ||
                e.getStatus()==Status.CHECKING).count()<parallelism) {
                var entry=waiting.removeFirst();
                if (entries.contains(entry) && entry.getStatus()==Status.QUEUED) start(entry);
            }
        } finally { draining=false; updateSubmit(); }
    }
    private void start(Entry entry) {
        var action=uploader;
        long attempt=++entry.attempt;
        try {
            if (action==null || !beforeUpload.test(entry)) {
                settle(entry,attempt,new IllegalStateException("文件未通过提交前检查"));
                return;
            }
            if (entry.attempt!=attempt || !entries.contains(entry) || entry.getStatus()!=Status.QUEUED) return;
            var check=preflight;
            if (check!=null) {
                status(entry,Status.CHECKING);
                if (entry.attempt!=attempt) return;
                Objects.requireNonNull(check.apply(entry)).whenComplete((allowed,failure) -> {
                    Runnable resume=() -> {
                        if (entry.attempt!=attempt) return;
                        if (failure!=null || !Boolean.TRUE.equals(allowed))
                            settle(entry,attempt,failure!=null?failure:new IllegalStateException("文件未通过异步检查"));
                        else transfer(entry,attempt,action);
                    };
                    if (Platform.isFxApplicationThread()) resume.run(); else Platform.runLater(resume);
                });
            } else transfer(entry,attempt,action);
        } catch (RuntimeException failure) { settle(entry,attempt,failure); }
    }
    private void transfer(Entry entry,long attempt,CancellableUploader action) {
        if (entry.attempt!=attempt || !entries.contains(entry)) return;
        entry.cancellation=null; entry.cancellable.set(false);
        status(entry,Status.RUNNING);
            var queued=new java.util.concurrent.atomic.AtomicBoolean();
            var latest=new java.util.concurrent.atomic.AtomicLong(Double.doubleToLongBits(0));
            DoubleConsumer report=progress -> {
                if (!Double.isFinite(progress)) return;
                latest.accumulateAndGet(Double.doubleToLongBits(Math.clamp(progress,0,1)), Math::max);
                if (queued.compareAndSet(false,true)) Platform.runLater(() -> {
                    queued.set(false);
                    if (entry.attempt==attempt && entry.getStatus()==Status.RUNNING)
                        entry.progress.set(Math.max(entry.getProgress(),Double.longBitsToDouble(latest.get())));
                });
            };
        try {
            var task=Objects.requireNonNull(action.upload(entry.path,report));
            entry.cancellation=task.cancel();
            entry.cancellable.set(task.cancel()!=null);
            task.result().whenComplete((result,error) -> Platform.runLater(() -> settle(entry,attempt,error)));
        } catch (RuntimeException failure) { settle(entry,attempt,failure); }
        updateSubmit();
    }
    private void settle(Entry entry,long attempt,Throwable failure) {
        if (entry.attempt==attempt && entries.contains(entry)) {
            entry.cancellation=null; entry.cancellable.set(false);
            if (failure==null) entry.progress.set(1);
            entry.failure.set(failure);
            status(entry,failure==null?Status.COMPLETE:Status.FAILED);
        }
        drain();
    }
    private void status(Entry entry,Status next) {
        entry.status.set(next);
        notifyObserver(onStatusChanged,entry);
    }
    private static <T> void notifyObserver(Consumer<T> observer,T value) {
        if (observer==null) return;
        try { observer.accept(value); }
        catch(RuntimeException error) {
            Thread thread=Thread.currentThread();
            thread.getUncaughtExceptionHandler().uncaughtException(thread,error);
        }
    }
    private void updateSubmit() {
        upload.setDisable(uploader==null || entries.stream().noneMatch(Upload::eligible));
    }
    private void presentList() {
        boolean grid=getListType()==ListType.PICTURE_CARD;
        list.setVisible(showFileList && !grid); list.setManaged(list.isVisible());
        cardScroll.setVisible(showFileList && grid); cardScroll.setManaged(cardScroll.isVisible());
        list.setFixedCellSize(getListType()==ListType.PICTURE?60:30);
        if (grid && showFileList) rebuildCards(); else cards.getChildren().clear();
        list.refresh();
    }
    private void rebuildCards() {
        var nodes=new ArrayList<Node>();
        for (var entry:entries.stream().limit(cardCount).toList()) {
            var artwork=thumbnail(entry,148);
            var preview=new Button("",icon("M9 3 A6 6 0 1 0 9 15 A6 6 0 1 0 9 3 M13.5 13.5 L20 20","puls-upload-light-icon"));
            preview.getStyleClass().addAll("puls-upload-picture-trigger","puls-upload-card-action");
            preview.setAccessibleText("预览 "+entry.getPath().getFileName());
            preview.setOnAction(e -> preview(entry));
            var title=new Label(entry.path.getFileName().toString());
            title.setMaxWidth(122);
            title.getStyleClass().add("puls-upload-picture-title");
            title.visibleProperty().bind(entry.statusProperty().isNotEqualTo(Status.COMPLETE));
            title.managedProperty().bind(title.visibleProperty());
            var progress=new ProgressBar(); progress.setPrefWidth(106); progress.setMaxWidth(106);
            progress.progressProperty().bind(entry.progressProperty());
            progress.visibleProperty().bind(entry.statusProperty().isEqualTo(Status.RUNNING));
            progress.managedProperty().bind(progress.visibleProperty());
            var state=new Label(); state.getStyleClass().add("puls-upload-picture-state");
            state.textProperty().bind(javafx.beans.binding.Bindings.createStringBinding(
                () -> entry.isAwaitingRemoval() ? "等待移除许可" : statusText(entry.getStatus()),
                entry.awaitingRemovalProperty(),entry.statusProperty()));
            var remove=new Button("",icon("M4 6 H20 M9 6 V3 H15 V6 M6 6 L7 21 H17 L18 6 M10 10 V17 M14 10 V17","puls-upload-light-icon"));
            remove.getStyleClass().addAll("puls-upload-card-action","puls-upload-card-remove");
            remove.setAccessibleText("移除 "+title.getText());
            remove.disableProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(
                () -> entry.isAwaitingRemoval() || entry.getStatus()==Status.RUNNING && !entry.isCancellable(),
                entry.awaitingRemovalProperty(),entry.statusProperty(),entry.cancellableProperty()));
            remove.setOnAction(e -> requestRemove(entry));
            var action=new Button();
            action.textProperty().bind(entry.statusProperty().map(s -> busy(entry)?"取消":"重试"));
            action.visibleProperty().bind(javafx.beans.binding.Bindings.createBooleanBinding(() -> switch(entry.getStatus()) {
                case QUEUED, CHECKING, FAILED, CANCELED -> true;
                case RUNNING -> entry.isCancellable();
                default -> false;
            },entry.statusProperty(),entry.cancellableProperty()));
            action.managedProperty().bind(action.visibleProperty());
            action.setOnAction(e -> { if (busy(entry)) abort(entry); else retry(entry); });
            var controls=new HBox(6,preview,remove);
            controls.setAlignment(Pos.CENTER);
            controls.getStyleClass().add("puls-upload-picture-actions");
            var tick=icon("M0 5 L4 9 L11 2","puls-upload-corner-tick");
            StackPane.setAlignment(tick,Pos.TOP_RIGHT);
            StackPane.setMargin(tick,new javafx.geometry.Insets(7,8,0,0));
            var ribbon=new StackPane(icon("M0 0 H44 V44 Z","puls-upload-corner-fill"),tick);
            ribbon.getStyleClass().add("puls-upload-corner");
            ribbon.setMouseTransparent(true);
            ribbon.setPrefSize(44,44);
            ribbon.setMaxSize(44,44);
            var image=new StackPane(artwork,ribbon,controls);
            image.getStyleClass().add("puls-upload-picture-frame");
            image.setMinSize(148,148); image.setPrefSize(148,148); image.setMaxSize(148,148);
            var clip=new Rectangle(148,148); clip.setArcWidth(12); clip.setArcHeight(12); image.setClip(clip);
            StackPane.setAlignment(ribbon,Pos.TOP_RIGHT);
            StackPane.setAlignment(controls,Pos.CENTER);
            var reveal=image.hoverProperty().or(image.focusWithinProperty());
            ribbon.visibleProperty().bind(entry.statusProperty().isEqualTo(Status.COMPLETE)
                .and(entry.awaitingRemovalProperty().not()).and(reveal.not()));
            controls.opacityProperty().bind(reveal.map(on -> on?1.0:0.0));
            controls.mouseTransparentProperty().bind(reveal.not());
            state.visibleProperty().bind(entry.statusProperty().isNotEqualTo(Status.COMPLETE)
                .or(entry.awaitingRemovalProperty()));
            state.managedProperty().bind(state.visibleProperty());
            var tile=new VBox(5,image,title,state,progress,action);
            tile.setAlignment(Pos.TOP_CENTER); tile.getStyleClass().add("puls-upload-picture-card");
            nodes.add(tile);
        }
        nodes.add(cardAdd);
        if (entries.size()>cardCount) {
            var more=new Button("再显示 24 项");
            more.setOnAction(e -> { cardCount+=24; rebuildCards(); });
            nodes.add(more);
        }
        cards.getChildren().setAll(nodes);
    }
    // 本地矢量图形避免依赖特定字体，也不改变传输和移除审批行为。
    private static SVGPath icon(String path,String style) {
        var icon=new SVGPath();
        icon.setContent(path);
        icon.getStyleClass().add(style);
        icon.setMouseTransparent(true);
        return icon;
    }
    private static String statusText(Status status) {
        return switch(status) {
            case READY -> "等待"; case QUEUED -> "排队"; case CHECKING -> "检查中"; case RUNNING -> "处理中";
            case COMPLETE -> "完成"; case FAILED -> "失败"; case CANCELED -> "已取消";
        };
    }
    private final class EntryCell extends ListCell<Entry> {
        private final Label filename=new Label();
        private final Node paper=icon("M2 1 H9 L13 5 V16 H2 Z M9 1 V5 H13 M5 8 H10 M5 11 H10","puls-upload-file-icon");
        private final Label state=new Label();
        private final Button dismiss=new Button("",icon("M3 3 L11 11 M11 3 L3 11","puls-upload-remove-icon"));
        private final StackPane success=new StackPane(icon("M2 6 L5 9 L10 3","puls-upload-success-icon"));
        private final StackPane end=new StackPane(success,dismiss);
        private final Button preview=new Button();
        private final Button action=new Button();
        private final Region spacer=new Region();
        private final ProgressBar progressBar=new ProgressBar();
        private final HBox row=new HBox(7,preview,paper,filename,spacer,progressBar,state,action,end);
        private final javafx.beans.value.ChangeListener<Status> statusListener=(o,old,next) -> renderStatus(next);
        private Entry subscribed;
        private final javafx.beans.value.ChangeListener<Boolean> capability=(o,old,next) -> {
            if (subscribed!=null) renderStatus(subscribed.getStatus());
        };
        
        private EntryCell() {
            getStyleClass().add("puls-upload-file-cell");
            row.getStyleClass().add("puls-upload-file-row");
            end.getStyleClass().add("puls-upload-file-end");
            success.getStyleClass().add("puls-upload-file-success");
            success.setAccessibleText("上传成功");
            dismiss.getStyleClass().add("puls-upload-file-remove");
            // 虚拟列表会给未获键盘焦点的单元格标记 focused；只监听真正获得焦点的控件。
            var reveal=hoverProperty().or(dismiss.focusedProperty()).or(action.focusedProperty())
                .or(preview.focusedProperty()).or(focusedProperty().and(list.focusedProperty()));
            pseudoClassStateChanged(PseudoClass.getPseudoClass("file-action"),reveal.get());
            reveal.addListener((observable,old,value) ->
                pseudoClassStateChanged(PseudoClass.getPseudoClass("file-action"),value));
            dismiss.opacityProperty().bind(reveal.map(on -> on?1.0:0.0));
            dismiss.mouseTransparentProperty().bind(reveal.not());
            success.opacityProperty().bind(reveal.map(on -> on?0.0:1.0));
            row.setAlignment(Pos.CENTER_LEFT); HBox.setHgrow(spacer,Priority.ALWAYS);
            progressBar.setPrefWidth(76); progressBar.setMaxWidth(76);
            progressBar.setAccessibleText("上传进度");
            dismiss.setOnAction(e -> requestRemove(getItem()));
            preview.getStyleClass().add("puls-upload-picture-trigger");
            preview.setOnAction(e -> preview(getItem()));
            action.setOnAction(e -> {
                if (getItem()==null) return;
                if (busy(getItem())) abort(getItem());
                else retry(getItem());
            });
        }
        @Override protected void updateItem(Entry entry,boolean empty) {
            if (subscribed!=null) {
                subscribed.status.removeListener(statusListener);
                subscribed.cancellable.removeListener(capability);
                subscribed.awaitingRemoval.removeListener(capability);
            }
            progressBar.progressProperty().unbind();
            subscribed=null;
            super.updateItem(entry,empty);
            if (empty || entry==null) { preview.setGraphic(null); setGraphic(null); return; }
            subscribed=entry; entry.status.addListener(statusListener); entry.cancellable.addListener(capability);
            entry.awaitingRemoval.addListener(capability);
            progressBar.progressProperty().bind(entry.progressProperty());
            filename.setText(entry.path.getFileName().toString());
            boolean picture=getListType()==ListType.PICTURE;
            preview.setGraphic(picture?thumbnail(entry,36):null);
            preview.setVisible(picture); preview.setManaged(picture);
            paper.setVisible(!picture); paper.setManaged(!picture);
            preview.setAccessibleText("预览 "+filename.getText());
            dismiss.setAccessibleText("移除 " + filename.getText());
            renderStatus(entry.getStatus());
            setGraphic(row);
        }
        private void renderStatus(Status status) {
            var entry=getItem();
            state.setText(entry!=null && entry.isAwaitingRemoval() ? "待移除许可" : statusText(status));
            boolean complete=status==Status.COMPLETE && entry!=null && !entry.isAwaitingRemoval();
            success.setVisible(complete);
            state.setVisible(!complete); state.setManaged(!complete);
            boolean running=status==Status.RUNNING;
            boolean canAbort=status==Status.QUEUED || status==Status.CHECKING ||
                running && getItem()!=null && getItem().isCancellable();
            dismiss.setDisable(running && !canAbort || entry!=null && entry.isAwaitingRemoval());
            boolean showAction=canAbort || status==Status.FAILED || status==Status.CANCELED;
            action.setManaged(showAction); action.setVisible(showAction);
            action.setText(canAbort?"取消":"重试");
            progressBar.setManaged(status==Status.RUNNING);
            progressBar.setVisible(status==Status.RUNNING);
        }
    }
}
