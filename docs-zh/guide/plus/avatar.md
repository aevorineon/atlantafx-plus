# Avatar：头像

显示图片、缩写或占位节点，适合个人设置及表格内的联系人。

## 实窗预览

![头像同时显示商品示意图和仓储组首字回退](../assets/components/plus/avatar.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

先给头像写可读名称，再从已验证的本地资源创建 Image。远程源或文件不可读时，保留可识别的首字；不要把照片本身当作操作者身份的唯一标识。图片宽高比变化时，先比较 COVER 的居中裁切与 CONTAIN 的留边。


## 学习步骤

1. 先给初始缩写与逻辑尺寸。
2. 有本地图片时设置 Image。
3. 为损坏图片提供回退并验证裁切比例。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var avatar = new Avatar("林", 42);
avatar.setImageFit(Avatar.Fit.COVER);
avatar.setAccessibleText("林主管头像");
```

## 关键 API

`setImage`, `setImageFit`, `setInitials`, `setPlaceholder`, `setOnImageError`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

显示不等于存储。示例工作台另行限大小裁切并在保存后更新用户偏好。给头像可访问语义，图片获取和授权由应用负责。

## 下一步

[AvatarGroup 头像组](avatar-group.md) · [ImageCropPane 图片裁剪](image-crop-pane.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### Avatar

```java
public Avatar();
public Avatar(String);
public Avatar(String, double);
public Avatar.Fit getImageFit();
public void setImageFit(Avatar.Fit);
public ObjectProperty<Avatar.Fit> imageFitProperty();
public EventHandler<ActionEvent> getOnImageError();
public void setOnImageError(EventHandler<ActionEvent>);
public ObjectProperty<EventHandler<ActionEvent>> onImageErrorProperty();
public final StringProperty initialsProperty();
public final String getInitials();
public final void setInitials(String);
public final ObjectProperty<Node> placeholderProperty();
public final Node getPlaceholder();
public final void setPlaceholder(Node);
public final ObjectProperty<Image> imageProperty();
public final Image getImage();
public final void setImage(Image);
public final ObjectProperty<Avatar.Shape> avatarShapeProperty();
public final Avatar.Shape getAvatarShape();
public final void setAvatarShape(Avatar.Shape);
public final DoubleProperty avatarSizeProperty();
public final double getAvatarSize();
public final void setAvatarSize(double);
public final boolean isImageReady();
public final ReadOnlyBooleanProperty imageReadyProperty();
```

### Avatar.Fit

```java
public static final Avatar.Fit FILL;
public static final Avatar.Fit CONTAIN;
public static final Avatar.Fit COVER;
public static final Avatar.Fit NONE;
public static final Avatar.Fit SCALE_DOWN;
public static Avatar.Fit[] values();
public static Avatar.Fit valueOf(String);
```

### Avatar.Shape

```java
public static final Avatar.Shape CIRCLE;
public static final Avatar.Shape SQUARE;
public static Avatar.Shape[] values();
public static Avatar.Shape valueOf(String);
```
