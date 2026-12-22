# SidebarNav 可选择侧栏项

承载实际页面或应用功能入口，可给末端附件放徽标。

## 实窗预览

![SidebarNav 可选择侧栏项：真实导航项同时显示文字、左图形和右侧数量。](../assets/components/base/sidebar-nav.png)

真实导航项同时显示文字、左图形和右侧数量。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.SidebarNav;
import atlantafx.base.controls.Sidebar;
import javafx.scene.control.Label;

var route = new SidebarNav<String>("待发货", new Label("□"), new Label("3"));
route.setValue("orders-to-ship");
var sidebar = new Sidebar<String>();
sidebar.getItems().add(route);
```

## 案例与预期

当待发货数发生变化时只更新附件 Label；用户仍能用相同路由进入列表。

## 操作与排查

1. **配置并显示**：以 value 绑定路由，徽标只是补充信息，不参与业务选择。
2. **验证**：验证显示计数与实际列表一致；零计数与隐藏标记由业务决定。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `SidebarNav(String, Node, Node)` | 创建文字、图形和附件。 |
| `setValue(T) / getValue()` | 绑定业务身份。 |
| `setGraphic(Node) / setAccessory(Node)` | 更换图标和附件。 |
| `isSelected() / getParentGroup()` | 读取选择和父组。 |

## 使用边界

附件是独立节点，不要用可变化的未处理计数当路由键。

可在 Sampler 的 **Navigation → Sidebar** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.SidebarNav` 为准。
