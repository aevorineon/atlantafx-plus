# 当前版本说明

这一版保留组件浏览器和商品订单工作台两个入口，公开文档按环境配置、组件用法、主题与业务实战组织。若从此前版本升级，建议先查看[台账与版本兼容](order-data.md)，不要用演示数据覆盖自己的文件。

## 3.0.1 命名迁移

- Maven 坐标现为 `io.github.aevorineon.atlantafxplus:atlantafx-plus-controls:3.0.1`；基础模块沿用各自的 artifactId，统一使用新 groupId 和版本。请勿混用新版与旧版依赖。
- Java 包与 JPMS 模块统一为 `io.github.aevorineon.atlantafxplus.controls`，扩展类请按文档更新为 `Plus*`（例如 `PlusChart`、`PlusForm`）。自定义扩展 CSS 使用 `plus-` 前缀。
- 新工作区默认目录是 `~/.atlantafx-plus/orders/`。未指定路径且新目录无台账时，工作台继续读取旧默认台账，不搬移也不覆盖文件。使用 `PLUS_ORDERS_FILE` 可明确指定要打开的台账。
- 从源码升级时，使用新目录解压或干净检出。不要把新版覆盖到旧目录上，否则旧模块和 Java 源文件可能残留。

## 保留的脚手架功能

- 可配置窗口壳、路由与页签生命周期，已有页面继续使用原业务。
- 本地演示身份、查询/修改权限分开，以及 PLUS 静态 UI 辅助调用。
- 供应商样板使用独立数据文件，保留订单历史与台账兼容规则。
- 源码附带 Windows 和 Unix 启动脚本；这不是独立 Windows 可执行文件发布。

## 保留的体验

- 13 套主题和 Sampler 原生组件示例，包括分组展开的图表、十字线、贡献日历与统计卡。
- 商品库存、订单、履约、报表及个人设置的独立演示，支持读取本地实验台账。订单分析可按时间范围浏览数据。
- 标准构建使用已生成的 CSS，不执行 Sass。修改 SCSS 的维护者可以显式启用生成配置。

## 阅读与兼容性

解压后打开 `docs-zh/site/index.html`。源码安装及运行步骤请参阅 [安装](../start/install.md)；工作台文件规则请参阅[台账与版本兼容](order-data.md)。应用以源码形式提供。

此前上游变化可查阅 [AtlantaFX 3.0.0 基线变更记录](https://github.com/mkpaz/atlantafx/blob/61a48371c2873613a6a654e625fda156e3cbdf3f/CHANGELOG.md)。
