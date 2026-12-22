# ImageViewPane：图片预览

本地查看、缩放和旋转一个或多个图片条目，也可显示为工作区图层。

## 实窗预览

![商品示意图在预览遮罩内显示，底部带操作条](../assets/components/plus/image-view-pane.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

用已加载的 Image 建立 Item 列表，标题或描述应能独立辨认每张图片。旋转、缩放和重置只改变展示，不改像素；切换图片时校验 show(index) 返回值，窗口或宿主变化后重新打开 Overlay。


## 学习步骤

1. 用 Item 为每张图附文本。
2. 创建预览后切换索引。
3. 选择独立面板或带 owner 的 overlay。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。 片段内已有宿主变量按示例含义准备：`host` 为 StackPane，`anchor` 为界面上的控件，`owner` 为窗口；`scene`、`image`、`table` 与 `amountColumn` 为实际场景、图像、表格及列。

```java
var viewer = new ImageViewPane(List.of(
    new ImageViewPane.Item(image, "商品封面")
));
viewer.show(0);
viewer.showOverlay(host);
```

## 关键 API

`ImageViewPane(List<Item>)`, `show`, `setItems`, `showOverlay`, `zoomBy`, `resetView`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

给模态图层可用的宿主和有意义的描述。缩放旋转仅是预览状态，不会改动原始文件。

## 下一步

[ImageCropPane 图片裁剪](image-crop-pane.md) · [Upload 本地文件选择与上传队列](upload.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### ImageViewPane

```java
public ImageViewPane(List<ImageViewPane.Item>);
public int getIndex();
public ReadOnlyIntegerProperty indexProperty();
public int getRotation();
public double getZoom();
public void setItems(List<ImageViewPane.Item>);
public boolean show(int);
public void resetView();
public void rotateRight();
public void zoomBy(double);
public boolean showOverlay(StackPane);
public boolean showOverlay(Window);
```

### ImageViewPane.Item

```java
public ImageViewPane.Item(Image, String);
public Image image();
public String description();
```
