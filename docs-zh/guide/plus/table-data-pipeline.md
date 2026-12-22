# TableDataPipeline：过滤、排序与汇总管线

用同一数据源维护匹配集合、多个筛选与汇总；结合稳定键正确恢复选择。

## 组件实跑展示

![输入 SKU 前缀 A- 后展示 A-001 和 A-003；B-002 未从源集合删除。](../assets/components/plus/table-data-pipeline.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 保留原始 ObservableList。
2. 绑定表格和唯一业务键。
3. 设置筛选，最后读取 matchingItems 或 summary。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var table = new TableView<String>();
var source = FXCollections.observableArrayList("A-001", "B-002");
var pipeline = new TableDataPipeline<String, String>(table, source, sku -> sku);
pipeline.setFilter(sku -> sku.startsWith("A-"));
```

## 关键 API

`setFilter`, `setColumnFilter`, `replaceRows`, `summary`, `matchingItems`, `close`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

不要把匹配集合当写入目标。远程分页时，本地筛选和汇总只覆盖已装载的数据；需要全局口径时交给服务端。

## 下一步

[AtlantaTable 增强表格](atlanta-table.md) · [TableColumnFilter 表头筛选](table-column-filter.md) · [KeyedTableSelection 表格选择快照](keyed-table-selection.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

明确区分源集合、匹配集合和表格排序。更新条件时更改 `setFilter`，替换记录用 `replaceRows`，不为筛选而删原始业务数据。全表汇总与当前可见行汇总用途不同；用测试固定数据范围、排序和空结果。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### TableDataPipeline

```java
public TableDataPipeline(TableView<S>, ObservableList<S>, Function<? super S, ? extends K>);
public ObservableList<S> matchingItems();
public void setFilter(Predicate<? super S>);
public void setColumnFilter(Object, Predicate<? super S>);
public void replaceRows(Collection<? extends S>);
public <A> ObjectBinding<A> summary(Function<? super List<S>, ? extends A>);
public void close();
```
