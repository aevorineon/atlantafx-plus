# MaskTextField 掩码输入框

限制字符位置与分隔符，例如按仓位号的展示规则输数字。

## 实窗预览

![MaskTextField 掩码输入框：仓位号按三位数字加三位数字的掩码显示。](../assets/components/base/mask-text-field.png)

仓位号按三位数字加三位数字的掩码显示。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.MaskTextField;
var location = new MaskTextField("999-999");
location.setAccessibleText("仓位号，三位数字加三位数字");
location.textProperty().addListener((observable, before, after) ->
    System.out.println(after));
```

## 案例与预期

尝试录入数字 001023，再尝试字母，观察分隔符和字符限制；提交前检查仓位是否存在。

## 操作与排查

1. **配置并显示**：先选择固定格式掩码；从业务输入读取实际文本，再做长度或合法性校验。
2. **验证**：粘贴带分隔符的仓位号，并验证 Delete、退格及空值。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `MaskTextField(String mask)` | 按掩码创建；9 表示数字位置。 |
| `MaskTextField(String text, List<MaskChar>)` | 用 MaskChar 列表构造专用字符规则。 |
| `maskProperty() / setMask(String)` | 查看或切换字符串掩码。 |
| `getText()` | 读取显示文本；提交前按业务规则再校验。 |

## 使用边界

字符外形合规不表示仓位真实存在，也不表示掩码已经填满；校验不要只依赖格式化。

可在 Sampler 的 **Inputs & Controls → CustomTextField** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.MaskTextField` 为准。
