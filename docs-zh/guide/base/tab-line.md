# TabLine 可定制标签栏

显示独立的选项卡条，不把标签内容与框架选择状态绑死；应用自己切换视图。

## 实窗预览

![TabLine 可定制标签栏：可选择的“概览”和“订单”页签与正文切换区域。](../assets/components/base/tab-line.png)

可选择的“概览”和“订单”页签与正文切换区域。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.TabLine;
import atlantafx.base.controls.Tab;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

var overview = new Tab("overview", "概览");
var orders = new Tab("orders", "订单");
var bar = new TabLine(overview, orders);
var content = new Label();
bar.getSelectionModel().selectedItemProperty().addListener(
    (obs, before, after) -> content.setText(after == null ? "" : after.getText()));
bar.getSelectionModel().select(overview);
var view = new VBox(bar, content);
```

## 案例与预期

切换标签，正文展示选项名；业务项目可按 ID 显示不同页面并保留状态。

## 操作与排查

1. **配置并显示**：TabLine 只处理页签；监听选择以替换业务内容，不要把它当成 JavaFX TabPane。
2. **验证**：切换、固定和关闭后核对当前正文，避免关闭页签后仍编辑其数据。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `TabLine(Tab...) / getTabs()` | 创建并更新标签模型。 |
| `getSelectionModel()` | 读取选中项，用于同步正文视图。 |
| `setTabClosingPolicy(policy) / setTabDragPolicy(policy) / setTabResizePolicy(policy)` | 控制关闭、拖动和尺寸。 |
| `setLeftNode(Node) / setRightNode(Node) / isTabsFit()` | 配置两端工具和判断标签是否放得下。 |

## 使用边界

这不是 JavaFX TabPane，TabLine 的 Tab 不是 javafx.scene.control.Tab，没有 content 槽位。

可在 Sampler 的 **Navigation → TabLine** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.TabLine` 为准。
