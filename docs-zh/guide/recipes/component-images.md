# 组件图维护与复核

组件图是对真实控件当前渲染状态的记录，不替代可运行的 Java 例子。动画页面展示多个相位的静态图；窗口集成工具的页面需注明实际截图对象，不把应用内画面说成操作系统原生界面。

## 如何选一帧

1. 先明确该页要证明的行为。例如输入选择要看得到候选，Popover 要保留锚点；表格扩展要看得出过滤、分页、汇总或展开的结果。
2. 使用虚构数据。在已有 JavaFX 场景中先加载主题、布局控件并等待下一帧，然后实际操作一次，再截图。图中不展示真实订单、主目录、用户名或其他无关窗口。
3. 保留必要上下文。图注写清当前状态与限制，例如「Primer Light，三次错开启动的循环相位」。助读文字说明画面能看出什么，而不是只写“一张截图”。
4. 图片放入 `docs-zh/guide/assets/components/`，沿用小写英文文件名；在组件页以相对链接嵌入。重新生成离线站并检查：`python docs-zh/build.py`、`python docs-zh/build.py --check`。

## 重现 Spins 截图

截图器源码在 `docs-zh/capture/SpinPortraits.java`。使用 JDK 25、与仓库一致的 JavaFX 27、图形桌面，并先从根目录构建 Base 和 Spins（`mvn -pl spins -am compile`）。运行 Java 源文件时，在模块路径列出 JavaFX 的 Base、Graphics、Controls 模块以及刚构建的两个模块目录 `base/target/classes`、`spins/target/classes`。

```text
java --enable-native-access=javafx.graphics -Djavafx.enablePreview=true --module-path "<上述五个模块所在位置>" --add-modules atlantafx.spins docs-zh/capture/SpinPortraits.java docs-zh/guide/assets/components/spins
```

Windows 的模块路径用分号分隔，Linux/macOS 用冒号分隔。不要连同尖括号原样复制。JavaFX 依赖可从已解析的 Maven 缓存取对应本机平台的 JAR，不要混用 Windows 与 Linux 带本机代码的 JAR。

截图器在可见的 JavaFX Stage 中实际启动每个皮肤的三份控件，依次错开开始时间；它检查皮肤类型、预览是否出现有色动画像素、相位是否至少有两种以及图像是否相互重复，再输出 PNG。终端出现 `SPIN_PORTRAITS_PASS 30` 表示 30 个加载皮肤输出完成。同一设备不同采样时刻的 PNG 允许有像素差异；静态文档构建本身可复核，截图不是精确动画基准。

## 改动验收

- 修改 Java 或 CSS 后，先跑 Sampler 对应示例，再对照新旧截图；不要将截图中的尺寸当作所有平台和主题上的固定值。
- 检查文档里的构造器、参数与示例源代码，再按 [构建、自验与提交前检查](verify.md) 做实际窗口复验。
- 同时检查高对比和缩窄窗口后的文字可读性。若状态只能通过颜色分辨，示例中添加可见文字或等价无障碍标签。
