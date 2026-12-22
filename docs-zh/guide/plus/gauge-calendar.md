# 仪表盘和贡献日历案例

把量表阈值和日期聚合放在应用数据层；组件负责按主题绘制、定位和选择。

新控件保持原有 AtlantaFX Puls 模块、JavaFX Region 与主题查询色体系，不使用 WebView 或第三方运行库。既可单独嵌入任何 JavaFX 页面，也可用原有 PulsChart GAUGE 分支。旧的 HEATMAP 矩阵图仍可使用。

## 实窗预览

![真实仪表阈值带、刻度和指针](../assets/components/plus/puls-gauge.png)

![实际日期贡献日历与月份标签](../assets/components/plus/puls-contribution-heatmap.png)

Linux JavaFX 27、Primer Light 实窗配图。可用相同业务领域比较仪表的当前值和贡献日历的按日离散记录。


## PulsGauge
示例使用阈值外带、仪表指针、主/次刻度和独立数字展示。外带设计参考 [Grafana Gauge](https://grafana.com/docs/grafana/latest/visualizations/panels-visualizations/visualizations/gauge/)；不复制其实现或资产。无业务区间设置时默认显示中性分段，不把数值高低当作好坏判断。

```java
var gauge = new PulsGauge(0, 100, 72);
gauge.setTitle("按期履约");
gauge.setSubtitle("最近 30 天");
gauge.setUnit("%");
gauge.setMajorTickCount(5);
gauge.setMinorTickCount(4);
gauge.setSweepAngle(240);
gauge.setRotation(0);
gauge.setTrackThicknessRatio(.16);
gauge.setBandThicknessRatio(.065);
gauge.setNeedleVisible(true);
gauge.setLabelsVisible(true);
gauge.setBandsVisible(true);
gauge.setBandLabelsVisible(false);
gauge.setValueFormatter(v -> "%.0f".formatted(v));
gauge.getBands().setAll(
    new PulsGauge.Band(0, 60, Color.CRIMSON, "待改善"),
    new PulsGauge.Band(60, 85, Color.DARKORANGE, "正常"),
    new PulsGauge.Band(85, 100, Color.SEAGREEN, "目标"));
gauge.setTrackPaint(null);  // 使用主题，亦可设显式 Paint
gauge.setNeedlePaint(null);
gauge.setTickPaint(null);
gauge.setValuePaint(Color.ROYALBLUE);
```

`valueProperty()` 可绑定指标值；NaN 代表空值。超出范围时弧和针停在可显示边界，但保留原始数值。区间带按输入顺序叠加并裁在表盘范围内；颜色和标签由业务决定。设置扫角和旋转仍须留出底部读数空间；极小窗口仅显示端点主刻度。可通过 Region/Label 的公用 CSS 类覆盖字体、色彩、卡片圆角及内边距。需要沿用 PulsChart 的 series、数值格式及选中回调时，可使用 `PulsChart.setGaugeConfigurator(g -> {...})` 配置其瞬时内部仪表；默认范围是 0 到 target，指定 Y 轴范围时改用该范围。

## PulsContributionHeatmap
参考 [GitHub 贡献日历](https://docs.github.com/en/account-and-profile/how-tos/contribution-settings/viewing-contributions-on-your-profile) 的每周列、每天一格、月份和星期、五个颜色等级，以及点击日期查看实际值。这里只接收调用方传入的 LocalDate 和计数，不访问 GitHub；时区换算由调用方决定。

```java
var calendar = new PulsContributionHeatmap(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
calendar.setTitle("提交日历");
calendar.setSubtitle("合成示例");
calendar.setUnit("次");
calendar.setLocale(Locale.SIMPLIFIED_CHINESE);
calendar.setFirstDayOfWeek(DayOfWeek.SUNDAY);
calendar.setCellSize(12);
calendar.setCellGap(3);
calendar.setCornerRadius(2);
calendar.setWeekdayLabelInterval(2);
calendar.setMonthLabelsVisible(true);
calendar.setDayLabelsVisible(true);
calendar.setLegendVisible(true);
calendar.setTotalVisible(true);
calendar.setLegendCaptions("较少", "较多");
calendar.setLevels(List.of(1d, 3d, 7d, 13d), List.of(
    Color.web("#ebedf0"), Color.web("#9be9a8"), Color.web("#40c463"),
    Color.web("#30a14e"), Color.web("#216e39")));
calendar.setValues(Map.of(LocalDate.of(2026, 1, 5), 3, LocalDate.of(2026, 1, 6), 13));
calendar.setTooltipFormatter(d -> d.date() + " · " + d.value());
calendar.setOnDaySelected(d -> System.out.println(d.date()));
```

色阶为零加正数等级；正数首先进入第 1 阶，其余下界严格递增；传空配色列表使用主题默认绿色。未提供的日期按零显示。日期范围含首尾，最多 732 天，范围外不绘格子；窄窗保留方格尺寸并可水平滚动。Tab 进入当前日期，方向键移动一天或一周，Home / End 跳到范围首尾，Enter / Space 确认。鼠标点击日格也会触发 `setOnDaySelected`；`selectedDayProperty()` 可观察日期、数值和等级。应用可以通过设置图例/月份标签/星期标签及格式化器配合不同语境。

## 继续阅读

[PLUS 组件总览](index.md)
