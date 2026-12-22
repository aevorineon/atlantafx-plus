# SidebarSection 侧栏分区标题

给侧栏条目划分视觉组，而不提供另一个可折叠层级。

## 实窗预览

![SidebarSection 侧栏分区标题：“运营”分区标题出现在报表项上方。](../assets/components/base/sidebar-section.png)

“运营”分区标题出现在报表项上方。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.SidebarSection;
import atlantafx.base.controls.Sidebar;
import atlantafx.base.controls.SidebarNav;

var sidebar = new Sidebar<String>();
sidebar.getItems().addAll(new SidebarSection<>("运营"),
    new SidebarNav<>("报表"));
```

## 案例与预期

在侧栏加「运营」后观察下方独立的报表项，标题不执行路由。

## 操作与排查

1. **配置并显示**：用 SidebarSection 区隔项目集合，不把它当作可选择的导航页。
2. **验证**：用键盘定位报表项目，确保分区标题与标题职责一致。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `SidebarSection(String)` | 创建静态分区标题。 |
| `SidebarSection(String, Node)` | 增加标题附件。 |
| `setText(String) / setAccessory(Node)` | 更新显示内容。 |

## 使用边界

它不是选中项，也不像 SidebarGroup 一样容纳子条目。把标题与导航项分别放到 Sidebar 的列表。

可在 Sampler 的 **Navigation → Sidebar** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.SidebarSection` 为准。
