# Sidebar 应用侧栏

组织产品内的主导航、页头、折叠组与用户入口。

## 实窗预览

![Sidebar 应用侧栏：真实侧栏显示概览和库存，当前页在选择模型里。](../assets/components/base/sidebar.png)

真实侧栏显示概览和库存，当前页在选择模型里。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.Sidebar;
import atlantafx.base.controls.SidebarNav;

var sidebar = new Sidebar<String>();
var home = new SidebarNav<String>("经营概览");
home.setValue("overview");
sidebar.getItems().add(home);
sidebar.setOnItemClick(event ->
    System.out.println("路由：" + event.getItem().getValue()));
```

## 案例与预期

选择「经营概览」，应用用 overview 打开业务页面；点击带展开箭头的组标题不等于导航。

## 操作与排查

1. **配置并显示**：使用固定的业务键配路由；在 setOnItemClick 记录具体 SidebarItem。
2. **验证**：切换概览与库存，确认列表选择和宿主显示同一业务页面。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `getItems()` | 添加导航项、分区标题或可折叠组。 |
| `setHeader(SidebarHeader) / setFooter(SidebarFooter)` | 配置头尾区域。 |
| `setCollapsed(boolean) / setAnimationDuration(Duration)` | 控制紧凑显示和动画。 |
| `setOnItemClick(handler) / getSelectionModel()` | 处理路由和选中项。 |
| `setFooterMenu(ContextMenu) / scrollTo(item)` | 追加底部菜单或滚动定位。 |

## 使用边界

业务路由使用 value 而不是本地化文字。折叠后保留图标和可访问名称，并给当前项可辨识的状态。

可在 Sampler 的 **Navigation → Sidebar** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.Sidebar` 为准。
