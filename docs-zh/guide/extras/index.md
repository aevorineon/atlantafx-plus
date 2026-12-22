# 可选模块：窗口装饰、表单校验与设计工具

窗口装饰与校验都是独立库，包含在默认 Maven 构建中。Scene Builder 是可选工具，通过 `upstream-extras` 配置加入；示例项目启动不要求安装它。

## 按需学习

- [HeaderButton 窗口标题按钮](header-button.md)
- [HeaderButtonGroup 窗口按钮组](header-button-group.md)
- [Decoration 工具化标题主题](decoration.md)
- [Rule 字段校验规则](rule.md)
- [RuleSet 表单校验集合](ruleset.md)
- [Validation Actions 校验结果动作](validation-actions.md)
- [Check 可复用校验谓词](validation-checks.md)

## 验证源码

从仓库根目录运行 `mvn -pl validation -am test`；本地集成阶段仍需区分 JavaFX Preview 窗口特性和标准 JavaFX 控件。

[Scene Builder 安装与限制](scene-builder.md)。
