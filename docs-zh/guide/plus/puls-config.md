# PulsConfig：可复用流式设置

用 Java setter、Consumer 组合一套预配置，不通过反射设置属性。

## 实窗预览

![两个徽标通过同一流式配置显示 9+](../assets/components/plus/puls-config.png)

Linux JavaFX 27 · Primer Light · 合成数据，不是夜间或 Windows 外观承诺。

## 接入与验收细节

同一配置可通过 create 生成新控件，或向现有控件 applyTo。配置应用阶段在 FX 线程执行；将数据绑定、资源释放和业务请求保持在宿主控制器。测试先核对应用次序，因为后加入的设置可覆盖之前的值。


## 学习步骤

1. 挑选暴露 setter 的类型。
2. 用 set 或 then 链接一组可验证的设置。
3. 创建或应用到同类型实例。

## Java 示例片段

将片段置于 JavaFX Application Thread（例如 `Application.start` 或控件回调）。

```java
var compactBadge = PulsConfig.of(Badge.class).set(Badge::setMaximum, 9);
var badge = compactBadge.create(Badge::new);
```

## 关键 API

`of`, `set`, `then`, `applyTo`, `create`。以下只列关键入口；组件继承的 JavaFX 方法按其标准类型使用。

## 实施边界

这不是全局服务容器。仅适合重复的配置步骤；实例生命周期仍由应用管理。

## 下一步

[PulsStyles PLUS 样式安装](puls-styles.md) · [PLUS 组件总览](index.md)

## 公开签名

以下为当前源码构建的本类型及公开嵌套类型 API。限定名简写以便阅读；未重复列出继承的 JavaFX 方法与编译器生成的记录类型通用方法。

### PulsConfig

```java
public static <T> PulsConfig<T> of(Class<T>);
public PulsConfig<T> then(Consumer<? super T>);
public <V> PulsConfig<T> set(BiConsumer<? super T, ? super V>, V);
public <S extends T> S applyTo(S);
public <S extends T> S create(Supplier<? extends S>);
```
