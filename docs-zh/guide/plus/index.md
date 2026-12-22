# AtlantaFX PLUS 扩展组件

这里的“扩展”落在 `io.github.aevorineon.atlantafxpuls.controls` 模块。AtlantaFX PLUS 产品文档同时覆盖原版 AtlantaFX 与扩展；本页只列扩展包中的公开控件和辅助类型。

先选一个控件阅读最小示例，再从 Sampler 的 Puls 栏验证行为；有实际台账场景时，使用订单工作台中的应用路径。不要把 Vue、DOM 或 Element Plus 的工作流/API 当作此 JavaFX 模块的同名契约。

## 表单与选择

- [Autocomplete 自动补全输入框](autocomplete.md)
- [Cascader 级联选择](cascader.md)
- [Mention 单行提及输入](mention.md)
- [MentionArea 多行提及输入](mention-area.md)
- [PulsForm 验证表单](puls-form.md)
- [PulsFormModel 嵌套表单模型](puls-form-model.md)
- [PulsInputNumber 数字输入](puls-input-number.md)
- [PulsInputOtp 分格输入](puls-input-otp.md)
- [PulsInputTag 标签输入](puls-input-tag.md)
- [PulsTagPalette 标签配色模型](puls-tag-palette.md)
- [Rate 评分](rate.md)
- [Transfer 双列穿梭选择](transfer.md)
- [Upload 本地文件选择与上传队列](upload.md)

## 数据显示与布局

- [Avatar 头像](avatar.md)
- [AvatarGroup 头像组](avatar-group.md)
- [Badge 徽标](badge.md)
- [Border 边框与分隔线](border.md)
- [Borders 流式边框组合](borders.md)
- [AtlantaDescriptions 描述列表](atlanta-descriptions.md)
- [AtlantaSpanReport 跨格报表](atlanta-span-report.md)
- [ImageCropPane 图片裁剪](image-crop-pane.md)
- [ImageViewPane 图片预览](image-view-pane.md)

## 表格与列表

- [AtlantaTable 增强表格](atlanta-table.md)
- [ExpandableTableRows 可展开表格行](expandable-table-rows.md)
- [KeyedTableSelection 表格选择快照](keyed-table-selection.md)
- [OverflowTableCell 截断文本与复制](overflow-table-cell.md)
- [TableChecks 表格批量勾选](table-checks.md)
- [TableColumnFilter 表头筛选](table-column-filter.md)
- [TableColumnSummary 表格底部汇总](table-column-summary.md)
- [TableDataPipeline 过滤、排序与汇总管线](table-data-pipeline.md)

## 消息、通知与引导

- [BubblePlacement 气泡定位](bubble-placement.md)
- [MessageBox 确认、提示与输入弹框](message-box.md)
- [PlusTrayNotification 桌面角落轻通知](plus-tray-notification.md)
- [Popconfirm 气泡确认](popconfirm.md)
- [PulsCloseButton 关闭按钮规范](puls-close-button.md)
- [PulsLoading 加载遮罩](puls-loading.md)
- [PulsMessageToast 九方向轻消息](puls-message-toast.md)
- [PulsNotification 应用内通知卡片](puls-notification.md)
- [SystemTrayNotifications 系统托盘适配](system-tray-notifications.md)
- [Steps 步骤条](steps.md)
- [Timeline 时间线](timeline.md)
- [Tour 界面引导](tour.md)

## 统计和图表

- [Countdown 倒计时](countdown.md)
- [Statistic 基础统计值](statistic.md)
- [PulsStatisticCard 增强统计卡](puls-statistic-card.md)
- [PulsChart 原生图表](puls-chart.md)
- [PulsChartAppearance 图表外观配置](puls-chart-appearance.md)
- [PulsGauge 仪表盘](puls-gauge.md)
- [PulsContributionHeatmap 贡献日历热力图](puls-contribution-heatmap.md)

## 接入与主题

- [PulsConfig 可复用流式设置](puls-config.md)
- [PulsScrollBars 滚动条样式策略](puls-scroll-bars.md)
- [PulsStyles PLUS 样式安装](puls-styles.md)

## 专题学习与 API

- [图表类型：基础类型与数据契约](chart-types.md)：从折线、柱形到桑基和箱线，查看每一类图表接收的数据、交互和真实边界。
- [折线分段配色和十字线](chart-crosshair.md)：先设置线条外观，再按实际数据配置逐段颜色和十字线。
- [图表视觉参数和 CSS](chart-css.md)：用类型化配置与 CSS 两个层级分工，区分公开契约、主题和私有结构。
- [图表扩展：新增十类图形](chart-extended.md)：为新图型选择匹配的工厂和样式选项，不把不同统计口径混用。
- [仪表盘和贡献日历案例](gauge-calendar.md)：把量表阈值和日期聚合放在应用数据层；组件负责按主题绘制、定位和选择。
- [弹框结果、验证与关闭原因](messagebox-recipes.md)：先决定关闭或取消的含义，再绑定异步驱动的验证及提交反馈。
- [应用内、桌面与系统通知的选择](notification-recipes.md)：根据提醒是否应留在工作区或出现在桌面角落选择不同通知通道。
- [局部和整窗加载的生命周期](loading-recipes.md)：以任务真实提交/退出为边界管理临时遮罩，不让其长期夺取键盘焦点。
- [场景和单个控件滚动案例](scrollbar-recipes.md)：在全局默认、控件类别和局部例外三层之间设置滚动条可见规则。
- [表单与队列验证案例](forms-recipes.md)：使用实际模型、校验规则和可复用输入组件组织一个可重复验证的业务表单。
- [表格与描述列表案例](table-recipes.md)：沿用原生 TableView 列与行语义，按业务需要接入独立的筛选、钉列、描述列表。
