# AtlantaDescriptions：描述列表

像订单详情、入库条目一样按标签显示一组只读字段，字段值可以是任意 JavaFX Node。

## 组件实跑展示

![订单字段按两列呈现，拣货备注跨两列占用整行。](../assets/components/plus/atlanta-descriptions.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 先确定期望列数和最小列宽。
2. 填充 Item 时按业务顺序组织字段，把长备注独占一行。
3. 窄窗检查实际列数变更。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var details = new AtlantaDescriptions();
details.setMinimumColumnWidth(180);
details.setItems(List.of(
    new AtlantaDescriptions.Item("单号", "A-001"),
    new AtlantaDescriptions.Item("状态", "待拣货")
));
```

## 关键 API

`getItems`, `setMinimumColumnWidth`, `effectiveColumnsProperty`, `setDirection`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

使用可访问的可见标签，别只靠列位置传递含义。它不是输入表单，超长备注适合用换行 Label。

## 下一步

[PulsForm 验证表单](puls-form.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

把短值留给并排字段；长备注用 Node 构造器并设置 `span=2`。父容器变窄时，最小列宽驱动实际列数重排，用 `effectiveColumnsProperty()` 检查当前布局，不要假定一直是两列。若备注来自业务实体，给 `Label` 开启换行，不把输入控件放进只读详情。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### AtlantaDescriptions

```java
public AtlantaDescriptions();
public List<AtlantaDescriptions.Item> getItems();
public int getColumns();
public int getEffectiveColumns();
public ReadOnlyIntegerProperty effectiveColumnsProperty();
public double getMinimumColumnWidth();
public void setMinimumColumnWidth(double);
public boolean isBordered();
public AtlantaDescriptions.Direction getDirection();
public AtlantaDescriptions.Size getSize();
public double getLabelWidth();
public Node getTitleNode();
public Node getExtraNode();
public void setItems(Collection<? extends AtlantaDescriptions.Item>);
public void setHeader(Node, Node);
public void setColumns(int);
public void setLabelWidth(double);
public void setBordered(boolean);
public void setDirection(AtlantaDescriptions.Direction);
public void setSize(AtlantaDescriptions.Size);
```

### AtlantaDescriptions.Direction

```java
public static final AtlantaDescriptions.Direction HORIZONTAL;
public static final AtlantaDescriptions.Direction VERTICAL;
public static AtlantaDescriptions.Direction[] values();
public static AtlantaDescriptions.Direction valueOf(String);
```

### AtlantaDescriptions.Item

```java
public AtlantaDescriptions.Item(String, Node, int, int, double, Pos, Pos, String, String);
public AtlantaDescriptions.Item(String, Node, int, int);
public AtlantaDescriptions.Item(String, Node, int);
public AtlantaDescriptions.Item(String, String);
public String label();
public Node value();
public int span();
public int rowSpan();
public double labelWidth();
public Pos labelAlign();
public Pos valueAlign();
public String labelStyle();
public String valueStyle();
```

### AtlantaDescriptions.Size

```java
public static final AtlantaDescriptions.Size SMALL;
public static final AtlantaDescriptions.Size DEFAULT;
public static final AtlantaDescriptions.Size LARGE;
public static AtlantaDescriptions.Size[] values();
public static AtlantaDescriptions.Size valueOf(String);
```
