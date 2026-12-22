# HeaderButton 窗口标题按钮

扩展窗口的按钮模型，使用 JavaFX HeaderButtonType 表明最小化、最大化或关闭语义。

## 实窗预览

![HeaderButton 窗口标题按钮：显示关闭类型的真实单个 HeaderButton。](../assets/components/base/header-button.png)

显示关闭类型的真实单个 HeaderButton。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.decorations.HeaderButton;
import javafx.scene.layout.HeaderButtonType;

var close = new HeaderButton(HeaderButtonType.CLOSE);
```

## 案例与预期

在 HeaderButtonGroup 中放入 close，点击关闭后验证实际新建的窗口正常退出。

## 操作与排查

1. **配置并显示**：为标准动作设置 HeaderButtonType；有系统行为需求时优先由组管理动作。
2. **验证**：光展示按钮不会自动替代系统标题栏，在目标平台验证关闭动作。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `HeaderButton(HeaderButtonType)` | 声明窗口操作类型。 |
| `getType()` | 读取按钮类型。 |
| `HeaderButtonGroup.install(HeaderBar, Stage)` | 让集合把按钮放到标题栏并绑定窗口动作。 |

## 使用边界

使用可选 `atlantafx.decorations`。依赖 JavaFX 27 的预览 HeaderBar API，不能从按钮样例推断 Windows/macOS 的系统表现。

可在 Sampler 的 **General → Decorations** 查看相关演示；本页以当前源码中的 `atlantafx.decorations.HeaderButton` 为准。
