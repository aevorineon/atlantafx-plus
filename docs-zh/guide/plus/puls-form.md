# PulsForm：验证表单

用业务字段 ID 绑定输入和规则，组织同步/异步校验、错误显示和重置。

## 组件实跑展示

![点击保存的校验状态，空 SKU 下出现行内错误；已有商品名称仍可见。](../assets/components/plus/puls-form.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 创建表单并给字段稳定 ID。
2. 使用 CHANGE、BLUR、SUBMIT 对应合适时机。
3. 校验成功后才调用业务写入。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var form = new PulsForm();
var sku = new TextField();
form.addField("sku", "SKU", sku,
    () -> sku.getText().isBlank() ? "请输入 SKU" : null);
```

## 关键 API

`addField`, `addRulesField`, `bindField`, `Appearance`, `ValidationResult`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

异步校验不代表服务端权限或并发写入成功。错误与取消都有单独路径；动态列表用稳定业务 ID，而非数组下标作为组件 ID。

## 下一步

[PulsFormModel 嵌套表单模型](puls-form-model.md) · [PulsInputNumber 数字输入](puls-input-number.md) · [表单与队列验证案例](forms-recipes.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

短而同步的本地规则适合 `addField`；需要等待远端任务的规则应使用 `validateAsync()`。`validate()` 不等待未完成的异步任务，无法用作网络校验结果。保存按钮根据 `validatingProperty()` 限制重复提交；只有最终有效才写入业务数据。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PulsForm

```java
public PulsForm();
public void addField(String, String, Node, Supplier<String>, Runnable);
public void addField(String, String, Node, Supplier<String>);
public <T> void addRulesField(String, String, Node, Property<T>, List<PulsForm.Rule<T>>);
public <T> PulsForm.Binding<T> bindField(String, String, Node, Property<T>, List<PulsForm.Rule<T>>);
public <T> PulsForm.Binding<T> bindModelField(PulsFormModel, PulsFormModel.Path, Class<T>, String, Node, Property<T>, List<PulsForm.Rule<T>>);
public <T> PulsForm.Binding<T> bindStableModelField(String, PulsFormModel, PulsFormModel.Path, Class<T>, String, Node, Property<T>, List<PulsForm.Rule<T>>);
public <T> PulsForm.Binding<T> bindModelField(PulsFormModel, String, Class<T>, String, Node, Property<T>, List<PulsForm.Rule<T>>);
public boolean removeField(String);
public boolean moveField(String, int);
public List<String> getFieldIds();
public List<PulsForm.FieldContext> getFieldContexts();
public PulsForm.FieldContext getFieldContext(String);
public void setFieldLabel(String, String);
public void setFieldLabelTarget(String, Node);
public void setFieldValidateEvent(String, boolean);
public void setSize(PulsForm.Size);
public PulsForm.Size getSize();
public void setFieldSize(String, PulsForm.Size);
public void setLabelSuffix(String);
public boolean isInline();
public void setInline(boolean);
public Node getField(String);
public void setLabelPosition(PulsForm.LabelPosition);
public void setLabelWidth(double);
public void setShowMessage(boolean);
public void setInlineMessage(boolean);
public void setStatusIcon(boolean);
public void setAsteriskPosition(PulsForm.AsteriskPosition);
public void setScrollToError(boolean);
public void setValidateOnRuleChange(boolean);
public void setFieldAppearance(String, PulsForm.Appearance);
public PulsForm.Status getFieldStatus(String);
public ReadOnlyObjectProperty<PulsForm.Status> fieldStatusProperty(String);
public Map<String, Object> getModelValues();
public void setOnValidate(Consumer<PulsForm.Validation>);
public void setFieldError(String, String);
public static Supplier<String> required(Supplier<String>, String);
public boolean validate();
public boolean validate(String);
public CompletionStage<Boolean> validateFieldAsync(String);
public CompletionStage<Boolean> validateAsync();
public CompletionStage<PulsForm.ValidationResult> validateFields(Collection<String>);
public boolean focusField(String);
public boolean scrollToField(String);
public Map<String, String> getErrors();
public void captureInitialValues(String...);
public void clearFieldValidation(String);
public void resetField(String);
public void clearValidation();
public void clearValidation(String...);
public void reset();
public void reset(String...);
public boolean isValid();
public ReadOnlyBooleanProperty validProperty();
public boolean isValidating();
public ReadOnlyBooleanProperty validatingProperty();
```

### PulsForm.Appearance

```java
public PulsForm.Appearance(PulsForm.LabelPosition, Double, boolean, Boolean, Boolean, Boolean);
public PulsForm.LabelPosition labelPosition();
public Double labelWidth();
public boolean required();
public Boolean showMessage();
public Boolean inlineMessage();
public Boolean statusIcon();
```

### PulsForm.AsteriskPosition

```java
public static final PulsForm.AsteriskPosition LEFT;
public static final PulsForm.AsteriskPosition RIGHT;
public static final PulsForm.AsteriskPosition HIDDEN;
public static PulsForm.AsteriskPosition[] values();
public static PulsForm.AsteriskPosition valueOf(String);
```

### PulsForm.Binding

```java
public T getInitialValue();
public void setInitialValue(T);
public List<PulsForm.Rule<T>> getRules();
public void setRules(List<PulsForm.Rule<T>>);
```

### PulsForm.FieldContext

```java
public PulsForm.FieldContext(String, Node, Label, ReadOnlyStringProperty, ReadOnlyObjectProperty<PulsForm.Status>);
public String id();
public Node input();
public Label label();
public ReadOnlyStringProperty error();
public ReadOnlyObjectProperty<PulsForm.Status> status();
```

### PulsForm.LabelPosition

```java
public static final PulsForm.LabelPosition LEFT;
public static final PulsForm.LabelPosition RIGHT;
public static final PulsForm.LabelPosition TOP;
public static PulsForm.LabelPosition[] values();
public static PulsForm.LabelPosition valueOf(String);
```

### PulsForm.Rule

```java
public PulsForm.Rule(Set<PulsForm.Trigger>, PulsForm.Validator<T>);
public static <T> PulsForm.Rule<T> sync(Function<? super T, String>, PulsForm.Trigger...);
public static <T> PulsForm.Rule<T> async(PulsForm.Validator<T>, PulsForm.Trigger...);
public Set<PulsForm.Trigger> triggers();
public PulsForm.Validator<T> validator();
```

### PulsForm.Size

```java
public static final PulsForm.Size SMALL;
public static final PulsForm.Size DEFAULT;
public static final PulsForm.Size LARGE;
public static PulsForm.Size[] values();
public static PulsForm.Size valueOf(String);
```

### PulsForm.Status

```java
public static final PulsForm.Status UNCHECKED;
public static final PulsForm.Status VALIDATING;
public static final PulsForm.Status SUCCESS;
public static final PulsForm.Status ERROR;
public static PulsForm.Status[] values();
public static PulsForm.Status valueOf(String);
```

### PulsForm.Trigger

```java
public static final PulsForm.Trigger CHANGE;
public static final PulsForm.Trigger BLUR;
public static final PulsForm.Trigger SUBMIT;
public static PulsForm.Trigger[] values();
public static PulsForm.Trigger valueOf(String);
```

### PulsForm.Validation

```java
public PulsForm.Validation(String, boolean, String);
public String field();
public boolean valid();
public String message();
```

### PulsForm.ValidationResult

```java
public PulsForm.ValidationResult(boolean, boolean, Map<String, String>);
public boolean valid();
public boolean superseded();
public Map<String, String> errors();
```

### PulsForm.Validator

```java
public abstract CompletionStage<String> validate(T);
```
