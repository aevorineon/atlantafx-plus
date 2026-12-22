# 场景和单个控件滚动案例

在全局默认、控件类别和局部例外三层之间设置滚动条可见规则。

在 JavaFX 应用线程安装一次，可调整当前 `Scene` 默认规则、单独控件族和个别控件。默认不牵涉其他窗口、程序原生滚轮或表格虚拟化；无需 Sass。

```java
import io.github.aevorineon.atlantafxplus.controls.PlusScrollBars;
import io.github.aevorineon.atlantafxplus.controls.PlusScrollBars.*;

var bars = PlusScrollBars.install(scene)
    .setDefault(new Options(Visibility.HOVER, Style.THEME))
    .set(Family.TABLE_VIEW, new Options(Visibility.ALWAYS, Style.COMFORTABLE))
    .set(Family.TEXT_AREA, new Options(Visibility.HIDDEN, Style.MINIMAL));

PlusScrollBars.setLocal(longDocument, new Options(Visibility.HOVER_OR_FOCUS, Style.MINIMAL));
// 撤销局部覆盖，并重新采用 ScrollPane 类型的配置。
PlusScrollBars.clearLocal(longDocument);
// 让文本域也采用当前 scene 默认项。
bars.clear(Family.TEXT_AREA);
// 无需配置时，可在 JavaFX 线程调用 bars.close()，撤销它管理的样式和监听。
```

- `Visibility.THEME` 保留宿主主题；`ALWAYS` 在皮肤原本需要显示滚动条时全亮；不强制无溢出内容占空间。
- `HOVER` 鼠标离开后隐藏，键盘 Tab 等进入时仍提供可见提示；`HOVER_OR_FOCUS` 还在控件或其子节点保持焦点时显示，适合编辑器。
- `HIDDEN` 不绘制也没有可点击的滚动滑块，但保留视口占位和控件已有的滚轮、触控及键盘行为。滚动条不会随着指针移入移出改变内容宽度。不要把独立滚动条设置为隐藏后当作唯一输入途径。
- `Style.THEME` 保留皮肤配色和尺寸；`MINIMAL` 为 8 px 紧凑无轨道预设；`COMFORTABLE` 为 14 px 标称宽度及淡轨道（皮肤可对最小尺寸另外限制）。两个预设的局部可查询色值为 `-plus-scroll-thumb` 和 `-plus-scroll-track`，可用自己的作者 CSS 或控件内联查询值继续定制。
- 支持 ScrollPane、TextArea、ListView、TreeView、TableView（含 AtlantaTable）、TreeTableView 和独立 ScrollBar。识别的是 JavaFX 标准皮肤结构；独立窗口和弹窗的 Scene 需要单独安装。内嵌 SubScene 可对已知控件使用局部覆盖；非标准皮肤或额外绘制的 scrollbar 不会被强行替换。
- 局部覆盖优先于类型规则，其次是场景默认项。重复 `install(scene)` 得到同一个实例。新加入场景的控件、替换根节点与复用窗口分别跟随当前场景；没有定时轮询，也不监听虚拟化单元格。
- Sampler 的 Plus → Basic & Feedback → Scroll Bars 展示三种机制，并可以直接对照源码。JavaFX 的 `:focus-within`、`:focus-visible`、标准样式类与其皮肤结构见 [JavaFX CSS Reference Guide](https://openjfx.io/javadoc/27/javafx.graphics/javafx/scene/doc-files/cssref.html)。

## 实窗预览

![三种滚动显示策略的同屏对照](../assets/components/plus/plus-scroll-bars.png)

Linux JavaFX 27、Primer Light 实窗配图。对照鼠标离开、键盘焦点和真实滚轮输入，不用 ScrollBar lookup 修改皮肤私有结构。


## 继续阅读

[PLUS 组件总览](index.md)
