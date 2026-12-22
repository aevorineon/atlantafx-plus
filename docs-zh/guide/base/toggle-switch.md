# ToggleSwitch 开关

呈现开/关型布尔状态，适合通知偏好或显示密度等独立设置。

## 实窗预览

![ToggleSwitch 开关：真实滑动开关显示本机通知已开启。](../assets/components/base/toggle-switch.png)

真实滑动开关显示本机通知已开启。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.ToggleSwitch;
var toggle = new ToggleSwitch("桌面通知");
toggle.setSelected(false);
toggle.selectedProperty().addListener((observable, before, enabled) ->
    System.out.println("桌面通知：" + enabled));
```

## 案例与预期

打开开关时预期监听器收到 true，重启后是否保留由应用偏好存储实现。

## 操作与排查

1. **配置并显示**：绑定 selectedProperty 到设置模型；是否持久化由业务单独处理。
2. **验证**：点击和键盘切换后核对恢复行为；不要把初始视觉状态当成已保存。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `ToggleSwitch() / ToggleSwitch(String)` | 构造无文字或带标签开关。 |
| `selectedProperty() / setSelected(boolean)` | 保存或绑定状态。 |
| `setToggleGroup(ToggleGroup)` | 需要成组时接入 JavaFX ToggleGroup。 |
| `setLabelPosition(HorizontalDirection) / fire()` | 调整文字相对位置、触发开关。 |

## 使用边界

应用是否能发系统通知取决于平台。开关只是偏好，应验证权限与功能可用性，不报告虚假成功。

可在 Sampler 的 **Inputs & Controls → ToggleSwitch** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.ToggleSwitch` 为准。
