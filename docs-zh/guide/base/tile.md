# Tile 设置项

用一行标题、说明、可选图形和右侧动作组织设置页面。

## 实窗预览

![Tile 设置项：标题、说明和右侧 ToggleSwitch 组成可复用设置行。](../assets/components/base/tile.png)

标题、说明和右侧 ToggleSwitch 组成可复用设置行。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.Tile;
import atlantafx.base.controls.ToggleSwitch;

var density = new ToggleSwitch();
var tile = new Tile("紧凑布局", "减少列表行间距");
tile.setAction(density);
```

## 案例与预期

切换紧凑布局开关，监听 selectedProperty 并给列表调整密度样式。

## 操作与排查

1. **配置并显示**：把设置标签放左侧，动作或当前值放在 action 槽。
2. **验证**：窄窗先验证描述可换行、切换控件没有被覆盖。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `Tile(String, String, Node)` | 构造标题、说明和图形。 |
| `setAction(Node) / actionProperty()` | 安装右侧输入件或按钮。 |
| `setActionHandler(Runnable)` | 提供行级动作。 |
| `setDescription(String) / setTitle(String)` | 从 TileBase 继承的文案入口。 |

## 使用边界

开关业务状态由 ToggleSwitch 保存或绑定；Tile 自身不写偏好文件。避免行级动作与子按钮处理同一操作两次。

可在 Sampler 的 **Containers → Tile** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.Tile` 为准。
