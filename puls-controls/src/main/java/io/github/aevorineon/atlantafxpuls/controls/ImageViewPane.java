package io.github.aevorineon.atlantafxpuls.controls;
import java.util.*;
import javafx.beans.InvalidationListener;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.property.*;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.geometry.Pos;
import javafx.scene.input.MouseButton;
import javafx.stage.Window;
public final class ImageViewPane extends VBox {
 public record Item(Image image,String description){public Item{Objects.requireNonNull(image);Objects.requireNonNull(description);}}
 private final Label status=new Label(), count=new Label();
 private final AdminImageViewerCanvas canvas=new AdminImageViewerCanvas(status);
 private final ReadOnlyIntegerWrapper index=new ReadOnlyIntegerWrapper(-1);
 private List<Item> items=List.of(); private double zoom=1,x,y,gx,gy; private int rotation; private boolean fitted=true,mirrorX,mirrorY,overlayMode;
 private List<Button> overlayTools=List.of();
 private final InvalidationListener refresh=imageProperty->render();
 private final WeakInvalidationListener weakRefresh=new WeakInvalidationListener(refresh);
 private final Button prev=button("‹","上一张",()->show(getIndex()-1)),next=button("›","下一张",()->show(getIndex()+1)), in=button("+","放大",()->zoomBy(1.25)),out=button("−","缩小",()->zoomBy(.8)), turn=button("↻","旋转",this::rotateRight), fit=button("适应","适应窗口",this::resetView), actual=button("100%","原始大小",()->{fitted=false;zoom=1;x=y=0;render();});
 public ImageViewPane(List<Item> values){getStyleClass().add("ap-image-view");canvas.getStyleClass().add("ap-image-viewport");canvas.setMinSize(70,105);canvas.setPrefSize(420,245);VBox.setVgrow(canvas,Priority.ALWAYS);var row=new FlowPane(7,6,prev,count,next,out,in,fit,actual,turn);row.setAlignment(Pos.CENTER);row.getStyleClass().add("ap-image-commands");getChildren().addAll(canvas,row);status.setWrapText(true);setFocusTraversable(true);setAccessibleText("图像查看器");canvas.setOnMousePressed(e->{if(e.getButton()==MouseButton.PRIMARY){requestFocus();gx=e.getSceneX()-canvas.displayedPanX();gy=e.getSceneY()-canvas.displayedPanY();canvas.setDragging(usable());}});canvas.setOnMouseDragged(e->{if(e.isPrimaryButtonDown()&&usable()){x=e.getSceneX()-gx;y=e.getSceneY()-gy;render();}});canvas.setOnMouseReleased(e->canvas.setDragging(false));canvas.setOnScroll(e->{if((overlayMode||e.isShortcutDown())&&usable()&&e.getDeltaY()!=0){zoomBy(e.getDeltaY()>0?1.25:.8);e.consume();}});setOnKeyPressed(e->{if(e.getTarget()!=this)return;switch(e.getCode()){case LEFT->show(getIndex()-1);case RIGHT->show(getIndex()+1);case EQUALS,PLUS,ADD->zoomBy(1.25);case MINUS,SUBTRACT->zoomBy(.8);case HOME->resetView();case R->rotateRight();default->{return;}}e.consume();});setItems(values);}
 public int getIndex(){return index.get();} public ReadOnlyIntegerProperty indexProperty(){return index.getReadOnlyProperty();} public int getRotation(){return rotation;} public double getZoom(){return zoom;}
 public void setItems(List<Item> values){var copy=List.copyOf(values);observe(current(),false);items=copy;index.set(-1);if(copy.isEmpty())resetView();else show(0);}
 public boolean show(int i){if(i<0||i>=items.size())return false;if(i==getIndex())return true;observe(current(),false);index.set(i);observe(current(),true);canvas.setAccessibleText(items.get(i).description());resetView();return true;}
 public void resetView(){rotation=0;fitted=true;mirrorX=mirrorY=false;zoom=1;x=y=0;render();} public void rotateRight(){if(usable()){rotation=(rotation+90)%360;render();}}
 public void zoomBy(double scale){if(!Double.isFinite(scale)||scale<=0)throw new IllegalArgumentException("scale");if(usable()){zoom=Math.clamp(zoom*scale,.1,16);render();}}
 private Image current(){return getIndex()<0?null:items.get(getIndex()).image();} private boolean usable(){var im=current();return im!=null&&!im.isError()&&im.getWidth()>0&&im.getHeight()>0;}
 private void observe(Image image,boolean add){if(image==null)return;for(var p:List.of(image.progressProperty(),image.widthProperty(),image.heightProperty()))if(add)p.addListener(weakRefresh);else p.removeListener(weakRefresh);if(add)image.errorProperty().addListener(weakRefresh);else image.errorProperty().removeListener(weakRefresh);}
 private void render(){var im=current();boolean ready=usable();status.setText(im==null?"暂无图像":im.isError()?"无法解码此图像":"加载图像…");if(ready)canvas.setFrame(im,fitted,zoom,rotation,mirrorX,mirrorY,x,y);else canvas.clearImage();updateCount();prev.setDisable(getIndex()<=0);next.setDisable(getIndex()+1>=items.size());for(var b:List.of(in,out,turn,fit,actual))b.setDisable(!ready);overlayTools.forEach(b->b.setDisable(!ready));}
 private void updateCount() {
    var scale=canvas.displayedScale();
    count.setText((getIndex()+1)+" / "+items.size()+(overlayMode&&scale>0?" · "+Math.round(scale*100)+"%":""));
 }
 private static Button button(String text,String words,Runnable action){var b=new Button(text);b.setAccessibleText(words);b.setOnAction(e->action.run());return b;}

