# Calendar 月历

在页面内展示一个可选日期的月历；适合订单日期、值班或盘点计划，不必打开 DatePicker 弹窗。

## 实窗预览

![Calendar 月历：显示月份网格和左侧周号。](../assets/components/base/calendar.png)

显示月份网格和左侧周号。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.Calendar;
import java.time.LocalDate;

var calendar = new Calendar(LocalDate.now());
calendar.setShowWeekNumbers(true);
calendar.valueProperty().addListener((observable, oldDate, selected) -> {
    if (selected != null) System.out.println("所选日期：" + selected);
});
```

## 案例与预期

选日期后观察控制台。用于订单筛选时，再把日期按业务时区换算成查询时间范围。

## 操作与排查

1. **配置并显示**：初始化已有日期，监听 valueProperty，必要时关闭周号以节省空间。
2. **验证**：切换月底或闰年后检查返回 LocalDate；时区在业务转换日期时另行决定。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `Calendar(LocalDate)` | 设置初始日期，也可无参构造。 |
| `valueProperty() / setValue(LocalDate)` | 双向绑定或设置选中日期。 |
| `setDayCellFactory(callback)` | 自定义日期单元，例如标记休息日。 |
| `setShowWeekNumbers(boolean) / setChronology(Chronology)` | 配置周编号和历法。 |
| `setTopNode(Node) / setBottomNode(Node)` | 为月历顶部和底部增加内容。 |

## 使用边界

选中值可为 null。DateCell 可重复使用；重写 updateItem 时要清理上一次的禁用和样式状态。月历本身不定义业务时区。

可在 Sampler 的 **Inputs & Controls → Calendar** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.Calendar` 为准。
