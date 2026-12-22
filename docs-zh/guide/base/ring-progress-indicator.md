# RingProgressIndicator 环形进度

用环形轨道表达可度量的进度；可改写中心显示或提供图形。

## 实窗预览

![RingProgressIndicator 环形进度：72% 圆环内展示同一数值的中心文字。](../assets/components/base/ring-progress-indicator.png)

72% 圆环内展示同一数值的中心文字。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.RingProgressIndicator;
import javafx.scene.control.Label;

var ring = new RingProgressIndicator(0.72);
ring.setGraphic(new Label("72%"));
```

## 案例与预期

初始显示 72%。业务分母为零时由上层展示空态，不应把无数据包装成 100%。

## 操作与排查

1. **配置并显示**：把确定进度归一化至 0–1；同步中心字样和实际模型值。
2. **验证**：同时试 0、1 和无进度的数据路径，不把未知进度显示成完成。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `RingProgressIndicator(double)` | 传入 0 到 1 的进度。 |
| `progressProperty() / setProgress(double)` | 使用 JavaFX 进度属性更新比例。 |
| `setGraphic(Node) / setStringConverter(StringConverter<Double>)` | 自定义中心内容或进度文字。 |
| `isReverse() / reverseProperty()` | 读取反向样式状态。 |

## 使用边界

不要把 72 当作 72% 写入。中心图形若需要随进度更新，请把文本与 progressProperty 绑定，而不是使用写死的标签。

可在 Sampler 的 **Feedback → ProgressIndicator** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.RingProgressIndicator` 为准。
