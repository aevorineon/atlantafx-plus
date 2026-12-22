# ModalBox 模态内容盒

给 ModalPane 加载一个可处理关闭、可切换内容的容器。

## 实窗预览

![ModalBox 模态内容盒：模态框居中覆盖宿主，关闭按钮在同一内容层。](../assets/components/base/modal-box.png)

模态框居中覆盖宿主，关闭按钮在同一内容层。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.layout.ModalBox;
import atlantafx.base.controls.ModalPane;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.geometry.Insets;

var pane = new ModalPane();
var close = new Button("关闭");
// ModalBox 的孩子是 AnchorPane 布局，不能把正文和按钮直接叠放。
var body = new VBox(14, new Label("修改已经保存"), close);
body.setPadding(new Insets(20, 46, 20, 20));
var box = new ModalBox(pane, body);
box.setMaxSize(320, 142);
close.setOnAction(event -> box.close());
var open = new Button("打开提示");
open.setOnAction(event -> pane.show(box));
var root = new StackPane(open, pane);
```

## 案例与预期

点击打开和关闭验证一次完整周期。带输入的应用弹层应在确定时再提交。

## 操作与排查

1. **配置并显示**：先建立 ModalPane，再把 ModalBox 挂进它，同时为关闭动作调用 close。
2. **验证**：验证 Tab 不误跳入背景层；根据业务需求测试 Esc、取消和确认。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `ModalBox(ModalPane, Node...)` | 显式绑定宿主并提供内容。 |
| `ModalBox(String selector, Node...)` | 需要时可通过约定选择器查找宿主。 |
| `addContent(Node) / close()` | 追加内容或关闭当前盒。 |
| `setOnClose(handler) / setClearOnClose(boolean)` | 关闭事件及内容清理策略。 |

## 使用边界

独立窗口使用 JavaFX Dialog；ModalBox 只在同场景构建内容。默认宿主查找依赖节点树，示例优先显式传 ModalPane。

正文与按钮需要 Vertical/Horizontal 布局（如 VBox），因为 ModalBox 本身是 AnchorPane。右上方保留空间给内置关闭按钮，不让正文抢焦点或遮挡关闭按钮。

可在 Sampler 的 **Containers → ModalPane** 查看相关演示；本页以当前源码中的 `atlantafx.base.layout.ModalBox` 为准。
