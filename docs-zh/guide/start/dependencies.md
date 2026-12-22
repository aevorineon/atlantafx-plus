# 在另一个 Maven 项目接入

只运行仓库内的 Sampler 或订单工作台时，按[源码启动](install.md)运行即可，不必先安装制品。只有把控件接入另一个独立工程时，才需要按下文把对应模块安装到该工程可访问的 Maven 本地仓库。

## 1. 安装本仓库中的两份制品

从 AtlantaFX PLUS 根目录执行：

```text
mvn -pl "base,puls-controls" -am -DskipTests install
```

`-am` 也构建依赖的上游模块，安装同版本 POM 及 JAR；此处略过自动测试以完成接入准备，不能把略过测试称为测试通过。第二工程应使用同一个 Maven 本地仓库。如果第一个工程通过 `-Dmaven.repo.local=…` 安装，第二个工程同样传入该参数。

## 2. 在独立目录创建 pom.xml

本例的 `mainClass` 对应[第一个窗口](first-app.md)。保留 fork 的 groupId 和 3.0.0 版本，不要混用发布版 AtlantaFX 原版同名模块。JavaFX 为 27，与当前仓库保持一致。

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0">
    <modelVersion>4.0.0</modelVersion>
    <groupId>demo</groupId>
    <artifactId>atlanta-hello</artifactId>
    <version>1.0.0</version>

    <properties>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <maven.compiler.release>25</maven.compiler.release>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.openjfx</groupId>
            <artifactId>javafx-controls</artifactId>
            <version>27</version>
        </dependency>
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

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>3.8.1</version>
            </plugin>
            <plugin>
                <groupId>org.openjfx</groupId>
                <artifactId>javafx-maven-plugin</artifactId>
                <version>0.0.6</version>
                <configuration>
                    <mainClass>demo.atlantafx/demo.atlantafx.HelloAtlanta</mainClass>
                    <options>
                        <option>--enable-native-access=javafx.graphics,atlantafx.base</option>
                        <option>-Djavafx.enablePreview=true</option>
                        <option>-Djavafx.suppressPreviewWarning=true</option>
                    </options>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
```

`atlantafx-base` 和 `atlantafx-puls-controls` 是 Maven 制品名；`atlantafx.base` 和 `io.github.aevorineon.atlantafxpuls.controls` 是 Java 模块名，放在 `module-info.java`。只需要 PLUS 基础控件时不必引入 Sampler、订单工作台或文档项目。窗口装饰、加载与验证等按需配置。

## 3. 验证接入

在应用工程根目录执行 `mvn dependency:tree`，确认能解析 `atlantafx-base` 和 `atlantafx-puls-controls`，版本与本次安装的源码一致。再运行[第一个窗口](first-app.md)，检查原生 JavaFX 控件、AtlantaFX 主题与 PLUS 控件是否能在同一场景正常显示。

| 遇到的问题 | 优先检查 |
| --- | --- |
| 找不到对应制品 | 本地安装是否成功、版本是否一致，以及两个工程是否用了同一个 Maven 本地仓库。 |
| 提示模块重复 | 检查是否同时引入了本项目和原版 AtlantaFX 的同名模块。 |
| PLUS 控件有结构但没应用样式 | 确认主题与 PLUS 样式都已安装到场景，做法见[示例代码](first-app.md)。 |

## 4. 升级或排查

先从匹配的源码重新安装，再重新导入消费工程。不能通过随意改成未验证的坐标来修复找不到 JAR。若项目已经引入上游 AtlantaFX，同一 Java 进程只应出现一份 `atlantafx.base`。用 `mvn dependency:tree` 检查传递依赖，再决定排除项。

