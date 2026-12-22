# TableChecks：表格批量勾选

使用稳定键跟踪批选，并将 checkbox 列附加到 TableView。

## 组件实跑展示

![勾选列选中可售 A-001；已预留 B-002 的勾选项禁用。](../assets/components/plus/table-checks.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 创建 table 和唯一主键。
2. 安装 column。
3. 过滤或换页需要保留时启用 reserve，并监听 checkedKeysProperty。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var table = new TableView<String>();
var checks = new TableChecks<String, String>(table, sku -> sku);
checks.setReserveSelection(true);
table.getColumns().add(checks.column());
```

## 关键 API

`column`, `setSelectable`, `setReserveSelection`, `checkedKeysProperty`, `setChecked`, `close`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

批选状态不等于原生 selection model。执行提交前还要确认项目仍存在、可操作并通过权限验证。

## 下一步

[KeyedTableSelection 表格选择快照](keyed-table-selection.md) · [AtlantaTable 增强表格](atlanta-table.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

勾选列和 TableView 内置行选择是两套状态。清单过滤后是否保留业务键，由 `setReserveSelection` 决定；独立的 `setSelectable` 规则约束可操作条目。销毁页面时调用 `close()` 拆除辅助监听；批处理前仍按业务键重新验证。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### TableChecks

```java
public TableChecks(TableView<S>, Function<? super S, ? extends K>);
public TableColumn<S, S> column();
public ReadOnlyObjectProperty<Set<K>> checkedKeysProperty();
public Set<K> getCheckedKeys();
public boolean isReserveSelection();
public void setReserveSelection(boolean);
public void setSelectable(Predicate<? super S>);
public void refresh();
public boolean setChecked(K, boolean);
public void toggleVisible();
public void clear();
public void close();
```
