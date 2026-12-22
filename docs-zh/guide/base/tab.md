# Tab 标签模型

与 TabLine 配套的原版 AtlantaFX 标签模型。

## 实窗预览

![Tab 标签模型：固定的“库存”页签由真实 TabLine 展示。](../assets/components/base/tab.png)

固定的“库存”页签由真实 TabLine 展示。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.Tab;
import atlantafx.base.controls.TabLine;
import javafx.scene.control.Tooltip;

var tab = new Tab("stock", "库存");
tab.setPinned(true);
tab.setTooltip(new Tooltip("实时库存"));
var tabLine = new TabLine(tab);
```

## 案例与预期

固定库存标签，添加第二项后验证切换选中状态，固定项不会因正文换页丢失。

## 操作与排查

1. **配置并显示**：给 Tab 定义稳定标识和可读文字，按业务决定是否固定。
2. **验证**：更名、固定后验证业务路由依然由稳定标识解析，而非标签文本。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `Tab(String id, String text, Node graphic)` | 构造稳定键、标签文字与图形。 |
| `setPinned(boolean) / isPinned()` | 设置固定状态。 |
| `selectedProperty() / tabLineProperty()` | 读取所属栏和选择。 |
| `setOnCloseRequest(handler) / setOnClosed(handler)` | 拦截关闭请求或做清理。 |
| `setContextMenu(ContextMenu) / setTooltip(Tooltip)` | 添加上下文入口和提示。 |

## 使用边界

是否显示关闭按钮取决于 TabLine 的 ClosingPolicy；业务未保存检查应接在关闭请求上。

可在 Sampler 的 **Navigation → TabLine** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.Tab` 为准。
