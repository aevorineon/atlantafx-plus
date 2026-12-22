# SegmentedControl 分段选择

适合在同一视图内单选少量并列的显示范围。

## 实窗预览

![SegmentedControl 分段选择：三种订单视图并列，初始选择“全部”。](../assets/components/base/segmented-control.png)

三种订单视图并列，初始选择“全部”。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.SegmentedControl;
import atlantafx.base.controls.ToggleLabel;

var segments = new SegmentedControl("全部", "待发货", "已发货");
segments.getToggleGroup().selectToggle(segments.getSegments().getFirst());
segments.getToggleGroup().selectedToggleProperty().addListener((obs, before, after) ->
    System.out.println(after instanceof ToggleLabel label ? label.getText() : "未选"));
```

## 案例与预期

默认选「全部」，切换后根据显示范围重算列表，避免重新写入订单数据。

## 操作与排查

1. **配置并显示**：建立分段项，用 ToggleGroup 监听所选值并更新实际查询条件。
2. **验证**：重复切换后检查选中样式与过滤器一致；没有结果时保留选项。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `SegmentedControl(String...) / SegmentedControl(ToggleLabel...)` | 用文字或带图形的标签创建分段。 |
| `getSegments()` | 更新可观察段列表。 |
| `getToggleGroup() / setToggleGroup(ToggleGroup)` | 读取和控制当前选择。 |
| `setAnimationDuration(Duration)` | 配置分段切换的过渡。 |

## 使用边界

用于切换视图而不是导航复杂层级。处理 selectedToggle 为空的回调，避免在全删分段时直接转型。

可在 Sampler 的 **Navigation → SegmentedControl** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.SegmentedControl` 为准。
