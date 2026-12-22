# TabMenuButton 标签列表入口

从当前 TabLine 组织列表按钮，避免很多标签时无法导航。

## 实窗预览

![TabMenuButton 标签列表入口：页签条右侧渲染真实的页签菜单按钮。](../assets/components/base/tab-menu-button.png)

页签条右侧渲染真实的页签菜单按钮。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.TabMenuButton;
import atlantafx.base.controls.Tab;
import atlantafx.base.controls.TabLine;

var tabLine = new TabLine(new Tab("库存"), new Tab("订单"));
var menu = new TabMenuButton(tabLine);
tabLine.setRightNode(menu);
```

## 案例与预期

缩小窗口或增加标签条目，再打开列表选择被空间挤掉的选项。

## 操作与排查

1. **配置并显示**：把 TabMenuButton 关联到实际 TabLine 并设置到右槽位。
2. **验证**：打开菜单后检查项目是否指向同一个模型；页签为空时没有可切换目标。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `TabMenuButton(TabLine)` | 使用默认条目映射。 |
| `TabMenuButton(TabLine, Function<Tab, MenuItem>)` | 自定义每个菜单项。 |
| `TabLine.setRightNode(Node)` | 把列表入口挂到标签栏。 |

## 使用边界

自定义映射时保留可识别文字和选择回调。按钮不是另一个 TabLine，也不单独存业务页面。

可在 Sampler 的 **Navigation → TabLine** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.TabMenuButton` 为准。
