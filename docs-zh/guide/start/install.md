# 安装：从 Windows 和编辑器开始

本教程采用 «准备环境 → 打开源码 → 从根目录运行 → 验证结果» 的顺序，参考 [Flutter 安装指引](https://docs.flutter.dev/install/with-vs-code) 的教学结构。不需要安装 Flutter 或 Dart。

## 1. 检查环境

准备 JDK 25、Maven 3.9 或更新的 3.x、与本机架构相符的可用图形桌面。项目 POM 固定 JavaFX 27，由 Maven 解析；不要额外手动复制 JavaFX SDK 的 JAR。可从 [Adoptium 安装指南](https://adoptium.net/installation/) 和 [Apache Maven 安装页](https://maven.apache.org/install.html) 获取工具。

在新打开的 PowerShell 里执行：

```powershell
java -version
mvn -v
```

两条命令都应能执行，且 `mvn -v` 输出的实际 Java 为 25。若 Maven 认错 JDK，先按本机安装位置修正当前终端的环境变量，再重新检查：

```powershell
$env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\你的JDK25目录'
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
mvn -v
```

此处路径是占位示例，不要不加修改直接运行。若 `mvn` 不在 PATH，按 Maven 安装文档把安装目录下的 `bin` 加入 PATH，然后重开终端。

## 2. 打开整个项目

解压源码到一个新文件夹。打开同时含有 `pom.xml`、`base/`、`sampler/` 的根目录，不要只打开 `sampler/`。

- **VS Code**：安装 [Extension Pack for Java](https://code.visualstudio.com/docs/languages/java)，使用「文件 → 打开文件夹」。编辑器的 JDK 与终端可能是两套配置；先在集成终端验证 `mvn -v`。
- **IntelliJ IDEA**：使用「文件 → 打开」选根目录的 `pom.xml`，按 Maven 工程导入。将项目 SDK 和 Maven Runner 的 JDK 设为 25；编辑器遇到提示时从根项目重新导入。[JetBrains Maven 指南](https://www.jetbrains.com/help/idea/maven-support.html)。

## 3. 在根目录运行

```powershell
mvn javafx:run
mvn -Porders javafx:run
```

一次运行一个命令，关闭第一个窗口后再执行第二条。第一条启动 **AtlantaFX PLUS Sampler**，第二条启动 **商品订单管理**，不会再额外打开 Sampler。正常启动不要求先执行 `mvn install`，不会编译 Sass，也不需要 Node.js。第一次仍可能从配置的 Maven 仓库下载普通依赖。

## 4. 验证结果

在 Sampler 左侧进入 **Plus → Charts & Statistics**，滚动查看图表及其 Java 示例。订单工作台选择 **运营 → 图表分析**，可切换 7／30／90 天；首次没有订单时应出现诚实空态，不会生成假订单。

如果没有窗口或缺少兄弟模块，先读[启动排查](troubleshooting.md)。准备把控件用于已有项目时，读[在另一个 Maven 项目接入](dependencies.md)。

