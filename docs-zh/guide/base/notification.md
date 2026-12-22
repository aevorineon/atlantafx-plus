# Notification 应用内通知

通知组件可嵌进自己的消息区，支持显式主动作和更多操作。

## 实窗预览

![Notification 应用内通知：页面通知带“查看”主动作和次级菜单。](../assets/components/base/notification.png)

页面通知带“查看”主动作和次级菜单。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.Notification;
import javafx.scene.control.Button;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.VBox;

var tray = new VBox();
var notification = new Notification("库存报表准备就绪");
var open = new Button("查看");
open.setOnAction(event -> open.setText("已查看"));
notification.setPrimaryActions(open);
notification.setSecondaryActions(new MenuItem("了解报表口径"));
notification.setOnClose(event -> tray.getChildren().remove(notification));
tray.getChildren().add(notification);
```

## 案例与预期

查看操作示例只更新按钮文字；接入真实应用时再把回调换成打开当前报表。

## 操作与排查

1. **配置并显示**：把可立即行动的主按钮放入 primaryActions，把帮助等弱动作放入 secondaryActions。
2. **验证**：关闭此通知只移除自身；不要把它当成 OS 托盘气泡。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `Notification(String) / Notification(String, Node)` | 设置正文和可选图标。 |
| `setPrimaryActions(Button...)` | 配置直接显示的操作按钮。 |
| `setSecondaryActions(MenuItem...)` | 配置菜单操作。 |
| `messageProperty() / graphicProperty()` | 更新展示内容。 |
| `setOnClose(handler)` | 接收用户关闭事件。 |

## 使用边界

它不是桌面托盘通知，也不会自动管理堆叠、屏幕定位或生命周期；页面宿主负责附加和移除。

可在 Sampler 的 **Feedback → Notification** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.Notification` 为准。
