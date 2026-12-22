# AtlantaFX PLUS

**面向 JavaFX 桌面应用的主题、原生控件和开发脚手架。**

AtlantaFX PLUS 是基于 [AtlantaFX 3.0.0](https://github.com/mkpaz/atlantafx/tree/v3.0.0) 的独立派生项目。这里的 **PLUS** 指 AtlantaFX 原版与 PLUS 扩展的组合：保留原版主题和控件，补充桌面应用常用的交互、图表和业务示例。PLUS 控件使用 JavaFX 原生渲染，不依赖 WebView。

[在线中文文档](https://aevorineon.github.io/atlantafx-plus/) · [仓库内文档](docs-zh/guide/index.md) · [源码启动](docs-zh/guide/start/install.md) · [Maven 接入](docs-zh/guide/start/dependencies.md) · [快速开发脚手架](docs-zh/guide/scaffold/index.md)

| Sampler 组件浏览器 | 商品订单工作台 |
| --- | --- |
| ![Sampler 的 Primer Lighnt 主题界面](.screenshots/primer-light.png) | ![商品订单工作台的浅色概览页](order-management/screenshots/scaffold-polish/overview-light-820.png) |
| ![Sampler 的 雾蓝晨光 主题界面](.screenshots/demo.png) | ![Sampler 的 琥珀复核 主题界面](.screenshots/demo1.png) |

## 项目亮点

- **13 套主题**：七套 AtlantaFX 原版主题，加上清透日常、专注绿洲、琥珀复核、深海夜航、石墨夜幕和雾蓝晨光。为现有 JavaFX 项目换肤，不必重写页面。[查看主题](docs-zh/guide/start/themes.md)
- **PLUS 扩展控件**：表单、表格增强、上传、媒体预览、反馈、滚动条策略，以及 27 种原生图表和统计组件。[组件与 API](docs-zh/guide/plus/index.md) · [图表教程](docs-zh/guide/recipes/charts.md)
- **两个可运行示例**：在 Sampler 中切换主题、操作控件并查看示例源码；以商品订单工作台为起点，了解 MVVM、导航、权限和可复用的表单、表格与反馈工具。

## 快速开始

需要 **JDK 25**、Maven 3.9.x 或 3.10.x，以及可用的图形桌面。用 `mvn -version` 确认 Maven 使用的是 JDK 25。项目使用 JavaFX 27，Maven 自动解析所需依赖；不必另外安装 JavaFX SDK，也不需要运行 Sass。

```shell
git clone https://github.com/aevorineon/atlantafx-plus.git
cd atlantafx-plus
```

如果使用源码压缩包，解压后直接进入包含 `pom.xml` 的项目根目录，不必克隆。

| 想运行什么 | 根目录命令 | 下一步 |
| --- | --- | --- |
| Sampler 组件浏览器 | `mvn javafx:run` | [切换主题、查找控件示例](sampler/README.md) |
| 商品订单工作台 | `mvn -Porders javafx:run` | [试用业务流程、改成自己的应用](order-management/README.md) |

两条命令都不需要先执行 `mvn install`。没装全局 Maven 时，把 `mvn` 换成 Windows PowerShell 的 `.\mvnw.cmd` 或 macOS/Linux 的 `./mvnw`。工作台也提供 [Windows 启动脚本](run-scaffold.cmd)和 [macOS/Linux 启动脚本](run-scaffold.sh)。

工作台使用演示数据和本地台账，未接入生产鉴权、支付、物流或多人协作。请勿填入真实客户资料；需要隔离现有台账时，参见[数据存放与备份](docs-zh/guide/recipes/orders-storage.md)。

## 在自己的 Maven 项目中使用

从源码接入时，先在本仓库根目录把需要的模块安装到本机 Maven 仓库：

```shell
mvn -pl "base,puls-controls" -am install
```

然后在应用项目的 `pom.xml` 中加入以下依赖。示例使用当前源码的版本；接入其他版本时，请以对应源码中的 `pom.xml` 为准。

```xml
<dependencies>
    <dependency>
        <groupId>io.github.aevorineon.atlantafxpuls</groupId>
        <artifactId>atlantafx-base</artifactId>
        <version>3.0.0</version>
    </dependency>
    <dependency>
        <groupId>io.github.aevorineon.atlantafxpuls</groupId>
        <artifactId>atlantafx-puls-controls</artifactId>
        <version>3.0.0</version>
    </dependency>
</dependencies>
```

GitHub 仓库名是 `atlantafx-plus`，**Maven groupId 仍为** `io.github.aevorineon.atlantafxpuls`。同一应用不要同时引入本项目和上游发行版的 `atlantafx-base`，两者有相同的 JPMS 模块名。JavaFX 依赖、模块声明、主题安装和完整源码见 [Maven 接入](docs-zh/guide/start/dependencies.md)与[第一个窗口](docs-zh/guide/start/first-app.md)。

## 文档与仓库结构

| 目录 | 内容 |
| --- | --- |
| `base`、`styles` | AtlantaFX 控件、主题 API、Sass 源码与预编译主题 CSS |
| `decorations`、`spins`、`validation` | 窗口装饰、加载指示器和输入校验 |
| `puls-controls` | PLUS 扩展控件及样式 |
| `sampler`、`order-management` | 组件浏览器、商品订单开发脚手架 |
| `scene-builder` | 可选 Scene Builder 插件 |
| `docs-zh`、`qa` | 中文指南、离线文档和回归检查 |

GitHub Pages 上线后，可直接打开[在线中文文档](https://aevorineon.github.io/atlantafx-plus/)。如果站点还未上线，也可直接阅读仓库内的 [Markdown 文档索引](docs-zh/guide/index.md)。解压后可用浏览器打开 `docs-zh/site/index.html`，离线浏览组件截图、代码和 API。修改文档后，用 Python 3.10+ 执行 `python docs-zh/build.py` 并运行 `python docs-zh/build.py --check`。

## 贡献与许可证

欢迎通过 [GitHub Issues](https://github.com/aevorineon/atlantafx-plus/issues) 报告问题。请附 JDK、Maven、操作系统和最小复现步骤；涉及窗口、托盘或缩放时请注明平台。也可先查看[验证说明](docs-zh/guide/recipes/verify.md)与[版本说明](docs-zh/guide/reference/release-notes.md)。

感谢 mkpaz 和 AtlantaFX 上游贡献者。本项目保留原版 [MIT 许可证](LICENSE)和[来源声明](NOTICE)。
