# KeyedTableSelection：表格选择快照

记录表格在重建、过滤或重排前的选中键、主选中键和焦点键。

## 组件实跑展示

![将三行顺序反转后仍保留 A-001 的选中状态，并在表下显示当前键。](../assets/components/plus/keyed-table-selection.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 选用唯一的业务键。
2. 更换数据前 snapshot。
3. 刷新完成后 restore 或使用 replaceItems。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var table = new TableView<String>();
var snapshot = KeyedTableSelection.snapshot(table, (String sku) -> sku);
KeyedTableSelection.restore(table, snapshot, (String sku) -> sku);
```

## 关键 API

`snapshot`, `restore`, `replaceItems`, `Snapshot`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

快照不是持久化存储，不能替代长期批量勾选。不存在于当前结果的键不强行选中。

## 下一步

[TableChecks 表格批量勾选](table-checks.md) · [TableDataPipeline 过滤、排序与汇总管线](table-data-pipeline.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

先抓取快照，更新数据，再恢复选择；整个过程在 JavaFX 应用线程执行。可见位置、焦点与当前排序不是同一个概念，不要用 `select(index)` 假装行身份不变。筛选后确实不可见的行不会被强行插回结果；要跨筛选保留批量勾选用 [TableChecks](table-checks.md)。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### KeyedTableSelection

```java
public static <S, K> KeyedTableSelection.Snapshot<K> snapshot(TableView<S>, Function<? super S, ? extends K>);
public static <S, K> void restore(TableView<S>, KeyedTableSelection.Snapshot<K>, Function<? super S, ? extends K>);
public static <S, K> void replaceItems(TableView<S>, Collection<? extends S>, Function<? super S, ? extends K>);
```

### KeyedTableSelection.Snapshot

```java
public KeyedTableSelection.Snapshot(List<K>, K, K);
public List<K> selected();
public K lead();
public K focused();
```
