# Popover 带箭头气泡

从当前节点旁弹出补充信息或短交互，箭头指向与内容有关的按钮。

## 实窗预览

![Popover 带箭头气泡：“库存口径”按钮下方打开真实箭头浮层。](../assets/components/base/popover.png)

“库存口径”按钮下方打开真实箭头浮层。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.Popover;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

var about = new Button("库存口径");
var popover = new Popover(new Label("可售库存 = 现货 − 预留"));
popover.setArrowLocation(Popover.ArrowLocation.TOP_CENTER);
popover.setDetachable(false);
about.setOnAction(event -> popover.show(about));
```

## 案例与预期

按「库存口径」显示公式，点击外部或按适用关闭键返回。

## 操作与排查

1. **配置并显示**：把 popover 绑定到仍处于可见 Scene 的锚点；根据空间试不同箭头朝向。
2. **验证**：挨着窗口边缘打开，检查文字、键盘返回和关闭行为。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `show(Node) / hide()` | 依附可见节点打开；关闭浮层。 |
| `setContentNode(Node)` | 更新浮层内容。 |
| `setArrowLocation(ArrowLocation)` | 选择箭头所在的边及方向位置。 |
| `setArrowSize(double) / setArrowIndent(double) / setCornerRadius(double)` | 调整气泡几何。 |
| `setDetachable(boolean) / setAnimated(boolean)` | 控制分离和过渡。 |

## 使用边界

应先把宿主节点挂入可见窗口。按钮与弹层间的交互要可用键盘完成；不应把不可撤销操作只藏在悬停浮层。

可在 Sampler 的 **Containers → Popover** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.Popover` 为准。
