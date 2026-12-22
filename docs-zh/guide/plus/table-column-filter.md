# TableColumnFilter：表头筛选

向数据管线注入一组有标签的枚举或离散值选项。

## 组件实跑展示

![库存状态列的筛选菜单展开并选中「可售」，表中留下两个可售 SKU。](../assets/components/plus/table-column-filter.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 为该列建立独立选项和取值函数。
2. 把菜单加入表头或工具栏。
3. 通过绑定读取实际筛选选项。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var table = new TableView<String>();
var source = FXCollections.observableArrayList("AVAILABLE", "RESERVED");
var pipeline = new TableDataPipeline<String, String>(table, source, row -> row);
var filter = new TableColumnFilter<String, String>("库存", pipeline, row -> row,
    List.of(new TableColumnFilter.Option<>("有库存", "AVAILABLE")));
filter.setSelectedValues(Set.of("AVAILABLE"));
```

## 关键 API

`Option`, `TableColumnFilter`, `selectedValuesProperty`, `setSelectedValues`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

筛选条件用于显示，不应该修改原数据。多个列的条件需要通过同一数据管线分别维护。

## 下一步

[TableDataPipeline 过滤、排序与汇总管线](table-data-pipeline.md) · [TableColumnSummary 表格底部汇总](table-column-summary.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

把 `TableColumnFilter` 放入列头的 graphic，列内多选按 OR，多个列与全局筛选按 AND。只把选项允许的真实值传给 `setSelectedValues`。显示标签可本地化，但过滤应比较稳定的模型值。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### TableColumnFilter

```java
public TableColumnFilter(String, TableDataPipeline<S, ?>, Function<? super S, ? extends V>, List<TableColumnFilter.Option<V>>);
public ReadOnlyObjectProperty<Set<V>> selectedValuesProperty();
public void setSelectedValues(Collection<? extends V>);
```

### TableColumnFilter.Option

```java
public TableColumnFilter.Option(String, V);
public String label();
public V value();
```
