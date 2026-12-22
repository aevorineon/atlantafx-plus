# CaptionMenuItem 菜单内说明

在工具菜单中插入非命令标题，把操作按业务用途分组。

## 实窗预览

![CaptionMenuItem 菜单内说明：原版菜单打开后显示“状态操作”组标题及可执行项。](../assets/components/base/caption-menu-item.png)

原版菜单打开后显示“状态操作”组标题及可执行项。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.CaptionMenuItem;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;

var menu = new Menu("订单");
var heading = new CaptionMenuItem("状态操作");
menu.getItems().addAll(heading, new MenuItem("标记已发货"));
```

## 案例与预期

展开订单菜单，说明文字位于「标记已发货」上方。切换到禁用或空订单状态时仍可保留说明。

## 操作与排查

1. **配置并显示**：用 CaptionMenuItem 分隔操作组，把真正执行动作的回调放到普通 MenuItem。
2. **验证**：用键盘打开菜单，焦点应落到可执行项，而不是标题。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `CaptionMenuItem(String)` | 用文字构造说明项。 |
| `titleProperty() / setTitle(String)` | 观察或更新说明文字。 |

## 使用边界

需要执行任务的条目应使用普通 MenuItem；说明项不承担动作。

可在 Sampler 的 **Navigation → MenuBar** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.CaptionMenuItem` 为准。
