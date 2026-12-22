# 原生 JavaFX 控件的 AtlantaFX 样式

AtlantaFX 是主题与控件扩展，并不新实现已有的标准 JavaFX 控件。下表所列类继续使用 JavaFX 的构造器、属性、选择模型、编辑器、单元工厂和公共 API。可运行 Sampler 对照亮/暗主题；那些控件不再重复计算成新的 AtlantaFX 组件。

## 实窗预览

![原生 JavaFX 控件的 AtlantaFX 样式：JavaFX Button、CheckBox 和 TableView 同时使用 AtlantaFX 主题。](../assets/components/base/themed-javafx.png)

JavaFX Button、CheckBox 和 TableView 同时使用 AtlantaFX 主题。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 应用主题后再局部配置

```java
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.Styles;
import atlantafx.base.theme.ThemeManager;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;

ThemeManager.instance().setTheme(new PrimerLight());
var save = new Button("保存");
save.getStyleClass().add(Styles.ACCENT);
var inventory = new TableView<String>();
inventory.getStyleClass().add(Styles.DENSE);
```

| Sampler 分组 | JavaFX 原生组件与学习要点 |
| --- | --- |
| Inputs & Controls | Button、CheckBox、ChoiceBox、ColorPicker、ComboBox、DatePicker、MenuButton、RadioButton、Slider、Spinner、TextArea、TextField、ToggleButton；输入内容、格式、选择与业务提交保持分离。 |
| Containers | Accordion、ContextMenu、ScrollPane、Separator、SplitPane、TitledPane、ToolBar；布局需求用 getItems()/getChildren()、尺寸约束和父容器处理。 |
| Data Display | 原生图表、ListView、TableView、TreeView、TreeTableView；复杂列表用可观察数据和 cellFactory，不用多个重复节点替代虚拟化。 |
| Feedback | Dialog、Tooltip、ProgressIndicator（及 ProgressBar）；等待、错误、确认是不同交互，关闭行为和结果由业务明确决定。 |
| Navigation | MenuBar、Pagination、TabPane；标签容器和路由状态分开，原生 Tab 不与 AtlantaFX Tab 互换。 |

## 操作与排查

1. **配置并显示**：应用一种主题，然后单独设定强调按钮、密集表格等局部 Styles。
2. **验证**：换主题后仍使用 JavaFX 原生的事件、选择模型和编辑 API。

## API 与方法

- `Styles.ACCENT / SUCCESS / WARNING / DANGER`：选用语义类；根据具体控件确认它们公开支持的样式。
- `Styles.DENSE / STRIPED / BORDERED`：为支持的控件启用外观变体；不是尺寸或行数据 API。
- `Styles.BUTTON_OUTLINED / BUTTON_ICON / BUTTON_CIRCLE`：按按钮示例组合；纯图标按钮应补可访问文本。
- `Tweaks`：某些皮肤支持可选样式切换；先对照 Sampler 和具体组件，不把单一控件的 DOM/皮肤私有选择器当公共合同。

## 案例

用 TableView 显示可售库存，给主要提交按钮加 ACCENT，分别用鼠标和 Tab 访问。改变主题时核对选中态、禁用态与焦点都可辨识，再检查真实数据绑定。需要额外滚动行为时，查询 PLUS 的场景级/控件级配置文档。
