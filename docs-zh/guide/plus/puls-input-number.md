# PulsInputNumber：数字输入

BigDecimal 模型搭配本地化显示、范围、精度及步幅。

## 组件实跑展示

![左右两种控制按钮位置，数量显示两位小数，折扣带前后缀。](../assets/components/plus/puls-input-number.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 先设定业务单位和边界。
2. 使用字符串构造精准小数。
3. 在保存路径调用 commit 并检查 invalidProperty。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var quantity = new PulsInputNumber();
quantity.setBounds(BigDecimal.ZERO, new BigDecimal("99.99"));
quantity.setPrecision(2);
quantity.setStep(new BigDecimal("0.25"));
quantity.setValue(new BigDecimal("1.50"));
```

## 关键 API

`setBounds`, `setStep`, `setPrecision`, `setStepStrictly`, `setFormatter`, `commit`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

无需用浮点创建价格。组件校验仍不能代替库存规则；金融数值的舍入在业务层保持同一口径。

## 下一步

[PulsForm 验证表单](puls-form.md) · [表单与队列验证案例](forms-recipes.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

数量和金额传 `BigDecimal`，不先变成 double。有限范围、精度、步长是不同的约束；需要严格网格时再启用 `setStepStrictly`。保存前调用 `commit()` 检查编辑器中的草稿是否已能解析。清空后的 `setValueOnClear` 不应无条件改成 0（空值与真实零库存含义不同）。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PulsInputNumber

```java
public PulsInputNumber();
public void setControlsPosition(PulsInputNumber.ControlsPosition);
public PulsInputNumber.ControlsPosition getControlsPosition();
public void setReadOnly(boolean);
public void setSize(PulsInputNumber.Size);
public void setControlsGraphics(Node, Node);
public void setAffixes(Node, Node);
public void setFormatter(StringConverter<BigDecimal>);
public TextField getEditor();
public void setTextAlignment(HPos);
public void setPromptText(String);
public String getPromptText();
public boolean isReadOnly();
public BigDecimal getMinimum();
public BigDecimal getMaximum();
public BigDecimal getStep();
public int getPrecision();
public boolean isStepStrictly();
public void setValueOnClear(BigDecimal);
public BigDecimal getValueOnClear();
public void focus();
public void blur();
public BigDecimal getValue();
public ReadOnlyObjectProperty<BigDecimal> valueProperty();
public void setValue(BigDecimal);
public void setBounds(BigDecimal, BigDecimal);
public void setStep(BigDecimal);
public void setStepStrictly(boolean);
public void setPrecision(int);
public ReadOnlyBooleanProperty invalidProperty();
public boolean isInvalid();
public boolean commit();
public void increment();
public void decrement();
```

### PulsInputNumber.ControlsPosition

```java
public static final PulsInputNumber.ControlsPosition BOTH;
public static final PulsInputNumber.ControlsPosition RIGHT;
public static final PulsInputNumber.ControlsPosition HIDDEN;
public static PulsInputNumber.ControlsPosition[] values();
public static PulsInputNumber.ControlsPosition valueOf(String);
```

### PulsInputNumber.Size

```java
public static final PulsInputNumber.Size SMALL;
public static final PulsInputNumber.Size REGULAR;
public static final PulsInputNumber.Size LARGE;
public static PulsInputNumber.Size[] values();
public static PulsInputNumber.Size valueOf(String);
```
