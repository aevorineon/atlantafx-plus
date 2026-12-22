# Cascader：级联选择

从省市、部门或分类树中选一条路径，支持节点禁用和延迟加载。

## 组件实跑展示

![仓库选择器显示华东区的两个分仓和当前完整选择路径。](../assets/components/plus/cascader.png)

图中为 Linux / JavaFX 27 的运行截图；使用合成数据，主题为 Primer Light。

## 学习步骤

1. 给每级数据稳定 key。
2. 按父到子构造 Option 列表。
3. 读取 pathProperty 判断完整路径，不只比显示名称。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var picker = new Cascader<String>();
var leaf = new Cascader.Option<String>("A1", "一号仓", List.of(), false);
var branch = new Cascader.Option<String>("A", "华东区", List.of(leaf), false);
picker.setOptions(List.of(branch));
picker.selectValues(List.of("A", "A1"));
```

## 关键 API

`setOptions`, `selectValues`, `pathProperty`, `valueProperty`, `setBranchLoader`, `findPaths`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

加载失败时可显式重试。常驻面板、已确认路径集合与当前活动路径各自独立；不要假定 Vue 的 v-model 或父子三态。

## 下一步

[Autocomplete 自动补全输入框](autocomplete.md) · [Transfer 双列穿梭选择](transfer.md) · [PLUS 组件总览](index.md)

## 业务接入与排查

稳定业务键应来自实际区域和仓库编号，不要用显示名称充当键。加载延迟分支时区分没有子节点、仍在加载以及错误；由 `branchLoadErrorProperty()` 订阅错误，再用 `retryCurrentBranch()` 重试。固定布局用 `setPanelMode(true)`；误把普通输入框的值拼成树级别会导致找不到完整路径。

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### Cascader

```java
public Cascader();
public final ObjectProperty<List<Cascader.Option<T>>> optionsProperty();
public void setOptions(List<Cascader.Option<T>>);
public List<Cascader.Option<T>> getOptions();
public final BooleanProperty allowBranchSelectionProperty();
public final boolean isAllowBranchSelection();
public void setAllowBranchSelection(boolean);
public ReadOnlyObjectProperty<List<Cascader.Option<T>>> pathProperty();
public List<Cascader.Option<T>> getPath();
public ReadOnlyObjectProperty<T> valueProperty();
public T getValue();
public void clear();
public void setClearGraphic(Node);
public void setCheckOnClick(boolean);
public void setBranchLoader(Predicate<Cascader.Option<T>>, Function<Cascader.Option<T>, ? extends CompletionStage<List<Cascader.Option<T>>>>);
public boolean isLoadingBranch();
public ReadOnlyBooleanProperty loadingBranchProperty();
public ReadOnlyObjectProperty<Throwable> branchLoadErrorProperty();
public boolean retryCurrentBranch();
public boolean selectValues(List<T>);
public ObservableList<List<Cascader.Option<T>>> getAcceptedPaths();
public boolean acceptCurrentPath();
public boolean removeAcceptedPath(List<Cascader.Option<T>>);
public void clearAcceptedPaths();
public void setPanelMode(boolean);
public boolean isPanelMode();
public void setPanelMetrics(double, double);
public void setPanelChrome(Node, Node);
public List<Cascader.Option<T>> describePath(List<T>);
public List<List<Cascader.Option<T>>> displayAcceptedPaths(boolean);
public void setOptionNodeFactory(Function<Cascader.Option<T>, Node>);
public List<List<T>> findPaths(String, int);
```

### Cascader.Option

```java
public Cascader.Option(T, String, List<Cascader.Option<T>>, boolean);
public Cascader.Option(T, String, List<Cascader.Option<T>>);
public Cascader.Option(T, String);
public T value();
public String label();
public List<Cascader.Option<T>> children();
public boolean disabled();
```
