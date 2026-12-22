# 启动与依赖排查

先在仓库根目录运行 `mvn -v`，记下 Java 版本、Java Home、Maven 版本，并保留第一次报错的完整一行。不要从末尾的 `BUILD FAILURE` 猜根因。

| 症状 | 先检查 | 处理 |
| --- | --- | --- |
| `mvn` 不是可识别命令 | Maven 的 `bin` 是否在 PATH；使用的是不是新终端 | 修正 PATH，重开终端。 |
| `java -version` 显示 25，但 Maven 编译失败 | `mvn -v` 的 Java Home 和版本 | 修正 `JAVA_HOME`、IDE Maven Runner 或工具链。 |
| `Could not resolve … atlantafx-plus-controls:3.0.1` | 是否执行了 `mvn -pl sampler javafx:run -Pdev` 或进入子模块运行 | 回到含根 `pom.xml` 的目录，用 `mvn javafx:run`。独立工程按[本地安装](dependencies.md)。 |
| 公共依赖下载失败 | 报错是否为中央库的 JavaFX/Maven 插件而非本仓库兄弟模块 | 首次启动不要加 `-o`。按组织 Maven 镜像、代理、信任库规范配置。不要关闭 TLS 校验。 |
| 有编译输出但没有窗口 | 是否在无桌面环境、远程终端或桌面支持不完整的容器 | 在真实桌面会话中运行；无桌面测试不能替代 JavaFX 实窗。 |
| 出现两个 `atlantafx.base` 或拆分包错误 | `mvn dependency:tree` | 不要在同一 Java 进程混装 fork 和同名上游制品；检查外部 SDK/JAR。 |
| 看不到预期订单 | 环境变量、打开的台账路径、创建时间范围 | 先核对[数据位置和隔离](../recipes/orders-storage.md)，不要删数据试错。 |

## 开发模式不是安装步骤

`mvn javafx:run -Pdev` 用于源码调试，可监看 CSS 修改，不是 Sass 构建入口。日常从根目录 `mvn javafx:run` 即可。只需换主题或用 CSS 表达新的语义色时，不必重编全部 Sass。

