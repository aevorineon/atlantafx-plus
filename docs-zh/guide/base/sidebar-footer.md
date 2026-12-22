# SidebarFooter 侧栏底部

用于保存个人设置、用户信息或附带菜单入口。

## 实窗预览

![SidebarFooter 侧栏底部：真实侧栏底部显示用户入口，视觉上独立于业务路由。](../assets/components/base/sidebar-footer.png)

真实侧栏底部显示用户入口，视觉上独立于业务路由。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.SidebarFooter;
import atlantafx.base.controls.Sidebar;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;

var sidebar = new Sidebar<String>();
sidebar.setFooter(new SidebarFooter<>("个人设置", new Label("我")));
sidebar.setFooterMenu(new ContextMenu(new MenuItem("通知偏好")));
```

## 案例与预期

把通知偏好操作放到页脚菜单，当业务导航滚动时仍可查找该入口。

## 操作与排查

1. **配置并显示**：页脚内容适合账户和本地设置；次级功能可交给 footerMenu。
2. **验证**：展开菜单再关闭，避免把页脚当成顶部路由造成高亮错误。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `SidebarFooter(String, Node) / SidebarFooter(String, Node, Node)` | 创建底部文字、图形和附件。 |
| `Sidebar.setFooter(SidebarFooter) / Sidebar.setFooterMenu(ContextMenu)` | 安装底部及菜单。 |
| `setText(String) / setGraphic(Node)` | 显示用户或当前环境。 |

## 使用边界

不等于身份管理；真实权限由应用层校验，不从显示文字判断。

可在 Sampler 的 **Navigation → Sidebar** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.SidebarFooter` 为准。
