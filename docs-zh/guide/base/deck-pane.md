# DeckPane 堆叠切页容器

在一个区域维护多个逻辑界面，选择顶层或使用方向动画切换。

## 实窗预览

![DeckPane 堆叠切页容器：打开详情后在同一个 DeckPane 上切换顶层内容。](../assets/components/base/deck-pane.png)

打开详情后在同一个 DeckPane 上切换顶层内容。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.layout.DeckPane;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

var list = new Label("订单列表");
var detail = new Label("订单明细");
var deck = new DeckPane(list, detail);
deck.setTopNode(list);
var open = new Button("查看详情");
open.setOnAction(event -> deck.slideLeft(detail));
var view = new VBox(8, open, deck);
```

## 案例与预期

在列表页触发查看详情，详情放到可见顶层；应用把返回动作映射到列表节点。

## 操作与排查

1. **配置并显示**：先设初始顶层，再用业务导航切换；同一个 Node 不要同时挂到多个层。
2. **验证**：动画结束后检查当前页与键盘焦点，不把暂不可见页的节点当成当前内容。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `DeckPane(Node...) / addChildren(Insets, Node...)` | 注册可切换的面板。 |
| `setTopNode(Node) / getTopNode() / resetTopNode()` | 选择或还原顶层。 |
| `slideLeft(Node) / swipeRight(Node)` | 使用不同方向和切换风格。 |
| `isAnimationActive() / setAnimationDuration(Duration)` | 检测动画进行中或设置时长。 |
| `setBeforeShowCallback(Consumer<Node>) / setAfterHideCallback(Consumer<Node>)` | 按页面显隐管理订阅。 |

## 使用边界

切换目标必须已在容器中，不要为每次切换重复创建相同内容。长生命周期页面应清理订阅和耗时工作。

可在 Sampler 的 **Containers → DeckPane** 查看相关演示；本页以当前源码中的 `atlantafx.base.layout.DeckPane` 为准。
