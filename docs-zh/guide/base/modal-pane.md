# ModalPane 同场景模态层

在同一 Scene 建立遮罩和内容区的弹层。将它与主页面放在 StackPane 中，再把需要显示的节点传给 show。

## 实窗预览

![ModalPane 同场景模态层：真实 ModalPane 在页面内调暗背景并展示内容。](../assets/components/base/modal-pane.png)

真实 ModalPane 在页面内调暗背景并展示内容。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.ModalPane;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

var modal = new ModalPane();
var open = new Button("查看说明");
var close = new Button("关闭");
open.setOnAction(event -> modal.show(close));
close.setOnAction(event -> modal.hide(true));
var root = new StackPane(open, modal);
```

## 案例与预期

点开说明后背景遮罩与按钮一同出现；点关闭回到主页面。可与 ModalBox 一起组织卡片。

## 操作与排查

1. **配置并显示**：把普通宿主和 ModalPane 叠放，不要用透明矩形冒充可交互弹层。
2. **验证**：确认关闭后背景恢复、原来的按钮还能聚焦和操作。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `show(Node) / hide() / hide(boolean clear)` | 显示指定节点；关闭时可清空引用。 |
| `setAlignment(Pos)` | 配置弹层内容对齐。 |
| `setPersistent(boolean)` | 控制外部点击/默认键盘关闭策略。 |
| `usePredefinedTransitionFactories(Side)` | 启用指定方向的现成过渡。 |
| `setInTransitionFactory(factory) / setOutTransitionFactory(factory)` | 接入自定义 JavaFX Animation。 |

## 使用边界

这是应用内覆盖层而不是操作系统窗口；不要把它当作 Stage 模态。持久弹层务必给用户可达的取消或关闭按钮。

可在 Sampler 的 **Containers → ModalPane** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.ModalPane` 为准。
