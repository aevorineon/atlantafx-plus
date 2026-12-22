# BBCode 富文本

用受支持的 BBCode 标记创建 JavaFX 文本或布局，不在页面中嵌网页。

## 实窗预览

![BBCode 富文本：标签把 BBCode 的粗体和普通正文放在同一布局。](../assets/components/base/bbcode.png)

标签把 BBCode 的粗体和普通正文放在同一布局。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.util.BBCodeParser;
var text = BBCodeParser.createFormattedText("[b]库存提醒[/b]：请核对补货数量。");
var layout = BBCodeParser.createLayout("[b]说明[/b]：结果只影响当前工作区。");
```

## 案例与预期

测试粗体短文本，若需要选择复制则使用 SelectableTextFlow 处理由应用生成的 Text 节点。

## 操作与排查

1. **配置并显示**：把确定的静态说明传给解析器；分别试有标签、无标签和不完整标签。
2. **验证**：与内容样式分开测试，确认产品文案、换行和合法的嵌套不会丢失。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `createFormattedText(String)` | 返回可拼入 JavaFX 布局的 TextFlow。 |
| `createLayout(String)` | 生成 VBox 文本布局。 |
| `createLayout(String, Pane)` | 传入自己的容器。 |
| `BBCodeParser(String, BBCodeHandler) / parse()` | 定制处理器并解析。 |
| `RESERVED_TAGS` | 参考内置保留的标记集合。 |

## 使用边界

不是 HTML 解析器，也不是用户输入安全策略。普通输入直接用 Label/Text；自定义处理器勿根据未经批准的输入打开网址或执行外部操作。

可在 Sampler 的 **General → BBCode Markup** 查看相关演示；本页以当前源码中的 `atlantafx.base.util.BBCodeParser` 为准。
