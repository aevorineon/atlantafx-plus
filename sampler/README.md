# Sampler：组件与主题示例

Sampler 是 AtlantaFX PLUS 的交互式示例。它既展示 AtlantaFX 原版控件，也展示 PLUS 的表单、表格、通知、媒体、图表、统计和滚动条。

## 启动

在仓库根目录使用 JDK 25 和 Maven 3.9+：

```powershell
mvn javafx:run
```

第一次启动可能下载 Maven 依赖。不需要先安装同一仓库的模块，也不需要编译 Sass。请勿把该命令拆成不带依赖模块的 `mvn -pl sampler javafx:run`。

## 浏览示例

1. 用左侧搜索框按控件名称查找示例，或展开分组。
2. 打开示例的预览和 Java 源码；有章节目录时，可用右栏跳转。
3. 通过主题选择器预览亮色与暗色外观。不同主题会改变主题色与部分控件规格。
4. 在 **Plus → Charts & Statistics** 查看分组展开的图表与统计。滚动到示例即显示对应图表，不需要用下拉框切换。

示例用模拟数据，不会把订单工作台的台账填入 Sampler。系统负责绘制的窗口装饰及原生托盘表现因平台而异。

更多信息：[中文文档首页](../docs-zh/site/index.html) · [文档源码](../docs-zh/guide/index.md) · [订单工作台](../order-management/README.md)。
