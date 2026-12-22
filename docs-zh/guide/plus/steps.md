# Steps：步骤条

展示线性任务的当前步骤、完成或失败状态，支持横向和纵向。

## 实窗预览

![确认与发货步骤演示当前阶段和待完成阶段](../assets/components/plus/steps.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

先用业务状态显式映射 activeIndex；截图第二步在处理，第三步尚未完成。错误与成功分开由 setProgress 控制，不直接写死某种颜色代表状态。步骤长时在文字缩短、竖向布局和减少图标装饰间取舍。


## 学习步骤

1. 先按真实业务顺序声明 Step。
2. 从状态机映射进度索引。
3. 标记失败状态并允许独立的错误说明。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var steps = new Steps(Orientation.HORIZONTAL, List.of(
    new Steps.Step("确认", "核对库存"),
    new Steps.Step("发货", "登记出库"),
    new Steps.Step("完成", "结单")
));
steps.setProgress(1, false);
```

## 关键 API

`Steps(Orientation,List<Step>)`, `setProgress`, `activeIndexProperty`, `setMarkerFactory`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

这是显示组件，不会替代审批、库存事务或流程状态校验。不要通过点击让展示状态绕过业务动作。

## 下一步

[Timeline 时间线](timeline.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### Steps

```java
public Steps(Orientation, List<Steps.Step>);
public int getActiveIndex();
public ReadOnlyIntegerProperty activeIndexProperty();
public boolean isFailed();
public boolean isComplete();
public void setProgress(int, boolean);
public Orientation getOrientation();
public boolean isCentered();
public void setCentered(boolean);
public boolean isSimple();
public void setSimple(boolean);
public double getGap();
public void setGap(double);
public void setMarkerFactory(BiFunction<Integer, Steps.Step, Node>);
public Orientation getContentBias();
```

### Steps.Step

```java
public Steps.Step(String, String);
public String title();
public String description();
```
