# Spins：30 款加载动画皮肤

这些独立皮肤工厂都返回 Base 的 Spin，共享启动、停止、颜色和无障碍入口；它们不是 30 种业务进度模型。

## 按需学习

每个皮肤页有三帧真实截图。对比图只用于选款，不报告任何业务数据。选择皮肤前先判断：用户是否知道正在等待什么、能否取消、何时能看到结果。可测量的工作应优先提供确定进度。

- [AccordionBallsSpin 手风琴弹珠](accordion-balls-spin.md)
- [BarsEqualizerSpin 均衡器柱条](bars-equalizer-spin.md)
- [BarsScaleSpin 弹缩柱条](bars-scale-spin.md)
- [ChasingSquaresSpin 追逐方块](chasing-squares-spin.md)
- [ClockSpin 时钟](clock-spin.md)
- [CoffeeCupSpin 咖啡杯](coffee-cup-spin.md)
- [CometSpin 彗星](comet-spin.md)
- [DiamondFillSpin 菱形填色](diamond-fill-spin.md)
- [DoubleArcSpin 双圆弧](double-arc-spin.md)
- [EclipseSpin 食相](eclipse-spin.md)
- [FlipSquareSpin 翻转方块](flip-square-spin.md)
- [FourSquaresSpin 四方块](four-squares-spin.md)
- [GearsSpin 齿轮](gears-spin.md)
- [HourglassSpin 沙漏](hourglass-spin.md)
- [InnerArcSpin 内弧](inner-arc-spin.md)
- [LoupeSearchSpin 放大镜搜索](loupe-search-spin.md)
- [MergingBallsSpin 合并圆珠](merging-balls-spin.md)
- [PacmanSpin 吞食图形](pacman-spin.md)
- [PerimeterBallSpin 周界圆珠](perimeter-ball-spin.md)
- [PieFillSpin 扇形填充](pie-fill-spin.md)
- [PlanesSpin 纸飞机](planes-spin.md)
- [PulsatingDotsSpin 脉动圆点](pulsating-dots-spin.md)
- [PuzzleSpin 拼合方块](puzzle-spin.md)
- [RadiatingSpin 放射](radiating-spin.md)
- [RippleSpin 涟漪](ripple-spin.md)
- [RollingBallsSpin 滚动圆珠](rolling-balls-spin.md)
- [TextDotsSpin 文字圆点](text-dots-spin.md)
- [TextFillSpin 文字填充](text-fill-spin.md)
- [TextProgressSpin 文字进度](text-progress-spin.md)
- [ZebraSpin 斑马条纹](zebra-spin.md)

## 局部颜色覆写

通过自有 CSS 类限定作用域，不要给所有等待动画固定色值：

```css
.inventory-progress {
  -spin-color-primary: -color-accent-emphasis;
  -spin-color-secondary: -color-accent-emphasis;
}
```

按需覆盖 `-spin-color-tertiary`。不改变业务进度。使用实际完成百分比时改用 [环形进度](../base/ring-progress-indicator.md)。

## 加载状态的生命周期

| 工作状态 | 建议界面 |
| --- | --- |
| 请求尚未发出 | 不播放，按钮仍可用。 |
| 后台任务执行中 | 保留上下文、显示可读状态；适合取消的任务保留取消入口。 |
| 正常完成，结果有内容 | 停止动画，替换为真实数据。 |
| 正常完成，结果为空 | 停止动画，提供空状态及可行的下一步。 |
| 失败或被取消 | 停止动画，报告失败原因或取消结果。 |

`autostart(false)` 要在加入场景前设置；随后在 JavaFX 线程调用 `start()`、`stop()`。换页时不仅移除显示，也要清理业务监听或关闭异步结果回调。参阅 [组件图维护与复核](../recipes/component-images.md)。


### 与后台 Task 一起使用

下面展示用户发起一次本地读取时如何切换显示。准备好包含 `spin` 的界面，并从 JavaFX 应用线程设置回调。在创建 Spin 后、加入场景前调用 `spin.autostart(false)`。

```java
var spin = DoubleArcSpin.create();
spin.autostart(false);
spin.setAccessibleText("正在读取库存");
var summary = new Label();
var readInventory = new Task<Integer>() {
    @Override protected Integer call() {
        // 此处用虚构结果说明状态切换；真实读取应在此线程执行并支持中断。
        return 18;
    }
};

readInventory.setOnRunning(event -> {
    summary.setText("正在读取库存");
    spin.start();
});
readInventory.setOnSucceeded(event -> {
    spin.stop();
    summary.setText("当前可售：" + readInventory.getValue());
});
readInventory.setOnFailed(event -> {
    spin.stop();
    summary.setText("读取失败");
});
readInventory.setOnCancelled(event -> {
    spin.stop();
    summary.setText("已取消读取");
});
Thread.ofVirtual().start(readInventory);
```

需要导入 `atlantafx.spins.DoubleArcSpin`、`javafx.concurrent.Task` 和 `javafx.scene.control.Label`。一次 Task 只能启动一次；页面销毁时取消尚未结束的任务，真实文件读取需配合业务层处理重试或中断。`Spin.stop()` 只停止画面，不会取消后台工作。
