# 原版 Base 组件与主题

独立控件、布局和工具页由当前 Base 模块源码核对。入门时可以先组合标题、主导航、内容和弹层，再按需要加入 PLUS 组件。

## 按需学习

- [Breadcrumbs 面包屑](breadcrumbs.md)
- [Calendar 月历](calendar.md)
- [CaptionMenuItem 菜单内说明](caption-menu-item.md)
- [Card 内容卡片](card.md)
- [CustomTextField 附件输入框](custom-text-field.md)
- [MaskTextField 掩码输入框](mask-text-field.md)
- [Message 页面消息](message.md)
- [ModalPane 同场景模态层](modal-pane.md)
- [Notification 应用内通知](notification.md)
- [PasswordTextField 密码显示切换](password-text-field.md)
- [Popover 带箭头气泡](popover.md)
- [ProgressSliderSkin 进度滑块皮肤](progress-slider-skin.md)
- [RingProgressIndicator 环形进度](ring-progress-indicator.md)
- [SegmentedControl 分段选择](segmented-control.md)
- [SelectableTextFlow 可选择文本流](selectable-text-flow.md)
- [Sidebar 应用侧栏](sidebar.md)
- [SidebarGroup 折叠导航组](sidebar-group.md)
- [SidebarNav 可选择侧栏项](sidebar-nav.md)
- [SidebarSection 侧栏分区标题](sidebar-section.md)
- [SidebarHeader 侧栏头部](sidebar-header.md)
- [SidebarFooter 侧栏底部](sidebar-footer.md)
- [SidebarItem 侧栏条目基类](sidebar-item.md)
- [Spacer 弹性间距](spacer.md)
- [Spin 动画加载基元](spin.md)
- [TabLine 可定制标签栏](tab-line.md)
- [Tab 标签模型](tab.md)
- [TabMenuButton 标签列表入口](tab-menu-button.md)
- [TabContextMenu 标签菜单](tab-context-menu.md)
- [Tile 设置项](tile.md)
- [ToggleLabel 可选中标签](toggle-label.md)
- [ToggleSwitch 开关](toggle-switch.md)
- [DeckPane 堆叠切页容器](deck-pane.md)
- [InputGroup 组合输入](input-group.md)
- [ModalBox 模态内容盒](modal-box.md)
- [主题系统与设计令牌](themes.md)
- [Typography 排版样式](typography.md)
- [BBCode 富文本](bbcode.md)
- [Animations 动效工厂](animations.md)

- [原生 JavaFX 控件的样式矩阵](themed-javafx.md)

## 如何统计与定位公共 API

Base 有 34 个组件、容器、明确可用的模型/皮肤入口，本索引为它们各设一页；另有 4 个主题、排版、富文本和动效模块指南。SidebarItem 记录侧栏对象共同 API，ProgressSliderSkin 是显式使用的正式皮肤入口。其余 Skin/Behavior 以及事件、枚举、辅助类型不是独立视觉组件，由相关组件说明引用，不能拿来凑组件数量。主题课和可选模块单列。
