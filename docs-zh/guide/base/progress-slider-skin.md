# ProgressSliderSkin 进度滑块皮肤

保留标准 Slider 的数据、键盘和事件 API，把滑块改为带已填进度的视觉样式。

## 实窗预览

![ProgressSliderSkin 进度滑块皮肤：进度滑块展示当前 40 和原生刻度。](../assets/components/base/progress-slider-skin.png)

进度滑块展示当前 40 和原生刻度。

截图为 Linux 上的 JavaFX 实际渲染，使用合成示例数据。

## 先学会用

在 JavaFX 应用线程（如 `Application.start`）执行下方片段。把得到的控件放入当前页面；片段中的导入声明应放在 Java 源文件开头。

```java
import atlantafx.base.controls.ProgressSliderSkin;
import javafx.scene.control.Slider;

var slider = new Slider(0, 100, 40);
slider.setSkin(new ProgressSliderSkin(slider));
slider.setShowTickLabels(true);
```

## 案例与预期

按方向键移动滑块，核对填充位置和值同步。只读任务进度用 ProgressBar 或环形进度。

## 操作与排查

1. **配置并显示**：为标准 JavaFX Slider 显式安装这个可选皮肤；原范围仍由 Slider 配置。
2. **验证**：按方向键调整数值，确认 skin 切换不篡改业务属性。

## API 与方法

| 方法或属性 | 用途 |
| --- | --- |
| `ProgressSliderSkin(Slider)` | 根据现有 Slider 创建皮肤。 |
| `Slider.setSkin(Skin<?>)` | 应用皮肤。 |
| `Slider.valueProperty() / Slider.setMin(double) / Slider.setMax(double)` | 使用 JavaFX 标准数据属性。 |

## 使用边界

它是显式可安装的皮肤，不是第二个 Slider 类型，也不是只读进度条。皮肤实例与指定控件绑定，不要复用。

可在 Sampler 的 **Inputs & Controls → Slider** 查看相关演示；本页以当前源码中的 `atlantafx.base.controls.ProgressSliderSkin` 为准。
