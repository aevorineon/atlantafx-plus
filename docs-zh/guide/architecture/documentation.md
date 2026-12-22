# 维护中文文档

文档是独立的静态项目。它不参与 Maven 反应堆，不改变控件的 JavaFX 构建或示例启动。

## 阅读或预览

在解压后的项目中双击 `docs-zh/site/index.html`，可直接在浏览器阅读。搜索数据也在本地，无需运行服务器、Node.js 或安装第三方包。浏览器若限制本地文件脚本，可预览同一份文件：

```shell
python -m http.server 8000 --bind 127.0.0.1 --directory docs-zh/site
```

访问 [本地预览](http://127.0.0.1:8000/)，完成后在终端按 Ctrl+C。预览只绑定本机，不部署到网络。

## 修改、构建与验证

1. 使用 Python 3.10 或以上。在 Windows 上，如果 `python` 不存在但安装了 Python Launcher，可将命令中的 `python` 换成 `py -3`。
2. 在 `docs-zh/guide/` 下修改对应 Markdown；每个页面以一个一级标题开头。左侧章节由子目录决定，右侧目录来自页面标题。
3. 页面之间使用相对 Markdown 链接；图片放在 `guide/` 下并使用相对链接。引用项目源码时写清仓库相对路径，或使用经过确认的公开 URL。构建器不把仓库其他文件复制到网站。
4. 构建并检查：

```shell
python docs-zh/build.py
python docs-zh/build.py --check
python docs-zh/check-illustrations.py
```

`build.py` 只使用 Python 标准库。它验证 Markdown 链接、生成后的 HTML 链接和标题锚点，并生成源文件与输出文件清单。只检查不写入的 `--check` 能识别漏提交的生成文件或输出被手动改动。发布时同时保留 Markdown 与已生成 HTML；不要直接修改 `site/` 下的页面。

### 校验脚手架 Java 示例

在 JDK 25 下编译对应模块后，运行 `python docs-zh/check-scaffold-examples.py <javac> <classpath>`。类路径包含编译好的 `order-management`、`base`、`spins`、`puls-controls`，以及匹配 JavaFX 版本的平台 JAR（Base、Graphics、Controls）。分隔符在 Windows 为分号，在 Linux/macOS 为冒号。检查脚本同时编译完整启动入口和章节中的关键片段；跑通实际窗口和数据流程仍按[自验指南](../recipes/verify.md)进行。

## 文档约定

- 组件页注明原版或 PLUS、所属模块、最小示例、常用构造与 API、与其他实现的差异。
- 新组件或参数变更后，更新有关组件页和应用示例；预览深色、窄窗及键盘操作。
- 构建器支持标题、链接、代码围栏、简明列表、表格与提示引文。原始 HTML 会按文字显示；站点不加载远程脚本。

## 绘制或更新组件图

1. 在 JavaFX 桌面环境用仓库的控件实现和当前主题运行示例。用有意义的模拟状态，比如已展开的级联菜单、含失败说明的表单、可交互的通知或中间进度，而不是空内容。
2. 把主图放进 `guide/assets/components/` 的相应分组。以 `![能辨识内容的文字](../assets/components/分组/页面.png)` 单独成行插在学习步骤之前。生成站点为图片预留布局空间，可按 Tab 聚焦，再按 Enter 打开原图。
3. 在 `illustration-coverage.json` 登记页面、主图和口径。独立控件用真实单图；多状态实图拼版说明各状态；配置、模型和布局辅助 API 以可见的用法组合为例。系统托盘和外部设计器素材不可冒充为本次实测。详细分类见[组件配图说明](../reference/illustrations.md)。
4. 重新生成站点再检查。要只校验 Markdown 和源图片，执行 `python docs-zh/check-illustrations.py --source-only`。默认还查生成 HTML 的替代说明、链接和源图片同一版本。

截图尺寸与颜色会受系统字体、主题和 DPI 影响；照片只说明显示状态，不代替 API 或测试结果。改动业务页面前请用隔离数据，截图不要包含实际联系人和订单。
