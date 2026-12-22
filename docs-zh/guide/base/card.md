# Card 内容卡片

以头部、副标题、正文和底部四个槽位组合一张主题感知卡片。

## 实窗预览

![Card 内容卡片：一张卡片同时展示主标题、副标题、内容和操作区。](../assets/components/base/card.png)

一张卡片同时展示主标题、副标题、内容和操作区。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.Card;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

var card = new Card();
card.setHeader(new Label("库存预警"));
card.setSubHeader(new Label("按当前库存计算"));
card.setBody(new Label("3 个 SKU 需要补货"));
card.setFooter(new Button("查看明细"));
```

## 案例与预期

把示例卡片放到仪表板，分别替换正文和页脚；主题切换时保持结构。

## 操作与排查

1. **配置并显示**：标题尽量短；内容区放可扩展的布局，按钮动作放页脚。
2. **验证**：缩小窗口时检查正文是否换行、主要按钮是否仍可见。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `setHeader(Node) / setSubHeader(Node)` | 为标题区填充节点。 |
| `setBody(Node)` | 设置主要内容。 |
| `setFooter(Node)` | 追加页脚、按钮或说明。 |
| `headerProperty() / bodyProperty()` | 将槽位和应用属性绑定。 |

## 使用边界

Card 不是 Dialog；布局由父容器决定，槽位不自动拉伸复杂表单。每个 JavaFX Node 只能有一个父节点。

可在 Sampler 的 **Containers → Card** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.Card` 为准。
