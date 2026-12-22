# 表格与描述列表案例

沿用原生 TableView 列与行语义，按业务需要接入独立的筛选、钉列、描述列表。

来源：[Table](https://element-plus.org/zh-CN/component/table) · [Descriptions](https://element-plus.org/zh-CN/component/descriptions)。对应的是 JavaFX 使用方式，不是 Vue DOM、props、slot 或像素级实现。

| 官方 Table 示例 | 桌面支持 |
|---|---|
| 基础、斑马纹、边框、状态 | AtlantaTable 继承标准 TableView；原生行状态样式。 |
| 溢出提示 | 真实文本截断判断，只在溢出时显示；可右键复制完整字段。 |
| 固定表头、适应高度 | JavaFX 原生固定表头；拖动分隔条演示可变视口。 |
| 固定列、固定列与表头、固定分组表头 | `AtlantaTable.setPinnedColumns(leading, trailing)` 使用单个原生表格的真实列单元及表头。支持完整左、右边沿列和顶层列分组及原生固定表头；不复制视口或数据。 |
| 多级表头 | 父 TableColumn 持有原生子列。 |
| 单选、多选 | 原生当前行；独立复选行模型、禁选与保留主键。 |
| 排序、筛选 | 原生列头排序；业务条件按列组合、列内多选。 |
| 自定义列/表头 | 实际 JavaFX 行按钮和表头操作。 |
| 展开行 | 可按稳定键单行或多行展开、传入逐行可展开条件及预设展开键；实测原生行高变化。 |
| 树形、延迟加载、可勾选树 | 独立原生 TreeTableView，首次展开建子项，父子勾选联动；非 TableView 内嵌树。 |
| 合计行 | 叶列顺序及宽度，随可见数据变化；约束宽度且无水平滚动。 |
| 跨行跨列表格单元格 | 普通 TableView 无通用单元格合并。Descriptions 支持自己的双轴网格，不能替代编辑型 TableView。 |
| 自定义序号 | 按实际排序/过滤投影视图计算。 |
| Table 布局 | 演示约束和非约束列宽，非浏览器 CSS table-layout 等价。 |
| Tooltip formatter | typed 行值可以分别生成显示与悬停文本；只在真实截断时出现提示，复制保留显示原文，不兼容 Vue VNode API。 |

Descriptions 五种映射均可运行：基础（标题和额外操作）；大小和边框；垂直标签；真正的行跨/列跨；自定义标签宽度、两种对齐与 CSS 类。网格布置只向后按行找可容放的区域、不覆盖已占格。列数改动时跨列最多占整行，原生节点保持身份和输入状态。没有 CSS 单位字符串和 Vue 插槽 ABI。

### 窄页面与只读跨行报告

描述列表默认最小列宽为 165 px。窗口变窄时自动减列；`setColumns` 设置最大列数，`effectiveColumnsProperty()` 可监听当前布局，`setMinimumColumnWidth(0)` 恢复固定列数。文本按实际分配宽度换行，重新布局不会销毁值控件。

`AtlantaSpanReport` 是独立的原生只读网格，支持实际跨行跨列。提交新布局前验证重叠及越界；不能当作对 `TableView` 可编辑/排序合并格的实现。可编辑普通 TableView 单元合并仍列为差异。

### 值可见性复验

描述网格和单元的最小高度都使用当前宽度的自然内容高度，而不是只留单元内边距。窄窗口内由页面的 ScrollPane 负责滚动；重排继续保留已有值节点、焦点和输入。实际启动采样器后检查的不只是场景节点：`qa/DescriptionsSamplerVisibilityProbe.java` 进入 Plus → Tables & Descriptions → Descriptions，逐一检查皮肤字形的屏幕像素及输入状态，并验证只读跨行列报表也能在真实页出现。

### 固定列 API 的条件

`AtlantaTable.setPinnedColumns(leading, trailing)` 接受顶层列的有序前缀和后缀；可指定整个分组，不接受只固定分组内的零散子列。保持原生行和列数据、选择、焦点、排序和滚动单一来源。固定列要求原生**可变**行高（`fixedCellSize <= 0`），没有关闭行虚拟化；未启用此 API 的表格继续使用原生默认皮肤。RTL、第三方皮肤、固定区占满窄视口、或调用方改成不符合前后缀的列顺序时，不绘制固定层，保留一般横向滚动。可用 `pinsActiveProperty()` 查看实际启用状态。此实现不覆盖原生列拖动的所有状态、列内子项跨越固定边界或任意单元格合并。

`qa/PinnedAtlantaTableProbe.java` 检验真实左右列及分组表头的屏幕锚点、实际鼠标点击与原生排序、变高行、虚拟滚动、重载和窄视口退化。原生 TableView 任意行列合并仍未实现。只读 `AtlantaSpanReport` 支持小型等宽报表的跨行跨列，不支持普通表格编辑、固定列或排序联动。

### 描述示例的视觉与交互

基础例采用无边框摘要；其余例演示有边框分隔、原生色板状态标签、可展开说明、大小与边框开关，以及横向/纵向切换中的真实跨行。布局状态会显示当前实际列数，编辑控件和输入值不会随之重建。样式使用 Primer 等当前原生色板的语义颜色，不是 Element Plus 网页像素或 Vue API 的复制。


### 多行展开

`AtlantaTable.addDetails(...)` 返回 `ExpandableTableRows`。默认保持单行语义；使用
`setMultiple(true)` 开启同时查看多项，`setExpandedKeys(...)` 设置初始键或全部收起，
`setExpandable(...)` 判定哪些行允许展开，`expandedKeysProperty()` 观察只读快照。
排序、筛选及虚拟行复用不会把详情串到其他键；隐藏的展开键保留，替换为无关数据集时可主动清除。
旧的 `expandedKeyProperty()` 仍可设置单行；写入新键会替换多行集合。折叠和离开虚拟视口
会释放详情节点，故不提供 Element Plus 的 `preserve-expanded-content`；需要保留编辑内容时
应将状态放在按键存储的业务模型中。固定行高不支持行详情。

`qa/ExpandableTableRowsProbe.java` 用真实窗口验证多个展开高度、未授权行的禁用按钮、
鼠标独立收起、排序与虚拟滚动、兼容 API 和 Gallery 的可运行示例。

## 实战预览

![本地库存表运行截图：汇总页脚显示金额合计。](../assets/components/plus/table-column-summary.png)

## 从截图复现一次筛选与汇总

1. 在 Sampler 打开 **Plus → Tables & Descriptions → Table**。建立三个稳定业务键，先选择或勾选其中一个，再按金额排序。
2. 列头选「可售」，核对数据行、筛选计数和汇总范围一致；清除筛选后恢复原始记录。使用 `matchingItems()` 为筛选后的总额提供数据。
3. 把表格拉窄，确认需要固定的前后缀列仍可操作。如果宿主宽度已不足，检查 `pinsActiveProperty()` 并处理自然退化；不要通过隐藏必要列伪造固定成功。
4. 刷新时替换行对象但保留同一 SKU，核对选择或展开仍落在同一个键上。再测试完全无关的数据集，按业务意图清空历史勾选或展开状态。

演示里不读本机订单或账户。原生表格、描述列表和汇总网格是不同容器，各自的布局限制见对应组件页。

## 继续阅读

[PLUS 组件总览](index.md)
