# Spacer 弹性间距

在 HBox/VBox 中以空白分配剩余空间，或保留固定间距。

## 实窗预览

![Spacer 弹性间距：横向排布时，空白将“新订单”与“保存”分到两侧。](../assets/components/base/spacer.png)

横向排布时，空白将“新订单”与“保存”分到两侧。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.Spacer;
import javafx.geometry.Orientation;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

var row = new HBox(new Label("新订单"),
    new Spacer(Orientation.HORIZONTAL), new Button("保存"));
```

## 案例与预期

拖大窗口，标题和保存按钮仍贴两端；把弹性构造换成 Spacer(12) 比较变化。

## 操作与排查

1. **配置并显示**：在允许增长的布局中插入同方向 Spacer；多个 Spacer 会一起分配富余。
2. **验证**：缩窄父容器时不要给 Spacer 固定大宽度，先保证主要操作可访问。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `Spacer() / Spacer(Orientation)` | 构造按所在方向扩展的空白。 |
| `Spacer(double) / Spacer(double, Orientation)` | 指定固定间距。 |

## 使用边界

Spacer 根据方向设置 HBox/VBox 布局约束；放在无对应约束的父容器时不是通用对齐工具。

可在 Sampler 的 **Navigation → Sidebar（布局组合）** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.Spacer` 为准。
