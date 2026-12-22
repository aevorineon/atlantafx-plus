# Check 可复用校验谓词

用现成的组合与谓词构造声明式字段规则，也可以传自己的 Predicate。

## 实窗预览

![Check 可复用校验谓词：实跑校验谓词对两字符的示例返回失败。](../assets/components/base/validation-checks.png)

实跑校验谓词对两字符的示例返回失败。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.validation.Check;
import atlantafx.validation.Rule;
import javafx.scene.control.TextField;

var field = new TextField();
var rule = Rule.on(field.textProperty()).must(
    Check.allOf(text -> text != null, text -> text != null && text.strip().length() >= 3))
    .failMessage("至少三个字符");
rule.revalidate();
```

## 案例与预期

对空值、两字符和三字符分别复验，确定边界符合文案。

## 操作与排查

1. **配置并显示**：组合限制并保证所有空值分支安全；错误文案要匹配真实规则。
2. **验证**：用两字符、三字符、空值分别测边界，然后补充多语言输入用例。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `Check.allOf(Predicate...) / anyOf(Predicate...) / noneOf(Predicate...)` | 将多个谓词组合。 |
| `Check.required(Predicate) / Check.nullable(Predicate)` | 写明空值允许策略。 |
| `Check.Strings / Numbers / Collections / Temporals` | 按值类型选用谓词库。 |

## 使用边界

长度、边界和空值处理应明确。与数据库或服务有联系的规则需由系统再次校验，不能只依赖客户端 JavaFX。

当前 Sampler 没有这部分的专用导航；可核对可选 validation 模块中的源码和测试。本页以当前源码中的 `atlantafx.validation.Check` 为准。
