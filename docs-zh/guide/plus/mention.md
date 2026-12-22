# Mention：单行提及输入

在同一个输入行中根据触发符建议联系人或标签。

## 组件实跑展示

![单行交接人输入框在「@北」处展示北仓人员候选。](../assets/components/plus/mention.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 创建单行 Mention。
2. 设置 @/# 触发符与候选。
3. 若需要整词删除，配置 whole 和校验函数。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var mention = new Mention();
mention.setTriggers('@', '#');
mention.setSuggestions(List.of("北仓", "盘点"));
mention.setWhole(true);
```

## 关键 API

`setTriggers`, `setSuggestions`, `setWhole`, `setWholeTokenValidator`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

已选提及仍是文字，不代表实际发送通知。保存时按业务系统验证收件人或 SKU。

## 下一步

[MentionArea 多行提及输入](mention-area.md) · [Autocomplete 自动补全输入框](autocomplete.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

适合短备注中的提及。可把 @ 和 # 配置为独立触发前缀；已有标记的整词删除由 `setWhole(true)` 和应用提供的标记校验共同决定。用户键入普通 @ 不代表已选择人员；候选可以关闭，最终仍以宿主的文本/选择回调为准。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### Mention

```java
public Mention();
public final ObjectProperty<Set<Character>> triggersProperty();
public final Set<Character> getTriggers();
public final void setTriggers(char...);
public final BooleanProperty wholeProperty();
public final boolean isWhole();
public final void setWhole(boolean);
public void setWholeTokenValidator(Predicate<String>);
```
