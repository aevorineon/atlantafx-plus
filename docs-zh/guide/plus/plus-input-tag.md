# PlusInputTag：标签输入

使用键入、按键与分隔符整理一组标签，支持限额、折叠和自动配色。

## 组件实跑展示

![多枚商品标签可分别移除，右侧保留键盘可进入的新增输入区。](../assets/components/plus/plus-input-tag.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 给标签设定数量约束。
2. 决定用于提交的按键与分隔符。
3. 读取 ObservableList 并在保存时归一化。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var tags = new PlusInputTag();
tags.setMaxTags(6);
tags.setAutomaticColors(true);
tags.getTags().addAll("补货", "常售");
```

## 关键 API

`getTags`, `setTrigger`, `setDelimiter`, `setMaxTags`, `setAutomaticColors`, `setTagPalette`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

颜色不是业务主键。标识重名、服务端禁用词、是否忽略大小写等策略由调用方决定。

## 下一步

[PlusTagPalette 标签配色模型](plus-tag-palette.md) · [PlusForm 验证表单](plus-form.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

限制标签数量并设置适合语言的分隔规则；确认输入可通过触发键或 `commit()` 完成。删除标签要更新可观察列表而不是只隐藏节点。由服务端来的标签仍需业务层校验，界面颜色与实际标签用途无关。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PlusInputTag

```java
public PlusInputTag();
public ObservableList<String> getTags();
public TextField getEditor();
public void setMaxTags(int);
public void setTrigger(KeyCode);
public void setDelimiter(Pattern);
public void setSaveOnBlur(boolean);
public void setVisibleTagLimit(int);
public void setTagPalette(Function<String, PlusTagPalette>);
public void setAutomaticColors(boolean);
public boolean isAutomaticColors();
public PlusTagPalette getPaletteForTag(String);
public void setCollapsedTooltip(boolean);
public void setTagFactory(Function<String, Node>);
public void setAffixes(Node, Node);
public void setClearGraphic(Node);
public void setSize(PlusInputTag.Size);
public void setClearable(boolean);
public void setReadOnly(boolean);
public void setDraggable(boolean);
public boolean addTag(String);
public boolean commit();
public boolean moveTag(int, int);
```

### PlusInputTag.Size

```java
public static final PlusInputTag.Size SMALL;
public static final PlusInputTag.Size REGULAR;
public static final PlusInputTag.Size LARGE;
public static PlusInputTag.Size[] values();
public static PlusInputTag.Size valueOf(String);
```