    /** 在可见 StackPane 内打开固定工具预览。 */
    public boolean showOverlay(StackPane host) { return showIn(Objects.requireNonNull(host,"host")); }

    /** 使用窗口根层；支持 StackPane 和 AnchorPane，不创建新窗口或移动宿主节点。 */
    public boolean showOverlay(Window owner) {
        if (owner==null || owner.getScene()==null) return false;
        var root=owner.getScene().getRoot();
        return root instanceof StackPane || root instanceof AnchorPane ? showIn((Pane)root) : false;
    }

    private boolean showIn(Pane host) {
        if (host.getScene() == null || host.getScene().getWindow() == null ||
            !host.getScene().getWindow().isShowing() || getIndex() < 0 ||
            host.getChildren().stream().anyMatch(ImagePreviewOverlay.class::isInstance)) return false;
        var overlay = new ImagePreviewOverlay(host);
        var viewer = new ImageViewPane(items);
        viewer.show(getIndex());
        viewer.configureOverlay(overlay);
        overlay.open(viewer);
        return true;
    }

    private void configureOverlay(ImagePreviewOverlay overlay) {
        overlayMode=true;
        status.getStyleClass().add("ap-image-empty-status");
        canvas.setOnMouseClicked(e -> {
            if (e.getButton()==MouseButton.PRIMARY && e.getClickCount()==2 && usable()) resetView();
        });
        var close = button("×", "关闭预览（Esc）", overlay::close);
        var rotateLeft = button("↶", "向左旋转", () -> {
            if (usable()) { rotation = Math.floorMod(rotation - 90, 360); render(); }
        });
        var flipX = button("↔", "水平翻转", () -> { if (usable()) { mirrorX = !mirrorX; render(); } });
        var flipY = button("↕", "垂直翻转", () -> { if (usable()) { mirrorY = !mirrorY; render(); } });
        var play = button("▷", "播放幻灯片", () -> {});
        var timer = new javafx.animation.Timeline(new javafx.animation.KeyFrame(javafx.util.Duration.seconds(5), e -> {
            if (items.size() > 1) show(Math.floorMod(getIndex() + 1, items.size()));
        }));
        timer.setCycleCount(javafx.animation.Animation.INDEFINITE);
        play.setDisable(items.size()<2);
        play.setOnAction(e -> {
            if (timer.getStatus() == javafx.animation.Animation.Status.RUNNING) {
                timer.stop(); icon(play, "play"); play.setAccessibleText("播放幻灯片");
            } else {
                timer.playFromStart(); icon(play, "pause"); play.setAccessibleText("停止幻灯片");
            }
            play.getTooltip().setText(play.getAccessibleText());
        });
        overlay.sceneProperty().addListener((p,oldScene,newScene) -> { if (newScene == null) timer.stop(); });
        close.setId("ap-image-close"); prev.setId("ap-image-previous"); next.setId("ap-image-next");
        close.getStyleClass().add("ap-image-close-action");
        PulsCloseButton.style(close);
        count.getStyleClass().add("ap-image-floating-status");
        count.setMinWidth(94); count.setPrefWidth(94); count.setMaxWidth(94);
        ((FlowPane) getChildren().get(1)).getChildren().clear();
        getChildren().clear();
        var order = List.of(prev,next,out,in,actual,fit,rotateLeft,turn,flipX,flipY,play,close);
        var icons = List.of("previous","next","zoom-out","zoom-in","actual","fit","undo","redo","horizontal","vertical","play","close");
        overlayTools=List.of(rotateLeft,flipX,flipY);
        for(int i=0;i<order.size();i++) {
            var b=order.get(i);
            b.getProperties().put("ap-media-focus-order", i);
            b.getStyleClass().add("ap-image-floating-button");
            b.setTooltip(new Tooltip(b.getAccessibleText()));
            icon(b,icons.get(i));
        }
        var toolbar=new FlowPane(3,3,prev,count,next,out,in,actual,fit,rotateLeft,turn,flipX,flipY,play,close);
        toolbar.setId("ap-image-command-rail");
        toolbar.setAlignment(Pos.CENTER);
        toolbar.getStyleClass().add("ap-image-floating-tools");
        var layer=new StackPane(canvas, toolbar);
        layer.setId("ap-image-layer"); layer.setMinSize(0,0); canvas.setMinSize(0,0);
        toolbar.maxWidthProperty().bind(javafx.beans.binding.Bindings.createDoubleBinding(
            ()->Math.min(554,Math.max(118,layer.getWidth()-16)),layer.widthProperty()));
        toolbar.setMaxHeight(USE_PREF_SIZE);
        toolbar.prefWrapLengthProperty().bind(javafx.beans.binding.Bindings.createDoubleBinding(
            ()->Math.min(538,Math.max(82,layer.getWidth()-35)),layer.widthProperty()));
        toolbar.heightProperty().addListener((p,oldHeight,newHeight) -> StackPane.setMargin(canvas, new javafx.geometry.Insets(0,0,newHeight.doubleValue()+23,0)));
        StackPane.setMargin(canvas,new javafx.geometry.Insets(0,0,64,0));
        ImagePreviewOverlay.place(toolbar, Pos.BOTTOM_CENTER,new javafx.geometry.Insets(0,8,18,8));
        toolbar.setViewOrder(-1);
        getStyleClass().add("ap-image-overlay-viewer");
        VBox.setVgrow(layer, Priority.ALWAYS); getChildren().add(layer);
        canvas.displayedScaleProperty().addListener(p->updateCount());
        render();
    }

