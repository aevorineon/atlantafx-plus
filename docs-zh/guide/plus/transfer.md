# Transfer：双列穿梭选择

将业务对象从候选集合移到已选集合，支持稳定键、过滤、禁用、排序和勾选。

## 组件实跑展示

![双栏分别显示待选和已选商品，左边 A-001 勾选，右边 B-002 已加入。](../assets/components/plus/transfer.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 给数据对象配置稳定标识。
2. 填入候选列表。
3. 设置已有选择并在确认时读取已选集合。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var skus = new Transfer<String>();
skus.getItems().setAll("A-001", "B-002", "C-003");
skus.setFilterable(true);
skus.setChosenItems(List.of("B-002"));
```

## 关键 API

`getItems`, `setChosenItems`, `setChosenKeys`, `getChosenItems`, `setFilterable`, `ItemMapping`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

候选和已选不是两个独立主数据源。大量数据可利用 ListView 的虚拟化；最终保存仍应核对库存等业务边界。

## 下一步

[Autocomplete 自动补全输入框](autocomplete.md) · [Cascader 级联选择](cascader.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

以 stable key 恢复已选、勾选和禁用条目，显示文本可随产品改名更新。筛选用于缩小当前视图，不等于移除已选择项；聚合业务表单时订阅移动或验证回调。双栏是可用项和目标项，不是表格行照搬。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### Transfer

```java
public Transfer();
public ObservableList<T> getItems();
public ObservableList<T> getChosenItems();
public ListView<T> getAvailableList();
public ListView<T> getChosenList();
public MultipleSelectionModel<T> getAvailableSelectionModel();
public MultipleSelectionModel<T> getChosenSelectionModel();
public BooleanProperty filterableProperty();
public boolean isFilterable();
public void setFilterable(boolean);
public void setTextFactory(Function<T, String>);
public void setFilter(BiPredicate<String, T>);
public void setRawFilter(BiPredicate<String, T>);
public TextField getAvailableFilter();
public TextField getChosenFilter();
public void setDisabledItems(Predicate<T>);
public void setTitles(String, String);
public void setEmptyTexts(String, String);
public void setKeyFactory(Function<T, ?>);
public <K> void setItemMapping(Transfer.ItemMapping<T, K>);
public void clearQuery(Transfer.Side);
public String getQuery(Transfer.Side);
public ReadOnlyObjectProperty<RuntimeException> filterErrorProperty(Transfer.Side);
public double getItemHeight();
public List<Object> getChosenKeys();
public void setChosenKeys(Collection<?>);
public void setChosenItems(Collection<T>);
public Transfer.TargetOrder getTargetOrder();
public void setTargetOrder(Transfer.TargetOrder);
public void setButtonTexts(String, String);
public void setFilterPrompts(String, String);
public void setRowFactory(Function<T, Node>);
public void setCheckedSummary(BiFunction<Integer, Integer, String>);
public void setLeftFooter(Node);
public void setRightFooter(Node);
public void setLeftEmpty(Node);
public void setRightEmpty(Node);
public void setItemHeight(double);
public void setOnMove(Consumer<Transfer.Movement<T>>);
public void setOnValidate(Consumer<List<T>>);
public BooleanProperty validateOnMoveProperty();
public boolean isValidateOnMove();
public void setValidateOnMove(boolean);
public void setOnAvailableCheckChange(Consumer<Transfer.CheckChange>);
public void setOnChosenCheckChange(Consumer<Transfer.CheckChange>);
public List<Object> getAvailableCheckedKeys();
public List<Object> getChosenCheckedKeys();
public void setAvailableCheckedKeys(Collection<?>);
public void setChosenCheckedKeys(Collection<?>);
public void moveToChosen(Collection<T>);
public void moveToAvailable(Collection<T>);
```

### Transfer.CheckChange

```java
public Transfer.CheckChange(List<Object>, List<Object>);
public List<Object> checkedKeys();
public List<Object> changedKeys();
```

### Transfer.Direction

```java
public static final Transfer.Direction TO_AVAILABLE;
public static final Transfer.Direction TO_CHOSEN;
public static Transfer.Direction[] values();
public static Transfer.Direction valueOf(String);
```

### Transfer.ItemMapping

```java
public Transfer.ItemMapping(Function<? super T, ? extends K>, Function<? super T, String>, Predicate<? super T>);
public Function<? super T, ? extends K> key();
public Function<? super T, String> label();
public Predicate<? super T> disabled();
```

### Transfer.Movement

```java
public Transfer.Movement(Transfer.Direction, List<T>, List<T>);
public Transfer.Direction direction();
public List<T> chosen();
public List<T> moved();
```

### Transfer.Side

```java
public static final Transfer.Side AVAILABLE;
public static final Transfer.Side CHOSEN;
public static Transfer.Side[] values();
public static Transfer.Side valueOf(String);
```

### Transfer.TargetOrder

```java
public static final Transfer.TargetOrder ORIGINAL;
public static final Transfer.TargetOrder PUSH;
public static final Transfer.TargetOrder UNSHIFT;
public static Transfer.TargetOrder[] values();
public static Transfer.TargetOrder valueOf(String);
```
