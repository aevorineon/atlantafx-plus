# Upload：本地文件选择与上传队列

负责选择、拖放、排序、进度、取消和文件预览，上传传输由调用方注入。

## 组件实跑展示

![图片卡片队列已选两张合成封面，未执行任何上传。](../assets/components/plus/upload.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 配置文件大小、数量和允许类型。
2. 设置预览与可取消上传实现。
3. 读取状态进行真实反馈。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var upload = new Upload();
upload.setListType(Upload.ListType.PICTURE_CARD);
upload.setMaxFiles(3);
upload.setMaxBytes(4L * 1024 * 1024);
```

## 关键 API

`setMaxFiles`, `setMaxBytes`, `setAccept`, `setCancellableUploader`, `setBeforeUploadAsync`, `submit`, `abort`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

文件选择过滤不是安全边界；重新验证文件内容、大小及路径。未注入传输时不会自动向网络上传，也不能将本地选择视为已提交。

## 下一步

[ImageViewPane 图片预览](image-view-pane.md) · [ImageCropPane 图片裁剪](image-crop-pane.md) · [表单与队列验证案例](forms-recipes.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

先在宿主指定允许类型、大小、数量和并发上限，目录导入要设置合理的深度。上传任务正忙时需要处理取消或移除拒绝；`setUploader` 或 cancellable uploader 应由应用接入。此示例只有本地 PNG 队列，没有登录、远端文件或网络传输。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### Upload

```java
public Upload();
public ObservableList<Upload.Entry> getEntries();
public Upload.ListType getListType();
public ReadOnlyObjectProperty<Upload.ListType> listTypeProperty();
public void setListType(Upload.ListType);
public void setShowFileList(boolean);
public void setParallelism(int);
public void setBeforeUploadAsync(Function<Upload.Entry, CompletionStage<Boolean>>);
public void setOnStatusChanged(Consumer<Upload.Entry>);
public void setThumbnailFactory(Function<Upload.Entry, Node>);
public CompletionStage<Integer> addDirectory(Path, int);
public void setOnPreview(Consumer<Upload.Entry>);
public void preview(Upload.Entry);
public ObservableList<FileChooser.ExtensionFilter> getExtensionFilters();
public void setAccept(Predicate<Path>);
public void setMaxBytes(long);
public void setMaxFiles(int);
public void setUploader(Function<Path, CompletionStage<Void>>);
public void setProgressUploader(Upload.ProgressUploader);
public void setCancellableUploader(Upload.CancellableUploader);
public void setBeforeUpload(Predicate<Upload.Entry>);
public void setBeforeRemove(Predicate<Upload.Entry>);
public void setOnRejected(Consumer<List<Upload.Rejection>>);
public void setOnQueueChanged(Consumer<Upload.QueueChange>);
public void setOnRemovalRejected(Consumer<Upload.RemovalRejection>);
public void setBeforeRemoveAsync(Function<Upload.Entry, CompletionStage<Boolean>>);
public void setExceedPolicy(Upload.ExceedPolicy);
public Upload.ExceedPolicy getExceedPolicy();
public void setPickerLabel(String);
public void setSubmitButtonVisible(boolean);
public void setAutoUpload(boolean);
public void setMultiple(boolean);
public void setDragEnabled(boolean);
public int addFiles(Collection<Path>);
public boolean setFiles(Collection<Path>);
public boolean remove(Upload.Entry);
public CompletionStage<Boolean> requestRemove(Upload.Entry);
public int clearFiles();
public CompletionStage<Integer> clearFilesAsync();
public boolean abort(Upload.Entry);
public int abort();
public boolean retry(Upload.Entry);
public void submit();
```

### Upload.CancellableUploader

```java
public abstract Upload.UploadTask upload(Path, DoubleConsumer);
```

### Upload.Entry

```java
public Path getPath();
public long getSize();
public double getProgress();
public ReadOnlyDoubleProperty progressProperty();
public Throwable getFailure();
public ReadOnlyObjectProperty<Throwable> failureProperty();
public boolean isCancellable();
public ReadOnlyBooleanProperty cancellableProperty();
public boolean isAwaitingRemoval();
public ReadOnlyBooleanProperty awaitingRemovalProperty();
public Upload.Status getStatus();
public ReadOnlyObjectProperty<Upload.Status> statusProperty();
```

### Upload.ExceedPolicy

```java
public static final Upload.ExceedPolicy REJECT;
public static final Upload.ExceedPolicy REPLACE_SINGLE;
public static Upload.ExceedPolicy[] values();
public static Upload.ExceedPolicy valueOf(String);
```

### Upload.ListType

```java
public static final Upload.ListType TEXT;
public static final Upload.ListType PICTURE;
public static final Upload.ListType PICTURE_CARD;
public static Upload.ListType[] values();
public static Upload.ListType valueOf(String);
```

### Upload.ProgressUploader

```java
public abstract CompletionStage<Void> upload(Path, DoubleConsumer);
```

### Upload.QueueAction

```java
public static final Upload.QueueAction ADD;
public static final Upload.QueueAction CONTROLLED;
public static final Upload.QueueAction REPLACE;
public static final Upload.QueueAction REMOVE;
public static final Upload.QueueAction CLEAR;
public static Upload.QueueAction[] values();
public static Upload.QueueAction valueOf(String);
```

### Upload.QueueChange

```java
public Upload.QueueChange(Upload.QueueAction, List<Upload.Entry>, List<Upload.Entry>);
public Upload.QueueAction action();
public List<Upload.Entry> before();
public List<Upload.Entry> after();
```

### Upload.RejectReason

```java
public static final Upload.RejectReason LIMIT;
public static final Upload.RejectReason SIZE;
public static final Upload.RejectReason TYPE;
public static final Upload.RejectReason DUPLICATE;
public static final Upload.RejectReason UNREADABLE;
public static final Upload.RejectReason REMOVAL_BLOCKED;
public static Upload.RejectReason[] values();
public static Upload.RejectReason valueOf(String);
```

### Upload.Rejection

```java
public Upload.Rejection(Path, Upload.RejectReason);
public Path path();
public Upload.RejectReason reason();
```

### Upload.RemovalDenial

```java
public static final Upload.RemovalDenial VETO;
public static final Upload.RemovalDenial BUSY;
public static final Upload.RemovalDenial APPROVAL_ERROR;
public static Upload.RemovalDenial[] values();
public static Upload.RemovalDenial valueOf(String);
```

### Upload.RemovalRejection

```java
public Upload.RemovalRejection(Upload.Entry, Upload.RemovalDenial);
public Upload.Entry entry();
public Upload.RemovalDenial reason();
```

### Upload.Status

```java
public static final Upload.Status READY;
public static final Upload.Status QUEUED;
public static final Upload.Status CHECKING;
public static final Upload.Status RUNNING;
public static final Upload.Status COMPLETE;
public static final Upload.Status FAILED;
public static final Upload.Status CANCELED;
public static Upload.Status[] values();
public static Upload.Status valueOf(String);
```

### Upload.UploadTask

```java
public Upload.UploadTask(CompletionStage<Void>, Runnable);
public CompletionStage<Void> result();
public Runnable cancel();
```
