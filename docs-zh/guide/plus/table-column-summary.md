# TableColumnSummary：表格底部汇总

按原生列宽呈现合计、数量或筛选汇聚结果。

## 组件实跑展示

![库存表底部出现与 SKU 和金额列对齐的合计。三笔金额总计 ¥159.00。](../assets/components/plus/table-column-summary.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 使用实际 TableColumn 创建汇总对象。
2. 绑定可观察字符串。
3. 把汇总放在 table 下方并在不再使用时释放。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。 片段内已有宿主变量按示例含义准备：`host` 为 StackPane，`anchor` 为界面上的控件，`owner` 为窗口；`scene`、`image`、`table` 与 `amountColumn` 为实际场景、图像、表格及列。

```java
var footer = new TableColumnSummary<>(table);
footer.setValue(amountColumn, new SimpleStringProperty("合计 ¥127.00"));
```

## 关键 API

`TableColumnSummary`, `setValue`, `close`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

明确计算口径是筛选结果还是整表。摘要和普通表格核心能力不同；不承诺任意皮肤下水平滚动始终同步。

## 下一步

[TableDataPipeline 过滤、排序与汇总管线](table-data-pipeline.md) · [AtlantaTable 增强表格](atlanta-table.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

建议紧贴表格下方并使用约束列宽，页脚按可见叶列宽度对齐。汇总筛选结果时，使用 [TableDataPipeline](table-data-pipeline.md) 的 `summary` 绑定，不要把一个固定初始值冒充动态合计。横向独立滚动不是本助手的功能；离开页面关闭绑定。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### TableColumnSummary

```java
public TableColumnSummary(TableView<S>);
public void setValue(TableColumn<S, ?>, ObservableValue<String>);
public void close();
```
