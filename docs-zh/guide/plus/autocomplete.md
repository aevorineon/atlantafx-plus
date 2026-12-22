# Autocomplete：自动补全输入框

根据输入建议已有客户、城市或 SKU，既可用本地集合，也可异步请求。

## 组件实跑展示

![输入客户前缀「北」后，输入框下显示三条匹配的本地候选。](../assets/components/plus/autocomplete.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 传入本地字符串作为最小方案。
2. 通过 onSuggestionSelectedProperty 监听已确认建议。
3. 改接远程数据时用异步提供者，界面展示加载与失败。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var customer = new Autocomplete();
customer.setSuggestions(List.of("北海门店", "东港门店"));
customer.setSuggestOnEmpty(true);
customer.setOnSuggestionSelected(event -> {
    System.out.println(customer.getText());
});
```

## 关键 API

`setSuggestions`, `setSuggestOnEmpty`, `setOnSuggestionSelected`, `getEditor`, `selectedSuggestionProperty`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

不要在 FX 线程执行远程请求；业务持久化应在保存时验证候选和自由输入。切页前关闭不再需要的建议窗口。

## 下一步

[Mention 单行提及输入](mention.md) · [MentionArea 多行提及输入](mention-area.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

在联系人量少时优先使用本地 `setSuggestions`。远端查询改用 `setAsyncSuggestionProvider` 并用 `loadingProperty` 显示状态；候选返回前允许继续输入，不能用当前编辑器内容替代业务保存时的选择确认。清空或离开当前场景时可以显式关闭候选。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### Autocomplete

```java
public static final EventType<Autocomplete.SuggestionEvent> SUGGESTION_SELECTED;
public Autocomplete();
public final ObjectProperty<EventHandler<Autocomplete.SuggestionEvent>> onSuggestionSelectedProperty();
public final EventHandler<Autocomplete.SuggestionEvent> getOnSuggestionSelected();
public final void setOnSuggestionSelected(EventHandler<Autocomplete.SuggestionEvent>);
public final BooleanProperty suggestOnEmptyProperty();
public final boolean isSuggestOnEmpty();
public final void setSuggestOnEmpty(boolean);
public final int getMaxSuggestions();
public boolean isSuggestionsShowing();
public TextField getEditor();
public StringProperty textProperty();
public String getText();
public void setText(String);
public ReadOnlyStringProperty selectedSuggestionProperty();
public String getSelectedSuggestion();
public void setSuggestionNodeFactory(Function<String, Node>);
public void setPopupHeader(Node);
public void setPopupFooter(Node);
public void setSuggestionProvider(Function<String, List<String>>);
public void setAsyncSuggestionProvider(Function<String, ? extends CompletionStage<List<String>>>);
public Duration getDebounce();
public void setDebounce(Duration);
public boolean isLoading();
public ReadOnlyBooleanProperty loadingProperty();
public ReadOnlyObjectProperty<Throwable> suggestionErrorProperty();
public void closeSuggestions();
public void setMaxSuggestions(int);
public void setSuggestions(Collection<String>);
```

### Autocomplete.SuggestionEvent

```java
public String getSuggestion();
```
