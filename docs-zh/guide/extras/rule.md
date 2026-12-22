# Rule 字段校验规则

为一个 ObservableValue 定义 JavaFX 表单的检查链；支持手动和自动复验。

## 实窗预览

![Rule 字段校验规则：JavaFX SKU 字段的空值错误来自实际 Rule 与 TextAction。](../assets/components/base/rule.png)

JavaFX SKU 字段的空值错误来自实际 Rule 与 TextAction。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.validation.Rule;
import atlantafx.validation.actions.TextAction;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;

var sku = new TextField();
var error = new Label();
var rule = Rule.on(sku.textProperty(), "SKU")
    .must(value -> value != null && !value.isBlank())
    .failMessage("SKU 不能为空")
    .onValidated(new TextAction(error));
rule.revalidate();
```

## 案例与预期

空输入时显示错误；输入测试 SKU 后再次复验，预期错误清除。

## 操作与排查

1. **配置并显示**：构造 must 条件，设置简短失败文案，安装动作后触发 revalidate。
2. **验证**：依次输入空白和有效 SKU，检查提示、结果和业务提交三个方面。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `Rule.on(ObservableValue<T>, String)` | 选择待校验属性并给规则命名。 |
| `must(Predicate) / failMessage(String) / failCode(int)` | 增加检查、文案和错误码。 |
| `when(Predicate) / given(Condition<T>)` | 控制特定检查或规则的前置条件。 |
| `immediate() / revalidate()` | 启动实时或手动检查。 |
| `resultProperty() / dispose()` | 观察验证结果，生命周期结束时释放订阅。 |

## 使用边界

模块为可选 `atlantafx.validation`，源码可用 `mvn -pl validation -am package` 构建。不引入远端校验或权限；耗时检查在业务层处理。

当前 Sampler 没有这部分的专用导航；可核对可选 validation 模块中的源码和测试。本页以当前源码中的 `atlantafx.validation.Rule` 为准。
