# BarsScaleSpin 弹缩柱条

竖条缩放产生节奏，适合细长等待区。

## 组件预览

![弹缩柱条真实 JavaFX 截图：三帧呈现动画在不同相位的外观](../assets/components/spins/bars-scale-spin.png)

这是 Primer Light 下同一皮肤的三帧静态截图，不是实际进度。观察：柱条的伸缩相位不同。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.spins.BarsScaleSpin;
import javafx.util.Duration;

var spin = BarsScaleSpin.create(Duration.seconds(1));
spin.setAccessibleText("读取中");
spin.autostart(false);
// 业务任务开始时 spin.start()，成功、失败或页面销毁时 spin.stop()。
```

## 案例与预期

把动画绑定到一个异步任务，分别核对完成、失败、切页后的清理路径。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `BarsScaleSpin.create() / create(Duration)` | 返回绑定该皮肤的 Spin 实例。 |
| `Spin.start() / stop() / autostart(boolean)` | 从实际任务状态控制动效。 |
| `Spin.setPrimaryColor(Paint) / setSecondaryColor(Paint) / setTertiaryColor(Paint)` | 覆盖主题色槽；具体皮肤可只使用其中一部分。 |
| `Spin.setText(String)` | 存放可选文字；只有文字类皮肤渲染文本。 |

## 参数与实际用法

- **适合场景**：报表刷新按钮旁。在页内等待时与可读的状态文字配合；任务结束后把等待指示器替换成结果、空状态或错误信息。
- **动画时长**：`BarsScaleSpin.create()` 默认 1.2 秒；需要不同节奏时用 `create(Duration)` 创建新实例。不要把该时长当作预计等待时间。
- **配色**：当前皮肤读取主色。颜色可由主题变更，局部定制请用 `-spin-color-primary`、`-spin-color-secondary`、`-spin-color-tertiary` 中此皮肤读取的色槽。
- **容易忽略**：若要表达真实刷新比例，另设确定进度。

需要改变尺寸或几何特征时，先构造 `Spin`，再调用 `spin.setSkin(new BarsScaleSpin(…))`。当前皮肤的显式构造参数是 `BarsScaleSpin(Spin spin, double size)`，应在加入场景前设置。

## 使用边界

需要 `atlantafx.spins`。循环动画不自动报告数据处理成功；尽量避免每一行同时拥有持续播放的指示器。

可在 Sampler 的 **Feedback → Spins** 查看相关演示；本页以当前源码中的 `atlantafx.spins.BarsScaleSpin` 为准。
