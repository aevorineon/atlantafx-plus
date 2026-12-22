# Breadcrumbs 面包屑

把树状路径呈现为从根节点到当前位置的导航链；页面路由和数据加载仍由应用处理。

## 实窗预览

![Breadcrumbs 面包屑：多级路径按“首页 → 订单 → 订单详情”显示。](../assets/components/base/breadcrumbs.png)

多级路径按“首页 → 订单 → 订单详情”显示。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.Breadcrumbs;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

var location = new Label("订单详情");
var leaf = Breadcrumbs.buildTreeModel("首页", "订单", "订单详情");
var breadcrumbs = new Breadcrumbs<>(leaf);
breadcrumbs.setOnCrumbAction(event ->
    location.setText(event.getSelectedCrumb().getValue()));
var view = new VBox(8, breadcrumbs, location);
```

## 案例与预期

点击「订单」或「首页」，标签显示点击项。实际应用从同一个事件触发页面切换，失败时保留原路径。

## 操作与排查

1. **配置并显示**：根据业务路由建立路径，切换上级只消费选中面包屑里的稳定标识。
2. **验证**：核对末级为当前视图；窄窗下避免无限增长的节点标题。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `buildTreeModel(T...)` | 创建单链树并返回叶子。 |
| `setSelectedCrumb(BreadCrumbItem<T>)` | 将某节点设为显示路径的末端。 |
| `setAutoNavigationEnabled(boolean)` | 控制点击时控件是否自动更新当前路径。 |
| `setCrumbFactory(callback) / setDividerFactory(callback)` | 自定义按钮和分隔节点工厂。 |
| `setOnCrumbAction(handler)` | 读取点击项后在应用层完成导航。 |

## 使用边界

不要用显示名称作为唯一业务 ID；可让泛型承载实际路由的数据记录。工厂每次创建独立 Node，不共享同一实例。

可在 Sampler 的 **Navigation → Breadcrumbs** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.Breadcrumbs` 为准。
