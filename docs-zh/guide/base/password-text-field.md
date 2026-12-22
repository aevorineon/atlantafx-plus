# PasswordTextField 密码显示切换

保留输入内容，在遮蔽和显式显示之间切换；适合用户自己核对输入。

## 实窗预览

![PasswordTextField 密码显示切换：截图里的示例文本已遮盖，下面是显示密码开关。](../assets/components/base/password-text-field.png)

截图里的示例文本已遮盖，下面是显示密码开关。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.PasswordTextField;
import javafx.scene.control.CheckBox;
import javafx.scene.layout.VBox;

var field = new PasswordTextField();
field.setAccessibleText("密码");
var reveal = new CheckBox("显示密码");
field.revealPasswordProperty().bind(reveal.selectedProperty());
var view = new VBox(8, field, reveal);
```

## 案例与预期

先输入测试字符，再切换开关；预期内容不丢失，只改变可见方式。

## 操作与排查

1. **配置并显示**：把 revealPasswordProperty 绑定到可控开关；关闭对话框时清理业务持有值。
2. **验证**：检查默认遮盖和可访问名；遮盖是显示行为，不等于加密、认证或安全保存。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `getPassword() / passwordProperty()` | 读取真实密码，不要把 getText() 的表现值当凭据。 |
| `setRevealPassword(boolean) / revealPasswordProperty()` | 切换或绑定到显示开关。 |
| `PasswordTextField() / PasswordTextField(String)` | 创建空框或用初值构造；真实凭据不应硬编码。 |

## 使用边界

遮蔽只影响视觉显示，不加密。不要记录输入、演示真实账号或把密码保存到 Java Preferences。

可在 Sampler 的 **Inputs & Controls → CustomTextField** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.PasswordTextField` 为准。
