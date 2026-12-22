# TabContextMenu 标签菜单

上下文菜单可从同一实例识别当前标签，方便共享菜单定义。

## 实窗预览

![TabContextMenu 标签菜单：原版 TabContextMenu 被显示在页签区域；截图展示菜单项。](../assets/components/base/tab-context-menu.png)

原版 TabContextMenu 被显示在页签区域；截图展示菜单项。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.TabContextMenu;
import atlantafx.base.controls.Tab;
import atlantafx.base.controls.TabLine;
import javafx.scene.control.MenuItem;

var tab = new Tab("库存");
var refresh = new MenuItem("重新读取");
var menu = new TabContextMenu(refresh);
refresh.setOnAction(event -> {
    if (menu.getOwnerTab() != null) System.out.println(menu.getOwnerTab().getText());
});
tab.setContextMenu(menu);
var bar = new TabLine(tab);
```

## 案例与预期

右击标签打开菜单，选择重新读取；业务上应用应按当前标签的 ID 刷新。

## 操作与排查

1. **配置并显示**：将菜单交给 Tab 后由正常页签上下文动作打开；处理时读当前 ownerTab。
2. **验证**：逐个页签右键打开，检查归属项；手工调用通用 show 并不带上原版页签关联。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `TabContextMenu(MenuItem...)` | 创建标签上下文菜单。 |
| `getOwnerTab() / ownerTabProperty()` | 获取菜单的当前宿主。 |
| `Tab.setContextMenu(ContextMenu)` | 附加到标签。 |
| `hide()` | 隐藏菜单并让生命周期收尾。 |

## 使用边界

ownerTab 在未打开或已隐藏时可能为空；菜单动作不要依赖遗留的旧标签引用。

可在 Sampler 的 **Navigation → TabLine** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.TabContextMenu` 为准。
