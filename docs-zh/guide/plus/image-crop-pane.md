# ImageCropPane：图片裁剪

对已解码的 JavaFX Image 提供裁剪区域交互，返回源图像上的裁剪矩形。

## 实窗预览

![货柜示意图的正方形裁剪框和缩放滑块](../assets/components/plus/image-crop-pane.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

预览中的选区属于原图坐标。拖动或缩放后先检查 selection() 非空和边界，再由调用者决定分辨率、格式及原子保存；取消不应改写原图。该组件不负责自动落盘或上传。


## 学习步骤

1. 限制文件大小和解码尺寸。
2. 把已解码图像交给 setSource。
3. 读取 selection，应用自行编码保存。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。 片段内已有宿主变量按示例含义准备：`host` 为 StackPane，`anchor` 为界面上的控件，`owner` 为窗口；`scene`、`image`、`table` 与 `amountColumn` 为实际场景、图像、表格及列。

```java
var crop = new ImageCropPane();
crop.setSource(image);
// 用户确认后：
Rectangle2D selection = crop.selection();
```

## 关键 API

`setSource`, `selection`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

组件不直接修改文件或上传图片。应把选择映射到规范化图片数据，而不是使用界面逻辑像素当图像像素。

## 下一步

[ImageViewPane 图片预览](image-view-pane.md) · [Avatar 头像](avatar.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### ImageCropPane

```java
public ImageCropPane();
public void setSource(Image);
public Rectangle2D selection();
```
