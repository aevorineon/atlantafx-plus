# 表单与队列验证案例

使用实际模型、校验规则和可复用输入组件组织一个可重复验证的业务表单。

仅依赖 JavaFX 和 AtlantaFX 3.0.0。展品和回归不连接网络。公开入口表单 `PulsForm` / `PulsFormModel` 支持异步和同步规则、嵌套与索引属性、稳定 ID 动态行、逐项校验和重置；数字 `PulsInputNumber` 支持 BigDecimal、精度、界限、严格步进、布局和只读；`PulsInputTag` 支持分隔粘贴、键盘、拖动、清空与限额；`PulsInputOtp` 支持自定义字符、长度、遮蔽、分隔器、三种外观和位数状态。对照 [Form](https://element-plus.org/zh-CN/component/form.html)、[Input Number](https://element-plus.org/zh-CN/component/input-number.html)、[Input Tag](https://element-plus.org/zh-CN/component/input-tag.html)、[Input OTP](https://element-plus.org/zh-CN/component/input-otp.html)。

没有 Vue slot、DOM、HTML 键盘 inputmode、短信自动填充及全套 async-validator schema。运行 `qa/PulsFormProbe.java` 可复现实际 JavaFX 测试（类路径加入两个模块以及原版 AtlantaFX base，模块路径加入 JavaFX controls）。

## 实战预览

![本地商品表单运行截图：点保存时显示行内校验错误。](../assets/components/plus/puls-form.png)

## 对照 Element Plus 2.14.9

以下是逐个文档示例编写的原生 JavaFX 用法，不是同一个演示的重复入口。每节展示可执行的控件和实际 Java 源代码标记。

| 上游示例标识 | 个数 | JavaFX 真实操作 |
| --- | ---: | --- |
| [Form](https://github.com/element-plus/element-plus/tree/2.14.9/docs/examples/form) | 9 | 混合活动表单、行内查询、标签对齐、普通验证、跨字段/异步规则、稳定 ID 动态数组、数字验证、密度、组合标签可访问语义。 |
| [Input Number](https://github.com/element-plus/element-plus/tree/2.14.9/docs/examples/input-number) | 10 | 小数与步进、严格网格、禁用/只读、尺寸、控制位置、图形、前后缀和用户定义的 BigDecimal 格式化/解析。 |
| [Input Tag](https://github.com/element-plus/element-plus/tree/2.14.9/docs/examples/input-tag) | 12 | Enter/Space、分隔输入、限额、折叠与提示、禁用、清空和清空图形、重排、尺寸、标签节点、前后缀。 |
| [Input OTP](https://github.com/element-plus/element-plus/tree/2.14.9/docs/examples/input-otp) | 8 | 长度、外观、尺寸、禁用/只读、遮蔽、分隔节点和按位置验证字符；保留开头的零。 |
| [Upload](https://github.com/element-plus/element-plus/tree/2.14.9/docs/examples/upload) | 10 | 超限替换、头像、照片墙、缩略图工厂、有缩略图的列表、受控列表、拖放、目录、手动上传和实际任务取消。 |

目录选择必须由操作者明确发起。JavaFX 端在后台扫描最多 8 层、2,500 项和 200 个文件候选，不跟随符号链接；之后按上传队列限额及单文件约束添加。不模拟网页的目录相对路径、XMLHttpRequest、浏览器 File 对象、生产服务端或 Vue slots。样例使用选中的本地文件或合成图片，实际读取文件并暴露进度/取消；不调用网络。对于金额，非法编辑保留上次有效值，而不是 JavaScript 的 NaN。验证码按 Unicode 码点验证，不包含移动端键盘或短信自动填充。

`qa/PulsFormDocsProbe.java` 创建实际 JavaFX Stage 装载 49 个官方展品及额外订单工作台，并独立验证货币解析、标签折叠不丢值、基础表单模型字段及有符号链接的真实目录扫描。它不代表每个上游浏览器交互均已自动化，也不是 Windows 屏读器或系统拖放验收。

## Java API 对照：当前实现复审

对照版本固定为 Element Plus 2.14.9 的表单组件文档。下面列出行为映射与仍未提供的能力，不将 HTML / Vue 接口视为 Java 二进制接口。

| 控件 | 已有等价入口 | 尚有差异 |
| --- | --- | --- |
| Form | `validateAsync()`、`validateFieldAsync(id)`、`validateFields(ids)`、`reset(ids)`、`clearValidation(ids)`、`scrollToField(id)`、`getFieldContexts()`、`getFieldContext(id)`、`Binding<T>.setInitialValue(value)`、`captureInitialValues(ids)`、`setOnValidate` 和 `setFieldValidateEvent`。 | 不解释 async-validator / Vue 的规则对象，不接受没有 Java 类型信息的批量初始值 Map；滚动定位采用最近的本地 ScrollPane，而非浏览器滚动参数。 |
| Input Number | `BigDecimal` 值和 `valueProperty()`、范围、严格步进、`commit()`、`getEditor()`、只读、`StringConverter<BigDecimal>`、前后缀和按钮 Node。 | change 值可由 JavaFX 观察；没有 Web 专用的 name、inputmode、原生 input/change/focus 事件签名。错误编辑保留已提交的值并暴露 invalid 属性。 |
| Input Tag | `getTags()` 的可观察列表、`addTag`、`moveTag`、`setTrigger`、`setDelimiter`、折叠提示、只读、标签工厂以及 `getEditor()`。 | 列表变化由 JavaFX ListChangeListener 观察；不额外重复发出所有 Web add/remove/drag/clear 事件。直接使用宿主列表的更改与用户交互来源不作同一事件区分。 |
| Input OTP | `codeProperty()`、`setOnComplete`（finish）、`setOnChange`（焦点离开整组且值变化）、`setOnGroupFocus` / `setOnGroupBlur`、`focus()` / `blur()`、`getCell(i)` / `getCells()`、`setIndexedSeparator` 及 JavaFX 无障碍名称。 | 默认输入保留数字规则，可替换验证器接受任意字符；没有移动端 inputmode、自动填充、Vue 插槽或独立 HTML Form validate-event。 |
| Upload | 可观察队列、预览、拒绝、队列及状态事件；每项进度 / 错误属性、同步及异步前置检查、自定义传输及取消、`addFiles` / `setFiles`、`submit`、`abort`、`clearFilesAsync`。 | 传输由应用注入，不提供浏览器 XMLHttpRequest action / method / headers / with-credentials 或任意响应体回调；可以在注入的客户端自行配置请求、使用返回内容。仍无 Vue 作用域插槽和按状态的 clearFiles 重载。 |

`qa/PulsOtpFocusProbe.java` 验证真实 Scene 的整组进出焦点、内部自动跳位不重复触发、遮蔽后焦点保持、前导零和失焦后的更改通知。`qa/PulsFormsDefaultLayoutProbe.java` 通过正式 Launcher 和默认窗口检查 5 个 Puls 路由的 50 个示例（含额外订单工作台），以及原版 Accordion 的 3 个带源码示例，读取实际屏幕像素来排除只有容器没有内容的假阳性；不设置固定示例高度，也不强制 CSS 或布局。

默认窗口回归启动方式：使用与 Maven Sampler 相同的 JDK、运行模块路径和可显示桌面，在仓库根目录设置 `PULS_MODULE_PATH` 后执行 `./qa/run-puls-forms-default-layout.sh`。默认每个路由取一组真实屏幕像素，并对全部 53 节验证尺寸和准确源码文字；附加 `--all-pixels` 对每一节做真实屏幕取样。启动脚本隔离窗口位置偏好，避免个人设置覆盖原始默认尺寸。

## 标签对齐、颜色和照片墙

- `PulsForm#setLabelPosition` 设置左、右或顶部标签；`Appearance.labelPosition` 覆盖单行，`setLabelWidth` 为横向布局预留标签列。较长的标签在本列内换行，不应挤偏其他行的编辑器；顶部标签不占侧边列。
- `PulsInputTag#setAutomaticColors(true)` 才启用稳定色板，默认仍遵循 AtlantaFX 主题。可用 `setTagPalette` 按字符串覆盖，回调返回 `null` 时按自动配色或主题回退。`PulsTagPalette.on` 比较黑白前景对比度，显式前景与背景不满足 4.5:1 会拒绝。
- 照片墙保留真实缩略图、上传状态和取消/重试；预览和移除按钮始终可发现，悬停或键盘聚焦时加强可见度。原有预览回调及移除前置检查继续生效。

## 订单工作台

Form 的「订单工作台」是额外的业务案例，不计入官方 2.14.9 示例。商品支持自动完成；收货包含级联地区、日期、时间、单选、开关和复选；结算包含精确数量与单价、折扣滑块、实时金额、颜色、评分、标签、提及与审批穿梭；本地附件进入队列但不会上传。包含同步规则、模拟异步发票规则、单项/整单校验、滚动到字段并聚焦、清除校验、动态说明、重置及草稿基准。草稿基准仅保留在当前窗体内存，重新打开或退出不会保留；提交只显示本地回执，既不联网也不对外存储。演示码是 `1234`，不计入草稿。实窗行为探针：`qa/PulsOrderFormProbe.java`。


### 对照 2.14.9：字段定位和数字输入

- 表单侧边标签按关联交互节点高度居中；订单的单选组、开关和复选行不再使用统一的固定上偏移。顶部标签不受此逻辑影响。`focusField(id)` 合并字段滚动与焦点定位，比单纯滚动更便于键盘继续编辑。
- Input Number 的两侧、右侧和隐藏模式共用一个外框；外框响应焦点和错误，按钮有独立的可见焦点状态。保留小数步进、`BigDecimal`、格式器、专用图标和前后缀。
- 新增明确的 `focus()` / `blur()`、`setPromptText`、`setTextAlignment(HPos)`、`setValueOnClear(BigDecimal)`，以及范围、精度、严格步进的读取方法。清空提交默认返回 null；设定恢复值时仍执行范围、步进和精度校验；不接受浏览器专用的字符串 `min` / `max` 哨兵。
- Element Plus 的浏览器事件、`inputmode`、HTML tabindex 和 Vue 属性/插槽不直接移植；JavaFX 使用 `getEditor().focusedProperty()`、`valueProperty()`、无障碍名称与原生遍历。默认编辑语法使用普通十进制，不接受科学计数；应用可通过 `StringConverter<BigDecimal>` 自定义格式和解析。非法草稿仍保留上一次有效数字，与网页行为有意不同。

## 从截图复现一次校验

1. 在 Sampler 打开 **Puls → Form Controls → Form**，进入基础表单或订单工作台。自动化用同样的公开 API，不需要额外设置 Sass。
2. 留空必填字段提交，检查错误显示、首个错误字段焦点和不修改模型的规则。随后输入有效值再次校验，检查行内错误消失、状态恢复。
3. 对异步规则分别覆盖等待、失败与重试。输入旧值后立即改成新值，旧请求即使晚到也不应覆盖新结果。
4. 图片队列仅使用可删除的本地样本。选择文件后先看预览和队列状态；不要把本地已选误解为已上传或已保存。尝试重复图片、超限文件或取消移除，检查状态与错误可区分。

本页配图由 `docs-zh/qa/PlusFormsScreenshots.java` 实际打开 JavaFX 窗口拍摄；代码示例是 API 教学用法，与图中的演示数据不要求相同。

## 继续阅读

[PLUS 组件总览](index.md)
