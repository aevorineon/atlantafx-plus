# Animations 动效工厂

向标准 JavaFX Node 施加短过渡与状态反馈，返回 Timeline 供宿主管理生命周期。

## 实窗预览

![Animations 动效工厂：在已挂载的标签上播放 180 毫秒淡入；截图记录结束帧。](../assets/components/base/animations.png)

在已挂载的标签上播放 180 毫秒淡入；截图记录结束帧。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.util.Animations;
import javafx.scene.control.Label;
import javafx.util.Duration;

var status = new Label("库存已更新");
var transition = Animations.fadeIn(status, Duration.millis(180));
transition.play();
```

## 案例与预期

将动画放在真实保存成功后的状态标签上；失败仍需要清楚的错误说明。

## 操作与排查

1. **配置并显示**：刷新动作到来时复用控件；动画还在运行时先停止或从新状态开始。
2. **验证**：结束时核对控件未被隐藏；静止截图不能验证过渡速度。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `fadeIn(Node, Duration) / fadeOut(Node, Duration)` | 控制可见性透明度过渡。 |
| `pulse(Node) / shakeX(Node) / wobble(Node)` | 一次状态反馈动效。 |
| `slideInLeft(Node, Duration) / zoomOut(Node, Duration)` | 常用位移与缩放。 |
| `reset(Node)` | 将辅助动画管理的属性还原。 |

## 使用边界

别用动画当唯一的成功或失败提示；给减少动效偏好的用户提供跳过动画的途径。节点离开页面前停止无用动画。

可在 Sampler 的 **General → Animations** 查看相关演示；本页以当前源码中的 `atlantafx.base.util.Animations` 为准。
