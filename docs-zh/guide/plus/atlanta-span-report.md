# AtlantaSpanReport：跨格报表

用单元格的行列坐标和跨度排版只读聚合报表，适合分组抬头、汇总行与财务式二维摘要。

## 组件实跑展示

![华东仓报表的首行跨三列；下方对比两个仓库的可售和已预留数量。](../assets/components/plus/atlanta-span-report.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 先声明总行列数。
2. 用 Cell 填入抬头和数据。
3. 重建前校验坐标及禁止重叠。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var report = new AtlantaSpanReport(3, 2);
report.setCells(List.of(
    new AtlantaSpanReport.Cell(0, 0, 1, 2, "华东仓汇总", true),
    new AtlantaSpanReport.Cell(1, 0, 1, 1, "可售", false),
    new AtlantaSpanReport.Cell(1, 1, 1, 1, "42", false)
));
```

## 关键 API

`AtlantaSpanReport(int,int)`, `Cell`, `setCells`, `getCells`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

这是独立 GridPane 报表，不会让 AtlantaTable 的任意可编辑行/列合并。坐标按从零开始的格子定位。

## 下一步

[AtlantaTable 增强表格](atlanta-table.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

先用行数、列数确定表格边界，再以零基行列坐标定义合并区域。斜跨标题可由 `rowSpan`、`colSpan` 确定矩形，不能把重复区域叠在同一网格中。不需要虚拟化编辑、排序和选择时才选它；可编辑明细用 [AtlantaTable](atlanta-table.md)。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### AtlantaSpanReport

```java
public AtlantaSpanReport(int, int);
public List<AtlantaSpanReport.Cell> getCells();
public void setCells(Collection<AtlantaSpanReport.Cell>);
```

### AtlantaSpanReport.Cell

```java
public AtlantaSpanReport.Cell(int, int, int, int, String, boolean);
public int row();
public int column();
public int rowSpan();
public int columnSpan();
public String text();
public boolean heading();
```
