# InputGroup 组合输入

把连续操作的输入控件、按钮、标签拼接为一个主题感知的水平组。

## 实窗预览

![InputGroup 组合输入：SKU 前缀、文本输入和查找动作成组显示。](../assets/components/base/input-group.png)

SKU 前缀、文本输入和查找动作成组显示。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.layout.InputGroup;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

var code = new TextField();
code.setAccessibleText("商品 SKU");
var search = new Button("查找");
search.setOnAction(event -> System.out.println(code.getText()));
var input = new InputGroup(new Label("SKU"), code, search);
```

## 案例与预期

输入 SKU 点击查找，组件视觉连接而按钮、文本框仍是两个单独的键盘焦点。

## 操作与排查

1. **配置并显示**：为输入项设置清晰可访问名；把查找与清空分别接到真实的业务动作。
2. **验证**：检查不同尺寸下的圆角拼接，给文本输入而非按钮分配剩余宽度。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `InputGroup() / InputGroup(Node...)` | 构造组合，按给定顺序排列。 |
| `getChildren()` | 用 JavaFX 布局接口添加、替换或移除控件。 |

## 使用边界

InputGroup 仅负责布局样式，不做校验、补全或提交。窄窗管理输入框最小宽度并为图标按钮加可访问名。

可在 Sampler 的 **Containers → InputGroup** 查看相关演示；本页以当前源码中的 `atlantafx.base.layout.InputGroup` 为准。
