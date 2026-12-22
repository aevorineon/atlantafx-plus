# SidebarGroup 折叠导航组

侧栏内的有标题容器，管理一批 SidebarNav 条目。

## 实窗预览

![SidebarGroup 折叠导航组：展开的“商品与订单”分组含两个导航项。](../assets/components/base/sidebar-group.png)

展开的“商品与订单”分组含两个导航项。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.SidebarGroup;
import atlantafx.base.controls.Sidebar;
import atlantafx.base.controls.SidebarNav;

var group = new SidebarGroup<String>("商品与订单");
group.getItems().addAll(new SidebarNav<>("商品"), new SidebarNav<>("订单"));
group.setExpanded(true);
var sidebar = new Sidebar<String>();
sidebar.getItems().add(group);
```

## 案例与预期

先展开含两个项目的分组，再点击组头。折叠不会改变这些业务路由。

## 操作与排查

1. **配置并显示**：组名负责归类；在叶子项保存值并处理业务路由；默认按业务选择是否展开。
2. **验证**：折叠和恢复时验证选中状态，避免切组后旧内容误留。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `SidebarGroup(String, Node, Node)` | 构造组标题、图形和末端附件。 |
| `getItems()` | 编辑组中的 SidebarNav 列表。 |
| `expandedProperty() / setExpanded(boolean)` | 观察或设置展开状态。 |
| `isNotEmpty()` | 检查是否有子导航。 |

## 使用边界

使用 SidebarGroup 表达可展开组；只需要静态标题时选择 SidebarSection。

可在 Sampler 的 **Navigation → Sidebar** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.SidebarGroup` 为准。
