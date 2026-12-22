# Decoration 工具化标题主题

标题栏专用的视觉主题资源，与内容区的 AtlantaFX 全局主题分开管理。

## 实窗预览

![Decoration 工具化标题主题：HeaderBar 使用 Fluent Light 标题资源和原版 HeaderButton。](../assets/components/base/decoration.png)

HeaderBar 使用 Fluent Light 标题资源和原版 HeaderButton。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.decorations.Decoration;
import javafx.scene.layout.HeaderBar;

var header = new HeaderBar();
var decoration = Decoration.FLUENT_LIGHT;
header.getStylesheets().add(decoration.getStylesheet());
```

## 案例与预期

在浅色与深色内容主题下各选择同走向的标题主题，比较关闭及最大化图标的清晰度。

## 操作与排查

1. **配置并显示**：选择适合内容主题明暗的标题资源；独立设置 header 的 stylesheet。
2. **验证**：不同桌面支持程度不同，自绘覆盖需要验证拖动、最大化与系统控件。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `Decoration.values()` | 枚举该模块的内置风格。 |
| `getId() / getName() / isDark()` | 展示元数据。 |
| `getStylesheet()` | 返回标题装饰的 CSS 资源。 |

## 维护主题资源

源码位于 `decorations/src/main/theme-gen/`；文件名区分窗口激活/非激活以及 normal、hover、pressed、disabled。只在维护主题时使用 Python 3、svgexport 与项目内 `generate-theme.py -i <主题目录>`，用 `metadata.cfg` 调整图标集。运行 Sampler 不需要这一生成环节。

## 使用边界

仅影响扩展标题区；切换时移除旧装饰 CSS 防止重复。其资源不随系统主题自动切换，应用需要明确选择。

可在 Sampler 的 **General → Decorations** 查看相关演示；本页以当前源码中的 `atlantafx.decorations.Decoration` 为准。
