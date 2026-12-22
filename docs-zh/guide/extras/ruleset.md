# RuleSet 表单校验集合

把多条 Rule 组合成表单级结果，并统一决定是否提交。

## 实窗预览

![RuleSet 表单校验集合：两个真实字段提交前汇总检查，缺少品名时显示失败。](../assets/components/base/ruleset.png)

两个真实字段提交前汇总检查，缺少品名时显示失败。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.validation.RuleSet;
import atlantafx.validation.Rule;
import javafx.scene.control.TextField;

var sku = new TextField();
var title = new TextField();
var form = RuleSet.of("商品信息",
    Rule.on(sku.textProperty(), "SKU").must(value -> value != null && !value.isBlank()),
    Rule.on(title.textProperty(), "品名").must(value -> value != null && !value.isBlank()));
if (form.revalidate().valid()) System.out.println("字段可提交");
```

## 案例与预期

一个字段为空时不执行提交，修正两个字段再复验。

## 操作与排查

1. **配置并显示**：把多个字段 Rule 放进 RuleSet；调用 revalidate 后仅在 valid 时提交。
2. **验证**：一字段或多个失败分别复查；对远程业务错误另做处理。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `RuleSet.of(String, Validator<?>...)` | 按名称组合多个子规则。 |
| `cascade(Cascade)` | 决定失败时继续其他校验还是停止。 |
| `observeValid() / observeInvalid() / result()` | 读取或绑定表单级状态。 |
| `revalidate() / dispose()` | 复验或清理。 |
| `onValidated(action) / onSuccess(handler) / onFailure(handler)` | 根据总结果更新界面。 |

## 使用边界

RuleSet 只验证当前输入约束，不完成数据库持久化。真正提交失败时，界面不要显示已保存。

当前 Sampler 没有这部分的专用导航；可核对可选 validation 模块中的源码和测试。本页以当前源码中的 `atlantafx.validation.RuleSet` 为准。
