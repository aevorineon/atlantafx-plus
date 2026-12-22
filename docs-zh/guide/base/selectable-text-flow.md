# SelectableTextFlow 可选择文本流

像 TextFlow 一样展示多样式文本，额外提供选择、局部复制和已选范围。

## 实窗预览

![SelectableTextFlow 可选择文本流：订单号用可选择的多节点文本渲染。](../assets/components/base/selectable-text-flow.png)

订单号用可选择的多节点文本渲染。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.SelectableTextFlow;
import javafx.scene.text.Text;

var title = new Text("订单号：");
var value = new Text("SO-1024");
var flow = new SelectableTextFlow(title, value);
flow.setTextSelectionOnMouseClick(true);
```

## 案例与预期

拖动选择 SO-1024 的几位字符，复制后只能得到被选区域。

## 操作与排查

1. **配置并显示**：添加 Text 内容，开启需要的鼠标选择行为；复制以选区为准。
2. **验证**：跨两个相邻文本项拖选并复制，不将普通 Label 的 API 当成 Flow 的方法。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `SelectableTextFlow(Text...) / setText(Text...)` | 设置多个可独立设置样式的文字段。 |
| `selectRange(int, int) / selectAll() / clearSelection()` | 选择区间、全选或清选区。 |
| `getSelectedRangeAsString() / copySelectedRangeToClipboard()` | 读取或显式复制当前选择。 |
| `setContextMenu(ContextMenu) / setHighlightTextFill(Paint)` | 自定义右键菜单和高亮文字色。 |
| `setWordBoundaryPredicate(Predicate<Character>)` | 配置词边界。 |

## 使用边界

它不是输入编辑器。不要让画面加载时自动写剪贴板；把复制操作绑定到明确的用户动作。

可在 Sampler 的 **General → SelectableTextFlow** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.SelectableTextFlow` 为准。
