# Message 页面消息

把状态说明放在当前页面中。消息的级别由主题样式表达；它本身不创建窗口。

## 实窗预览

![Message 页面消息：草稿保存提示放在页面流内，使用成功样式。](../assets/components/base/message.png)

草稿保存提示放在页面流内，使用成功样式。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.Message;
import atlantafx.base.theme.Styles;
import javafx.scene.layout.VBox;

var parent = new VBox();
var message = new Message("草稿已保存", "确认后才会预留库存。");
message.getStyleClass().add(Styles.SUCCESS);
message.setOnClose(event -> parent.getChildren().remove(message));
parent.getChildren().add(message);
```

## 案例与预期

创建草稿后展示这条消息，点关闭只移除界面节点，不撤销保存。

## 操作与排查

1. **配置并显示**：将 message 插入业务面板，并在 onClose 里从相同父容器移除。
2. **验证**：操作未成功持久化前，不触发成功文案；较长的详情应保留可读性。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `Message(String title, String description, Node graphic)` | 构造标题、说明和图标。 |
| `setOnClose(handler)` | 让皮肤提供关闭行为，并由宿主决定如何移除。 |
| `setActionHandler(Runnable)` | 安装消息动作回调。 |
| `setTitle(String) / setDescription(String) / setGraphic(Node)` | 由 TileBase 继承的展示属性。 |

## 使用边界

Message 不自动定时消失。需要定时定位的扩展消息时改用 PLUS 的窗口内消息；系统通知由另一层处理。

可在 Sampler 的 **Feedback → Message** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.Message` 为准。