    /** 使用简单线形矢量图标，保持无字体依赖，并保留工具的可访问名称。 */
    private static void icon(Button button,String key) {
        var path=new javafx.scene.shape.SVGPath();
        path.getStyleClass().add("ap-image-icon");
        path.setContent(switch(key) {
            case "previous" -> "M10 3 L5 8 L10 13";
            case "next" -> "M6 3 L11 8 L6 13";
            case "zoom-out" -> "M6 11 A5 5 0 1 0 6 1 A5 5 0 0 0 6 11 M10 10 L15 15 M3.5 6 L8.5 6";
            case "zoom-in" -> "M6 11 A5 5 0 1 0 6 1 A5 5 0 0 0 6 11 M10 10 L15 15 M3.5 6 L8.5 6 M6 3.5 L6 8.5";
            case "actual" -> "M6 2 H2 V6 M10 2 H14 V6 M2 10 V14 H6 M14 10 V14 H10";
            case "fit" -> "M2 6 H6 V2 M10 2 V6 H14 M6 14 V10 H2 M10 14 V10 H14";
            case "undo" -> "M5 3 A6 6 0 1 1 3 11 M5 1 V6 H1";
            case "redo" -> "M11 3 A6 6 0 1 0 13 11 M11 1 V6 H15";
            case "horizontal" -> "M1 8 H15 M5 4 L1 8 L5 12 M11 4 L15 8 L11 12";
            case "vertical" -> "M8 1 V15 M4 5 L8 1 L12 5 M4 11 L8 15 L12 11";
            case "play" -> "M4 2 L14 8 L4 14 Z";
            case "pause" -> "M5 2 V14 M11 2 V14";
            case "close" -> "M3 3 L13 13 M13 3 L3 13";
            default -> throw new IllegalArgumentException("图标不存在："+key);
        });
        var frame=new StackPane(path);
        frame.setMinSize(16,16);frame.setPrefSize(16,16);frame.setMaxSize(16,16);
        frame.setMouseTransparent(true);
        button.setGraphic(frame);
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
    }
}
