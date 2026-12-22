# Typography 排版样式

使用 AtlantaFX 样式常量建立标题、正文与辅助说明的层次。

## 实窗预览

![Typography 排版样式：同一画面显示标准段落标题和弱化提示。](../assets/components/base/typography.png)

同一画面显示标准段落标题和弱化提示。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.theme.Styles;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

var heading = new Label("库存概览");
heading.getStyleClass().add(Styles.TITLE_2);
var hint = new Label("按当前库存计算");
hint.getStyleClass().addAll(Styles.TEXT_SMALL, Styles.TEXT_MUTED);
var view = new VBox(8, heading, hint);
```

## 案例与预期

将标题和数据说明放在同一卡片，切换深浅色，核对正文可读性。

## 操作与排查

1. **配置并显示**：使用 Styles 提供的字号、字重和语义文字类，不在每处写随意字号。
2. **验证**：对中文长标题、缩放和多主题对比度做复验。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `Styles.TITLE_1 ... TITLE_4` | 标题层次。 |
| `Styles.TEXT_SMALL / TEXT_CAPTION` | 紧凑文字。 |
| `Styles.TEXT_BOLD / TEXT_ITALIC / TEXT_UNDERLINED` | 正文强调。 |
| `Styles.TEXT_MUTED / TEXT_SUBTLE / TEXT_ON_EMPHASIS` | 与当前主题匹配的文字色。 |

## 使用边界

Typography 是组合样式，不是 Java 控件类。文字颜色不能是状态的唯一信息来源。

可在 Sampler 的 **General → Typography** 查看相关演示；本页以当前源码中的 `atlantafx.base.theme.Styles` 为准。
