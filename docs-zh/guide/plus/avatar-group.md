# AvatarGroup：头像组

重叠布局一组头像；限制展示数量，超出部分由摘要提示。

## 实窗预览

![头像组显示三位首字头像并折叠其余成员](../assets/components/plus/avatar-group.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

用稳定的业务顺序填充 getAvatars()，再通过 setMax 限制显示数量。重叠能节省宽度，但不应掩盖人员总数；如果用户需要选择具体成员，在组旁补可搜索列表。不要把同一个 Avatar 节点放到另一个组。


## 学习步骤

1. 为每个人创建独立头像。
2. 把头像传入集合。
3. 设置最大可见数并和窄布局一起验证。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var group = new AvatarGroup();
group.getAvatars().addAll(new Avatar("甲"), new Avatar("乙"), new Avatar("丙"));
group.setMax(2);
group.setOverlap(10);
```

## 关键 API

`getAvatars`, `setMax`, `setOverlap`, `maxProperty`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

同一个 JavaFX Node 不能同时放在两个父节点。需要可点击人员选择时，在业务层拥有姓名、主键与可访问操作。

## 下一步

[Avatar 头像](avatar.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### AvatarGroup

```java
public AvatarGroup();
public ObservableList<Avatar> getAvatars();
public int getMax();
public void setMax(int);
public IntegerProperty maxProperty();
public double getOverlap();
public void setOverlap(double);
public DoubleProperty overlapProperty();
```
