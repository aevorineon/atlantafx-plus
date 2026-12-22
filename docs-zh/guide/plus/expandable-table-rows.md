# ExpandableTableRows：可展开表格行

通过稳定键保持表格行详情展开状态，适合订单的多个明细预览。

## 组件实跑展示

![A-001 行下面展开真实库存说明，另外两行仍可操作。](../assets/components/plus/expandable-table-rows.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 提供不会随排序或分页改变的键函数。
2. 安装 rowFactory 和 expanderColumn。
3. 需要同时展开时启用 multiple。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var table = new AtlantaTable<String>();
var expanded = new ExpandableTableRows<String, String>(
    sku -> sku, sku -> new Label("明细：" + sku), 110);
table.setRowFactory(expanded.rowFactory());
table.getColumns().add(expanded.expanderColumn());
expanded.setMultiple(true);
```

## 关键 API

`rowFactory`, `expanderColumn`, `setMultiple`, `setExpandedKeys`, `setExpandable`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

不要按可视行号作为稳定键。与其他自定义行工厂并用时，必须自行组合行为，不能后设 rowFactory 覆盖展开功能。

## 下一步

[AtlantaTable 增强表格](atlanta-table.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

给键工厂传唯一且稳定的 SKU，并且把同一个 `ExpandableTableRows` 安装到 `rowFactory()` 和 `expanderColumn()`。刷新前不保存虚拟化的 `TableRow` 对象；只保留 `getExpandedKeys()`，需要时恢复。展开区与原行应选用不同语义，不要拿弹窗尺寸当作默认明细高度。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### ExpandableTableRows

```java
public ExpandableTableRows(Function<? super S, ? extends K>, Function<? super S, ? extends Node>, double);
public ObjectProperty<K> expandedKeyProperty();
public void setMultiple(boolean);
public boolean isMultiple();
public ReadOnlyObjectProperty<Set<K>> expandedKeysProperty();
public Set<K> getExpandedKeys();
public void setExpandedKeys(Collection<? extends K>);
public void setExpandable(Predicate<? super S>);
public Callback<TableView<S>, TableRow<S>> rowFactory();
public TableColumn<S, S> expanderColumn();
```
