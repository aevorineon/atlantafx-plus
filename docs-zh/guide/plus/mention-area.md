# MentionArea：多行提及输入

多行备注输入，在光标相关的词元位置提示联系人或 SKU。

## 组件实跑展示

![换到第二行输入 #SKU 时，候选面板相对当前光标显示。](../assets/components/plus/mention-area.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 选择触发符并设置候选。
2. 接异步时使用 Query 的前缀和范围。
3. 消费选中结果前验证它仍对应当前业务对象。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var mention = new MentionArea();
mention.setTriggers('@', '#');
mention.setSuggestions(List.of("SKU-42", "SKU-98"));
mention.getEditor().setPromptText("写备注，输入 # 查商品");
```

## 关键 API

`getEditor`, `setSuggestions`, `setAsyncSuggestionProvider`, `setTriggers`, `setDebounce`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

与单行 Mention 的公开 API 不同；编辑器已有换行、选择与撤销机制。不要把候选开闭状态当业务判定。

## 下一步

[Mention 单行提及输入](mention.md) · [Autocomplete 自动补全输入框](autocomplete.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

多行编辑器用 `getEditor()` 访问文本、选择范围和光标。推荐用 `Query.prefix()` 先区分 #商品与 @人员，再用 `Query.text()` 查询。宿主还应校验真正保存的数据对象，不把自由输入的文本本身当作已授权的业务对象。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### MentionArea

```java
public MentionArea();
public TextArea getEditor();
public void setSuggestions(Collection<String>);
public void setAsyncSuggestionProvider(Function<MentionArea.Query, ? extends CompletionStage<List<String>>>);
public Set<Character> getTriggers();
public void setTriggers(char...);
public Duration getDebounce();
public void setDebounce(Duration);
public boolean isLoading();
public ReadOnlyBooleanProperty loadingProperty();
public ReadOnlyObjectProperty<Throwable> suggestionErrorProperty();
public boolean isSuggestionsShowing();
public void closeSuggestions();
```

### MentionArea.Query

```java
public MentionArea.Query(char, String, int, int);
public char prefix();
public String text();
public int start();
public int end();
```
