# Countdown：倒计时

用明确的绝对截止时刻显示剩余时间，例如拣货 SLA 倒计时。

## 实窗预览

![装车截止的可读倒计时](../assets/components/plus/countdown.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

业务传入绝对截止 Instant，界面在窗口隐藏时停止定时更新；恢复后用 Clock 重新计算，不累积隐藏时间。格式支持 DD、HH、mm、ss、SSS 和方括号字面量。测试注入固定或可前进的 Clock，不必让测试真的等待几小时。


## 学习步骤

1. 使用 Instant 表达截止时间。
2. 为达到终点设置业务回调。
3. 用固定 Clock 做可复现测试。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var countdown = new Countdown("装车截止");
countdown.setDeadline(Instant.now().plusSeconds(300));
countdown.setOnFinished(() -> System.out.println("请复核装车状态"));
```

## 关键 API

`setDeadline`, `remainingProperty`, `finishedProperty`, `setOnFinished`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

倒计时归零不是服务端超时的权威来源；业务层必须按时钟独立核验。生命周期与节点是否显示有关。

## 下一步

[Statistic 基础统计值](statistic.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### Countdown

```java
public Countdown();
public Countdown(String);
public Countdown(String, Clock);
public StringProperty titleProperty();
public String getTitle();
public void setTitle(String);
public ObjectProperty<Instant> deadlineProperty();
public Instant getDeadline();
public void setDeadline(Instant);
public StringProperty formatProperty();
public String getFormat();
public void setFormat(String);
public ReadOnlyBooleanProperty finishedProperty();
public boolean isFinished();
public ReadOnlyObjectProperty<Duration> remainingProperty();
public Duration getRemaining();
public String getDisplayText();
public void setOnFinished(Runnable);
public void setOnChange(Consumer<Duration>);
```
