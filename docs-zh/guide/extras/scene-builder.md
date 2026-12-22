# Scene Builder 可视化设计

Scene Builder 插件把 AtlantaFX 原版主题与控件带进设计工具。它不是业务项目运行依赖，也不表示 PLUS 所有控件会自动出现在 Scene Builder。

## 实窗预览

![Scene Builder 可视化设计：沿用仓库自带的上游 Scene Builder 实窗截图，此次未启动独立 Scene Builder。](../assets/components/base/scene-builder.png)

沿用仓库自带的上游 Scene Builder 实窗截图，此次未启动独立 Scene Builder。

## 构建插件

从仓库根目录运行：

```text
mvn -Pupstream-extras -pl scene-builder -am package
```

源码提供 Scene Builder 25+ 指南，当前插件 POM 使用 26.0.0 的工具包。按自己的安装形态查找插件 JAR 和应用目录。去掉原版文档中未完成的发布路径；不假设本组合已有独立下载。

## 安装到测试实例

1. 先备份 `SceneBuilder.cfg`，建议用单独的工具安装试验。
2. 把实际产出的插件 JAR 放进应用目录（常见为 Windows `<scene-builder>/app`、Linux `<scene-builder>/lib/app`、macOS `<scene-builder>/Resources/app`）。
3. 在配置当前 `app.classpath` 的原值后追加相对 JAR 路径。Windows 用分号，macOS/Linux 用冒号。保留原来所有项，填写实际文件名。
4. 重启工具，在 Preferences 和 Preview 分别检查主题。两者由不同入口控制，不保证同步。

## 验收与回退

拖入一个 Base 控件，并用项目的 Maven 应用入口打开对应 FXML。若设计器无法启动，先恢复配置备份并移除测试 JAR。Windows/macOS 安装步骤需在相应平台核验；普通 Sampler 和订单工作台可不经 Scene Builder 编译运行。

## 操作与排查

1. **配置并显示**：先确认工具版本与插件构建版本，再在测试安装中修改配置。
2. **验证**：截图不证明 PLUS 控件已出现在组件面板，也不代表各系统安装已验证。

