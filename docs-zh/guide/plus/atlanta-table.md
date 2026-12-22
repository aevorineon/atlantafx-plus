# AtlantaTable：增强表格

保留原生 TableView 的列、选择、排序和虚拟化，以可选的首尾固定列承载实际明细。

## 组件实跑展示

![库存表中 SKU 固定前缀列，金额固定后缀列，库存状态和名称处于中间。](../assets/components/plus/atlanta-table.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 创建 TableColumn 并设置工厂。
2. 将这份列对象放入 getColumns。
3. 把连续的最左和最右列交给 setPinnedColumns。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var table = new AtlantaTable<String>();
var sku = new TableColumn<String, String>("SKU");
sku.setCellValueFactory(row -> new ReadOnlyStringWrapper(row.getValue()));
table.getColumns().add(sku);
table.getItems().addAll("A-001", "B-002");
table.setPinnedColumns(List.of(sku), List.of());
```

## 关键 API

`setPinnedColumns`, `pinsActiveProperty`, `isPinsActive`, `getColumns`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

固定列依赖活动皮肤和兼容列布局。使用 pinsActiveProperty 确认生效；保留 TableView 原生排序与选择 API。

## 下一步

[TableDataPipeline 过滤、排序与汇总管线](table-data-pipeline.md) · [ExpandableTableRows 可展开表格行](expandable-table-rows.md) · [AtlantaSpanReport 跨格报表](atlanta-span-report.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

先建立模型列，再传实际叶列给 `setPinnedColumns()`；前端和后端应位于表头两端，不是任意悬浮列。表格行变化时检查对应选择是否仍存在；用 [KeyedTableSelection](keyed-table-selection.md) 按 SKU 恢复，不用视觉行号。固定列最适合在业务表滚动时保留识别字段和关键操作。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### AtlantaTable

```java
public AtlantaTable();
public <V> TableColumn<S, V> addColumn(String, Function<? super S, ? extends V>);
public <V> TableColumn<S, V> addObservableColumn(String, Function<? super S, ? extends ObservableValue<V>>);
public <V> TableColumn<S, V> addOverflowColumn(String, Function<? super S, ? extends V>, Function<? super V, String>);
public <V> TableColumn<S, V> addOverflowColumn(String, Function<? super S, ? extends V>, Function<? super V, String>, Function<? super V, String>);
public <K> TableDataPipeline<S, K> filteredData(ObservableList<S>, Function<? super S, ? extends K>);
public <K> TableChecks<S, K> addCheckboxColumn(Function<? super S, ? extends K>);
public <K> ExpandableTableRows<S, K> addDetails(Function<? super S, ? extends K>, Function<? super S, ? extends Node>, double);
public TableColumnSummary<S> summaryFooter();
public void setStriped(boolean);
public void setGridLines(boolean);
public void setRowTone(Function<? super S, AtlantaTable.RowTone>);
public TableColumn<S, S> addIndexColumn(String, IntFunction<String>);
public void setPinnedColumns(List<? extends TableColumn<S, ?>>, List<? extends TableColumn<S, ?>>);
public ReadOnlyBooleanProperty pinsActiveProperty();
public boolean isPinsActive();
```

### AtlantaTable.RowTone

```java
public static final AtlantaTable.RowTone NONE;
public static final AtlantaTable.RowTone SUCCESS;
public static final AtlantaTable.RowTone WARNING;
public static final AtlantaTable.RowTone DANGER;
public static AtlantaTable.RowTone[] values();
public static AtlantaTable.RowTone valueOf(String);
```
