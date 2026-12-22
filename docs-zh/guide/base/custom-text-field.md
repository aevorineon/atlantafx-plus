# CustomTextField 附件输入框

扩展标准 TextField，在文本左右加入按钮、单位或图标。

## 实窗预览

![CustomTextField 附件输入框：左侧 SKU 标记、字段文本和右侧清除按钮属于同一个输入框。](../assets/components/base/custom-text-field.png)

左侧 SKU 标记、字段文本和右侧清除按钮属于同一个输入框。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.CustomTextField;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

var field = new CustomTextField();
field.setPromptText("查找商品");
field.setLeft(new Label("SKU"));
var clear = new Button("清除");
clear.setOnAction(event -> field.clear());
field.setRight(clear);
```

## 案例与预期

输入商品名，点「清除」后验证文本为空；在实际应用监听 textProperty 完成搜索。

## 操作与排查

1. **配置并显示**：把单位或图标放到 left 槽；不提交表单的清除放到 right 槽并给按钮提供可访问名。
2. **验证**：点击清除后重新输入，确认主字段可以继续聚焦、粘贴和编辑。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `CustomTextField() / CustomTextField(String)` | 新建输入框或预填初值。 |
| `setLeft(Node) / setRight(Node)` | 设置左右附件。 |
| `leftProperty() / rightProperty()` | 绑定附件内容。 |
| `textProperty() / setPromptText(String)` | 继续使用 JavaFX TextField 的原有 API。 |

## 使用边界

装饰附件和真正可操作的按钮要分清；为图标按钮提供可访问文字，且不要用提示文本取代输入标签。

可在 Sampler 的 **Inputs & Controls → CustomTextField** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.CustomTextField` 为准。
