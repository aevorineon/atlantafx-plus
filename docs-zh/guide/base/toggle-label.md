# ToggleLabel 可选中标签

表现为标签但实现 Toggle，适用于 SegmentedControl 或自行组合互斥选择。

## 实窗预览

![ToggleLabel 可选中标签：“浅色”“深色”标签处在同一个 ToggleGroup。](../assets/components/base/toggle-label.png)

“浅色”“深色”标签处在同一个 ToggleGroup。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.ToggleLabel;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;

var group = new ToggleGroup();
var light = new ToggleLabel("浅色");
var dark = new ToggleLabel("深色");
light.setToggleGroup(group);
dark.setToggleGroup(group);
light.setSelected(true);
var line = new HBox(8, light, dark);
```

## 案例与预期

对比手动成组与 SegmentedControl；实际业务在选项变化时再做主题应用。

## 操作与排查

1. **配置并显示**：把选项加入同一个组，明确初始选项，再监听 selectedToggle。
2. **验证**：键盘遍历和点击后核对单选状态与界面效果保持同步。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `ToggleLabel(String) / ToggleLabel(String, Node)` | 创建段标题和图形。 |
| `selectedProperty() / setSelected(boolean)` | 读取或设置选择状态。 |
| `setToggleGroup(ToggleGroup)` | 加入 JavaFX 互斥组。 |
| `getIndex()` | 读取分段容器分配的索引。 |

## 使用边界

要有原版分段键鼠行为，优先让 SegmentedControl 管理标签。单独使用时检验键盘可达性和对比度。

可在 Sampler 的 **Navigation → SegmentedControl** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.ToggleLabel` 为准。
