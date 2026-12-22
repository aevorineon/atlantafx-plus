# Tour：界面引导

按实际可见节点依次展示操作提示，支持模态遮罩和按钮锚点箭头。

## 实窗预览

![个人设置按钮下方的引导卡，带步骤和完成与关闭操作](../assets/components/plus/tour.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

在目标节点已加入活动窗口且有可读尺寸后启动 Tour。前进或关闭是界面流程，不是业务提交；路径不存在时页内可保留普通说明。缩小宿主窗口，核实浮层不盖住被引导动作的可用区域。


## 学习步骤

1. 定义真实的操作节点和简短指导。
2. 打开页面后启动。
3. 监听完成、关闭或步骤变化保存引导偏好。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。 片段内已有宿主变量按示例含义准备：`host` 为 StackPane，`anchor` 为界面上的控件，`owner` 为窗口；`scene`、`image`、`table` 与 `amountColumn` 为实际场景、图像、表格及列。

```java
var tour = new Tour(List.of(new Tour.Stop(anchor, "个人设置", "先检查通知与主题")));
anchor.setOnAction(e -> tour.start());
```

## 关键 API

`Tour(List<Stop>)`, `start`, `dismiss`, `setModal`, `setPlacement`, `setOnStepChanged`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

非模态允许其他业务动作；模态引导要有可发现的关闭按钮，别把不得跳过的业务校验写在 Tour 里。

## 下一步

[BubblePlacement 气泡定位](bubble-placement.md) · [Popconfirm 气泡确认](popconfirm.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### Tour

```java
public Tour(List<Tour.Stop>);
public int getIndex();
public void setOnFinished(Runnable);
public void setOnClosed(Runnable);
public void setOnStepChanged(IntConsumer);
public boolean isShowing();
public void setShowClose(boolean);
public void setCloseGraphic(Node);
public void setCloseOnPressEscape(boolean);
public void setShowArrow(boolean);
public void setMaskAppearance(Paint, double);
public void setIndicatorFactory(BiFunction<Integer, Integer, Node>);
public boolean isModal();
public void setModal(boolean);
public void setPlacement(BubblePlacement);
public boolean start();
public boolean start(Node);
public void dismiss();
```

### Tour.Stop

```java
public Tour.Stop(Node, String, String);
public Tour.Stop(String, String);
public Node target();
public String heading();
public String hint();
```
