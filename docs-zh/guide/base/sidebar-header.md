# SidebarHeader 侧栏头部

用于展示应用名、工作区名与品牌图形。

## 实窗预览

![SidebarHeader 侧栏头部：标题与图标真实挂在侧栏顶部。](../assets/components/base/sidebar-header.png)

标题与图标真实挂在侧栏顶部。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.SidebarHeader;
import atlantafx.base.controls.Sidebar;
import javafx.scene.control.Label;

var sidebar = new Sidebar<String>();
sidebar.setHeader(new SidebarHeader<>("商品订单工作台", new Label("P")));
```

## 案例与预期

工作区改名时更新文字，路由项不随应用标题变化。

## 操作与排查

1. **配置并显示**：将工作区名称放到 header；普通业务栏目仍由 getItems 管理。
2. **验证**：对长标题和窄侧栏验证文本边界，标志不要抢占所有空间。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `SidebarHeader(String, Node) / SidebarHeader(String, Node, Node)` | 设置名称、左图形、可选附件。 |
| `Sidebar.setHeader(SidebarHeader)` | 安装到侧栏。 |
| `setText(String) / setGraphic(Node)` | 切换工作区时更新展示。 |

## 使用边界

页头与菜单项职责不同。它并不实现账户切换或身份认证。

可在 Sampler 的 **Navigation → Sidebar** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.SidebarHeader` 为准。
