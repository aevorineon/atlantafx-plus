# 切换、局部覆盖和维护主题

AtlantaFX 主题使用一套语义查询色，PLUS 组件消费相同的角色。不要把某个亮色主题的字色硬编码到所有界面中。

## 切换主题

```java
ThemeManager.instance().setTheme(new PrimerLight());
PlusStyles.install(scene);
themeButton.setOnAction(event ->
    ThemeManager.instance().setTheme(new ScaffoldThemes.MidnightBlue()));
```

以上代码在 JavaFX 线程执行，需导入 `atlantafx.base.theme.ThemeManager`、`PrimerLight`、`ScaffoldThemes`，以及 `io.github.aevorineon.atlantafxplus.controls.PlusStyles`。原有 AtlantaFX 带 Primer、Nord 和 Cupertino 的亮／暗方案，以及 Dracula；项目另附清透日常、专注绿洲、琥珀复核、深海夜航、石墨夜幕、雾蓝晨光，合计 13 套。可在 Sampler 实际切换，也可在工作台个人设置预览并保存。

## 让一个模块拥有局部样式

将样式挂在目标模块的根节点上，保持导航或其他窗口不受影响。`PlusStyles.install(scene)` 与 `PlusStyles.install(parent)` 分别作用于场景和父节点。使用现成的 `PlusStyles.Area` 常量指定所需分类；不需要自建同名全局主题。在业务样式中优先用 `-color-bg-overlay`、`-color-fg-default`、`-color-border-default` 等语义查询色。

```css
.orders-help-panel {
    -fx-background-color: -color-bg-overlay;
    -fx-border-color: -color-border-default;
    -fx-padding: 12px;
}
.orders-help-panel .label {
    -fx-text-fill: -color-fg-default;
}
```

弹层可能是单独的窗口或 Scene，不保证任意子树主题会传播到第三方 Popup；先确认每个组件的宿主约定，再分别检查主题切换后的弹层内容和焦点。

## 只有维护 SCSS 时才重编

日常运行使用包内已生成 CSS。只有维护主题 SCSS 时，才在项目根目录执行：

```text
mvn -pl styles,sampler -am process-resources -Pregenerate-css
```

此配置按 POM 固定的 Dart Sass 版本刷新主题和 Sampler 的静态 CSS。变更完成后一起提交 SCSS 和生成的 CSS；不要给终端用户增加 Sass 前置条件。验收时至少在亮／暗主题和窄窗测试文字、边界、悬浮层和键盘焦点。

