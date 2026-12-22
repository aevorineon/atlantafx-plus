# 主题系统与设计令牌

原版 Base 负责 JavaFX user-agent 样式。组合项目带 7 套原版主题与 6 套额外主题，PLUS 样式随当前主题适配。

## 实窗预览

![主题系统与设计令牌：Primer Light 的同一场景中展示强调按钮、普通按钮和选择控件。](../assets/components/base/themes.png)

Primer Light 的同一场景中展示强调按钮、普通按钮和选择控件。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.theme.ThemeManager;
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.ScaffoldThemes;
import atlantafx.base.theme.Styles;
import javafx.scene.control.Button;

ThemeManager.instance().setTheme(new PrimerLight());
var button = new Button("保存");
button.getStyleClass().add(Styles.ACCENT);
// 也可用 new ScaffoldThemes.MistBlue() 换成雾蓝晨光。
```

## 案例与预期

在同一运行窗口按主题切换；保持语义样式类不变，观察底色、描边和对比。

## 操作与排查

1. **配置并显示**：跟随主题或用 Scene CSS 细调；修改主题不要改变控件构造和业务模型。
2. **验证**：亮暗主题各核对焦点、禁用和对比度，不把本截图颜色当作生产固定值。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `ThemeManager.instance().setTheme(Theme)` | 应用当前主题。 |
| `Theme.getName() / isDarkMode()` | 展示名称或判断亮暗。 |
| `Theme.getUserAgentStylesheet()` | 用户代理样式资源。 |
| `ThemeManager.themeProperty()` | 观察全局主题变化。 |
| `ScaffoldThemes.all()` | 六套组合扩展主题列表。 |
| `Styles.ACCENT / SUCCESS / WARNING / DANGER` | 添加语义样式类而非写死颜色。 |

原版：Primer Light/Dark、Nord Light/Dark、Cupertino Light/Dark、Dracula。扩展：清透日常、专注绿洲、琥珀复核、深海夜航、石墨夜幕、雾蓝晨光。

## 使用边界

控件语义和实际色值分离；自有 CSS 使用查询色，并在亮暗主题各验证一遍。主题切换本身不会保存偏好；PLUS 另用 PulsStyles 挂接 Scene。

可在 Sampler 的 **General → Theme** 查看相关演示；本页以当前源码中的 `atlantafx.base.theme.ThemeManager` 为准。

## 六套扩展的外观规格

| 名称 | 主题类 | 默认画布 / 浮层 | 主操作色 | 基础按钮圆角 | 标准表格行高 |
| --- | --- | --- | --- | --- | --- |
| 清透日常 | `ClearDay` | `#eff5fc` / `#ffffff` | `#205d9d` | 8 px | 31 px |
| 专注绿洲 | `FocusOasis` | `#edf6f1` / `#ffffff` | `#17674c` | 11 px | 35 px |
| 琥珀复核 | `AmberReview` | `#f6f1ea` / `#fffefa` | `#8a4b10` | 5 px | 33 px |
| 深海夜航 | `MidnightBlue` | `#111a29` / `#19263a` | `#82b4fb` | 7 px | 36 px |
| 石墨夜幕 | `GraphiteNight` | `#191a1e` / `#222328` | `#c4a7f5` | 3 px | 29 px |
| 雾蓝晨光 | `MistBlue` | `#eef2fd` / `#ffffff` | `#7599e9` | 14 px | 38 px |

六套配色取自 fx-admin-scaffold 0.11.0，布局、品牌和登录页没有复制到该组合。控件几何由本项目定义，表中的行高表示基础规格，紧凑行或自定义字号不是固定高度。通用控件使用 `-color-bg-default`、`-color-bg-overlay`、`-color-fg-default`、`-color-accent-emphasis` 等查询色；`-scaffold-*` 仅这六套主题存在。深海夜航和石墨夜幕是深色主题。

## 仅在维护 SCSS 时重新生成

普通构建使用提交到源码的 CSS，不下载或运行 Sass。修改 SCSS 后才运行：

```text
mvn -P regenerate-css -pl styles,sampler -am compile
```

该维护配置固定 Dart Sass 1.54.5。核对 `styles/src/scaffold/_palettes.scss`、`_geometry.scss` 与 `styles/dist/`，一并提交更新后的 CSS。维护者可用 `SASS_BIN=/path/to/sass bash qa/verify-css-assets.sh` 逐字节核对。JavaFX 生成 BSS 或 CSS manifest 是另一件事，不应误报为每次启动都重编 Sass。
