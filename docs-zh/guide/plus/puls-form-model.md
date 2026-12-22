# PulsFormModel：嵌套表单模型

对嵌套 Map/List 提供路径读写、快照和可绑定的 JavaFX Property。

## 组件实跑展示

![两项配送信息通过嵌套路由绑定到模型，底部可核对当前保存前数据。](../assets/components/plus/puls-form-model.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 表单建立时传初始结构。
2. 使用显式路径取得类型化属性。
3. 提交或重置时操作快照，避免直接修改外部原始 Map。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var model = new PulsFormModel(Map.of("receiver", Map.of("name", "")));
var name = new TextField();
name.textProperty().bindBidirectional(model.property("receiver.name", String.class));
```

## 关键 API

`PulsFormModel`, `read`, `set`, `property`, `append`, `removeIndex`, `moveIndex`, `snapshot`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

路径需要匹配类型。动态索引移动应与业务项的稳定键同步；不要把属性引用误当作校验通过。

## 下一步

[PulsForm 验证表单](puls-form.md) · [表单与队列验证案例](forms-recipes.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

首次注册字段时选定数据路径和类型。重排嵌套路由里的条目后，要重新定位字段绑定与稳定业务键，不根据显示顺序拼 ID。`snapshot()` 适合提交前读取整份数据；双向绑定负责值同步，不能代替 [PulsForm](puls-form.md) 校验。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PulsFormModel

```java
public PulsFormModel(Map<String, ?>);
public Object read(String);
public Object read(PulsFormModel.Path);
public void set(String, Object);
public void set(PulsFormModel.Path, Object);
public <T> Property<T> property(PulsFormModel.Path, Class<T>);
public <T> Property<T> property(String, Class<T>);
public int append(PulsFormModel.Path, Object);
public Object removeIndex(PulsFormModel.Path, int);
public boolean moveIndex(PulsFormModel.Path, int, int);
public Map<String, Object> snapshot();
```

### PulsFormModel.Path

```java
public PulsFormModel.Path(List<String>);
public static PulsFormModel.Path of(String...);
public static PulsFormModel.Path parse(String);
public List<String> segments();
```
