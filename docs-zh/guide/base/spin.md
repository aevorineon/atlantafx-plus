# Spin 动画加载基元

Spin 是可更换皮肤的加载指示器基元。这里用 Spins 模块提供的双圆弧工厂。

## 实窗预览

![Spin 动画加载基元：真实 DoubleArcSpin 的一个运行帧。](../assets/components/base/spin.png)

真实 DoubleArcSpin 的一个运行帧。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.Spin;
import atlantafx.spins.DoubleArcSpin;
import javafx.util.Duration;

Spin waiting = DoubleArcSpin.create(Duration.seconds(1));
waiting.setAccessibleText("正在读取库存");
waiting.autostart(false);
// 在实际发起异步工作时调用 waiting.start()，结束时调用 waiting.stop()。
```

## 案例与预期

打开一个异步读取界面，检查任务成功、失败或取消都能停止动画。

## 操作与排查

1. **配置并显示**：只有装入具体皮肤的 Spin 才有旋转外观；由任务开始和完成驱动 start/stop。
2. **验证**：失败、取消或页面关闭都要停止；截图不是对动画帧率的证明。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `start() / stop() / autostart(boolean)` | 控制动画生命周期。 |
| `setPrimaryColor(Paint) / setSecondaryColor(Paint) / setTertiaryColor(Paint)` | 覆盖皮肤的调色槽。 |
| `getDuration() / getDurationPercentage(double)` | 取得动画基础时间。 |
| `setText(String) / textProperty()` | 文本皮肤可以用的内容。 |

另见 [30 款加载皮肤](../spins/index.md)。此例需额外依赖 `atlantafx.spins`。

## 使用边界

需要可用皮肤。动画不代表进度比例；知道真实进度时使用进度条或百分比。不要让工作阻塞 FX 线程。

可在 Sampler 的 **Feedback → Spins** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.Spin` 为准。
