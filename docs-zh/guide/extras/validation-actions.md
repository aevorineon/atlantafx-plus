# Validation Actions 校验结果动作

将校验结果映射为文字、节点状态或可组合动作，不需要把同样的判断散在多个回调。

## 实窗预览

![Validation Actions 校验结果动作：TextAction 将真实验证结果写入错误标签；这是工具的效果，不是独立组件。](../assets/components/base/validation-actions.png)

TextAction 将真实验证结果写入错误标签；这是工具的效果，不是独立组件。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.validation.actions.TextAction;
import atlantafx.validation.Rule;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

var field = new TextField();
var error = new Label();
var rule = Rule.on(field.textProperty())
    .must(text -> text != null && !text.isBlank())
    .failMessage("请输入内容")
    .onValidated(new TextAction(error));
rule.revalidate();
```

## 案例与预期

比较空值与填写后两种结果；在成功时检查过期错误是否消失。

## 操作与排查

1. **配置并显示**：给 Rule 注册动作，并在当前页面保存目标节点引用。
2. **验证**：修正输入触发复验，检查旧错误文案是否清除而不是只换颜色。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `TextAction(Label...)` | 把错误文字放到说明标签。 |
| `StyleClassAction(String, Node...) / PseudoClassAction(PseudoClass, Node...)` | 切换样式或伪类。 |
| `TooltipAction(Node...) / VisibleAction(Node...) / DisableAction(Node...)` | 控制提示、显隐或禁用状态。 |
| `CompositeAction / ThrowingAction` | 组合动作或在不符合条件时显式中断。 |

## 使用边界

错误不能只靠颜色表达。可根据失败信息更新可访问文字；不要用禁用按钮替代字段级解释。

当前 Sampler 没有这部分的专用导航；可核对可选 validation 模块中的源码和测试。本页以当前源码中的 `atlantafx.validation.actions.TextAction` 为准。
