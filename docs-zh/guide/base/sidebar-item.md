# SidebarItem 侧栏条目基类

为 SidebarNav、SidebarGroup、SidebarSection、头尾条目提供共享的属性和事件。

## 实窗预览

![SidebarItem 侧栏条目基类：通用侧栏项由一个实际的 SidebarNav 实例呈现，不构造抽象基类。](../assets/components/base/sidebar-item.png)

通用侧栏项由一个实际的 SidebarNav 实例呈现，不构造抽象基类。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.SidebarItem;
import atlantafx.base.controls.SidebarNav;

SidebarItem<String> item = new SidebarNav<>("商品与库存");
item.setValue("products");
item.setText("商品与库存（只读）");
```

## 案例与预期

在权限变化时更新名称或附件；值 products 仍用来指向同一工作台页面。

## 操作与排查

1. **配置并显示**：文本用于显示，value 用于业务标识；把项目加入 Sidebar 后集中监听点击。
2. **验证**：改名称时核对选中和后端标识都不受影响。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `textProperty() / valueProperty()` | 显示正文和分离的业务身份。 |
| `graphicProperty() / accessoryProperty()` | 配置前后节点。 |
| `isSelected() / isSelectedWithin()` | 区别条目被选中与其内部条目被选中。 |
| `addEventHandler(...) / removeEventHandler(...)` | 监听或释放条目事件。 |

## 使用边界

日常编程创建具体子类型；不应为了使用共享方法强制把条目变成普通 JavaFX Node。

可在 Sampler 的 **Navigation → Sidebar** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.SidebarItem` 为准。
