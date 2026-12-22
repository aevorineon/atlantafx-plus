# OverflowTableCell：截断文本与复制

给虚拟化表格中的长内容提示与复制完整值。

## 组件实跑展示

![较窄备注列截断长文本；右键展示「复制单元格」菜单。](../assets/components/plus/overflow-table-cell.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 使用格式化函数（或文本工厂）。
2. 把工厂设置到业务列。
3. 在列宽变化和行复用时验证显示结果。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var notes = new TableColumn<String, String>("备注");
notes.setCellFactory(OverflowTableCell.textFactory());
```

## 关键 API

`textFactory`, `factory`, `factoryWithTooltip`, `copyDisplayedText`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

复制使用真实系统剪贴板。敏感值不应因为视觉截断而默认对所有角色允许复制。

## 下一步

[AtlantaTable 增强表格](atlanta-table.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

此行为来自实际表格单元格，不要按字符数量猜测截断。需要格式化货币时提供展示函数；需要不同的详细提示则用 `factoryWithTooltip`。滚动和换行时单元格会被重用，不能缓存一行对应的 `TableCell`。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### OverflowTableCell

```java
public OverflowTableCell(Function<? super T, String>);
public OverflowTableCell(Function<? super T, String>, String);
public static <S, T> Callback<TableColumn<S, T>, TableCell<S, T>> factory(Function<? super T, String>);
public static <S, T> Callback<TableColumn<S, T>, TableCell<S, T>> factory(Function<? super T, String>, String);
public static <S, T> Callback<TableColumn<S, T>, TableCell<S, T>> factoryWithTooltip(Function<? super T, String>, Function<? super T, String>);
public static <S> Callback<TableColumn<S, String>, TableCell<S, String>> textFactory();
public boolean copyDisplayedText();
```
