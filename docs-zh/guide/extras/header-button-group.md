# HeaderButtonGroup 窗口按钮组

为新建 Stage 的扩展标题区安装原版窗口按钮组。

## 实窗预览

![HeaderButtonGroup 窗口按钮组：真实 JavaFX 扩展窗口中的原版标题按钮组。](../assets/components/base/header-button-group.png)

真实 JavaFX 扩展窗口中的原版标题按钮组。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.decorations.HeaderButtonGroup;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HeaderBar;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

var window = new Stage();
window.initStyle(StageStyle.EXTENDED);
var header = new HeaderBar();
header.setLeft(new Label("库存报告"));
var chrome = HeaderButtonGroup.standardGroup();
chrome.install(header, window);
var root = new BorderPane(new Label("报表内容"));
root.setTop(header);
window.setScene(new Scene(root, 520, 320));
window.setOnCloseRequest(event -> chrome.uninstall(header, window));
window.show();
```

## 案例与预期

在 Sampler 切换预览使用的标题样式与操控按钮，不改变工作台主窗口。

## 操作与排查

1. **配置并显示**：在支持 EXTENDED 的环境初始化窗口，调用 install 安装到 HeaderBar。
2. **验证**：关闭或移除专用标题栏时 uninstall；窗口管理器行为不能由截图推断。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `standardGroup() / utilityGroup() / closeOnlyGroup()` | 选择标题按钮组合。 |
| `install(HeaderBar, Stage) / uninstall(HeaderBar, Stage)` | 安装和清理窗口动作。 |
| `install(HeaderBar, Stage, Alignment)` | 显式指定对齐。 |
| `getButton(HeaderButtonType)` | 获取组中某种操作按钮。 |

## 使用边界

StageStyle 必须先于显示设置。JavaFX 27 的预览能力须启用；源码中 Sampler 已配置相应 JVM 参数。工作台用自绘窗口，不依赖这个模块。

可在 Sampler 的 **General → Decorations** 查看相关演示；本页以当前源码中的 `atlantafx.decorations.HeaderButtonGroup` 为准。
