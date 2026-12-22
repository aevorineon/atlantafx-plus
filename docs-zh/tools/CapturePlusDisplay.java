/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxpuls.controls.*;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

/** 使用已编译的 AtlantaFX PLUS 在实际图形会话中生成离线文档配图；不读业务台账。 */
public class CapturePlusDisplay extends Application {
    static final Color BLUE = Color.web("#1d63cc"), GREEN = Color.web("#168058"), AMBER = Color.web("#a25104");
    record Shot(String slug, String title, int width, int height, Consumer<StackPane> populate,
                boolean useDesktop, boolean hoverChart) {}
    final ArrayDeque<Shot> queue = new ArrayDeque<>();
    final Path output = Path.of(System.getProperty("puls.docs.shots", "docs-zh/guide/assets/components/plus"));
    Stage stage;
    PlusTrayNotification desktop;
    Popconfirm confirmation;
    Tour guide;
    boolean complete;
    int count;

    public static void main(String[] args) { launch(args); }
    @Override public void start(Stage primary) throws IOException {
        Files.createDirectories(output);
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        stage = primary;
        stage.initStyle(StageStyle.UNDECORATED);
        stage.setTitle("AtlantaFX PLUS 文档实窗截图");
        stage.setX(60); stage.setY(58);
        prepare();
        String only = System.getProperty("puls.docs.only");
        if (only != null) {
            var selected = Set.of(only.split(","));
            queue.removeIf(shot -> !selected.contains(shot.slug()));
            if (queue.size() != selected.size()) throw new IllegalArgumentException("未知的截图名：" + only);
        }
        next();
    }

    void next() {
        if (desktop != null) { desktop.dismiss(); desktop = null; }
        if (confirmation != null) { confirmation.dismiss(); confirmation = null; }
        if (guide != null) { guide.dismiss(); guide = null; }
        if (queue.isEmpty()) {
            System.out.println("PLUS_DISPLAY_SHOTS_PASS=" + count);
            complete = true;
            Platform.exit();
            return;
        }
        var shot = queue.removeFirst();
        var host = new StackPane();
        host.setStyle("-fx-background-color: -color-bg-default; -fx-padding: 22;");
        var scene = new Scene(host, shot.width(), shot.height());
        PulsStyles.install(scene);
        stage.setScene(scene);
        stage.setWidth(shot.width()); stage.setHeight(shot.height());
        stage.show();
        stage.requestFocus();
        // 某些弹层按已存在且布局后的窗口定位；这里先建立真实场景。
        host.applyCss(); host.layout();
        shot.populate().accept(host);
        host.applyCss(); host.layout();
        defer(100, () -> {
            if (shot.hoverChart()) {
                var marks = new ArrayList<>(host.lookupAll(".puls-chart-mark"));
                if (marks.isEmpty()) throw new AssertionError("没有数据标记");
                var mark=marks.get(2);
                var bounds = mark.localToScreen(mark.getBoundsInLocal());
                var robot = new Robot();
                robot.mouseMove(stage.getX()+2, stage.getY()+2);
                defer(75, () -> robot.mouseMove((bounds.getMinX()+bounds.getMaxX())/2,
                    (bounds.getMinY()+bounds.getMaxY())/2));
            }
            defer(shot.useDesktop() ? 390 : 80, () -> capture(shot, host));
        });
    }

    static void defer(double ms, Runnable action) {
        var timer = new PauseTransition(Duration.millis(ms));
        timer.setOnFinished(e -> {
            try { action.run(); }
            catch (Exception | AssertionError ex) { ex.printStackTrace(); Platform.exit(); System.exit(1); }
        });
        timer.play();
    }

    void capture(Shot shot, StackPane host) {
        host.applyCss(); host.layout();
        if (confirmation != null && !confirmation.isShowing()) throw new AssertionError("气泡尚未显示：" + shot.slug());
        if (guide != null && !guide.isShowing()) throw new AssertionError("引导尚未显示");
        if (shot.hoverChart() && ((PulsChart)host.getChildren().getFirst()).getCrosshairPosition() == null)
            throw new AssertionError("鼠标未激活十字线");
        WritableImage screenshot;
        if (shot.slug().equals("plus-tray-notification")) {
            var window = desktop.getWindow();
            if (window == null || !window.isShowing()) throw new AssertionError("desktop notice not shown");
            screenshot = window.getScene().snapshot(null);
        } else if (shot.useDesktop()) {
            var location = host.localToScreen(0, 0);
            screenshot = new Robot().getScreenCapture(null, location.getX(), location.getY(),
                shot.width(), shot.height(), false);
        } else {
            screenshot = host.getScene().snapshot(null);
        }
        if (screenshot.getWidth() < 160 || screenshot.getHeight() < 50) throw new AssertionError(shot.slug());
        // 禁止空白截图：检查整个组件以外至少出现可见墨迹和主题填充。
        var distinct = new HashSet<Integer>();
        for (int y=0; y<screenshot.getHeight(); y+=2)
            for (int x=0; x<screenshot.getWidth(); x+=2) distinct.add(screenshot.getPixelReader().getArgb(x,y));
        if (distinct.size() < 15) throw new AssertionError("截图无可辨认控件: " + shot.slug());
        try {
            int width = (int) screenshot.getWidth(), height = (int) screenshot.getHeight();
            var pixels = new java.awt.image.BufferedImage(width, height, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < height; y++) for (int x = 0; x < width; x++)
                pixels.setRGB(x, y, screenshot.getPixelReader().getArgb(x, y));
            var rgb = new java.awt.image.BufferedImage(pixels.getWidth(), pixels.getHeight(), java.awt.image.BufferedImage.TYPE_INT_RGB);
            var g = rgb.createGraphics();
            g.setColor(java.awt.Color.WHITE);
            g.fillRect(0, 0, rgb.getWidth(), rgb.getHeight());
            g.drawImage(pixels, 0, 0, null);
            g.dispose();
            ImageIO.write(rgb, "png", output.resolve(shot.slug()+".png").toFile());
        } catch (IOException ex) { throw new RuntimeException(ex); }
        count++;
        next();
    }

    static Label label(String s) { return new Label(s); }
    static VBox stack(Node... nodes) { var box = new VBox(14, nodes); box.setAlignment(Pos.TOP_LEFT); return box; }
    static HBox row(Node... nodes) { var box = new HBox(16, nodes); box.setAlignment(Pos.CENTER_LEFT); return box; }
    void add(String slug, String title, int width, int height, Consumer<StackPane> populate) {
        queue.add(new Shot(slug,title,width,height,populate,false,false));
    }
    void overlay(String slug, String title, int width, int height, Consumer<StackPane> populate, boolean desktop) {
        queue.add(new Shot(slug,title,width,height,populate,desktop,false));
    }
    void simple(String slug, String title, int width, int height, java.util.function.Supplier<Node> contents) {
        add(slug,title,width,height,host -> {
            var heading = label(title); heading.setStyle("-fx-font-size: 19px; -fx-font-weight: bold;");
            var node = contents.get(); var box = stack(heading,node);
            VBox.setVgrow(node, Priority.ALWAYS);
            host.getChildren().setAll(box);
        });
    }

    void prepare() {
        simple("avatar","头像 · 图像与首字回退",500,160,() -> {
            var face = new Avatar("林",56); face.setImage(art(2));
            return row(face, label("林主管"), new Avatar("仓",56),label("仓储组"));
        });
        simple("avatar-group","头像组 · 超量折叠",500,160,() -> {
            var group = new AvatarGroup(); group.getAvatars().addAll(new Avatar("甲",42),new Avatar("乙",42),
                new Avatar("丙",42),new Avatar("丁",42),new Avatar("戊",42));
            group.setMax(3); group.setOverlap(8);
            return row(group, label("轮值小组 · 5 位"));
        });
        simple("badge","徽标 · 数量、上限和圆点",560,177,() -> {
            var a = new Badge(new Button("待发货")); a.setTone(Badge.Tone.WARNING); a.setCount(12);
            var b = new Badge(new Button("待复核")); b.setMaximum(9); b.setCount(28);
            var c = new Badge(new Button("新消息")); c.setDot(true);
            return row(a,b,c);
        });
        simple("border","边框 · 线型与分隔线",530,182,() -> stack(
            new io.github.aevorineon.atlantafxpuls.controls.Border(label("待核对项目"), io.github.aevorineon.atlantafxpuls.controls.Border.Variant.DASHED),
            io.github.aevorineon.atlantafxpuls.controls.Border.rule(Orientation.HORIZONTAL,
                io.github.aevorineon.atlantafxpuls.controls.Border.Variant.SOLID,"交接记录",
                io.github.aevorineon.atlantafxpuls.controls.Border.Caption.CENTER)));
        simple("borders","边框组合 · 库存风险卡",500,155,() -> Borders.wrap(label("安全库存低于阈值"))
            .lineBorder().style(io.github.aevorineon.atlantafxpuls.controls.Border.Variant.DASHED)
            .color(AMBER).padding(15).title("库存风险").build().build());
        simple("countdown","倒计时 · 截止时间",500,165,() -> {
            Instant now = Instant.parse("2026-12-19T06:00:00Z");
            var c = new Countdown("装车截止",java.time.Clock.fixed(now,java.time.ZoneOffset.UTC));
            c.setDeadline(now.plusSeconds(819)); return c;
        });
        simple("image-crop-pane","图片裁剪 · 范围与交互",560,385,() -> {
            var c = new ImageCropPane(); c.setSource(art(0)); return c; });
        overlay("image-view-pane","图片预览",600,420,host -> {
            host.getChildren().setAll(label("商品封面预览"));
            var c = new ImageViewPane(List.of(new ImageViewPane.Item(art(0),"蓝色货柜"),
                new ImageViewPane.Item(art(1),"绿色货柜")));
            c.show(0); c.showOverlay(host);
        },false);
        overlay("message-box","确认发货",600,315,host -> {
            backdrop(host,"发货复核","点击确认前先核对库存，截图不会更改数据。");
            MessageBox.confirm(host,"确认扣减本次发货件数？","发货复核");
        },false);
        overlay("plus-tray-notification","桌面角落通知",520,200,host -> {
            backdrop(host,"桌面角落通知","JavaFX 应用侧托盘通知");
            desktop = new PlusTrayNotification(stage,"存档完成","保存了 4 份合成交接清单",PulsNotification.Tone.SUCCESS);
            desktop.setAnimation(PlusTrayNotification.Animation.FADE); desktop.showPersistent();
        },true);
        overlay("popconfirm","气泡确认",560,320,host -> {
            var anchor = new Button("移除封面");
            StackPane.setAlignment(anchor,Pos.TOP_CENTER);
            StackPane.setMargin(anchor,new Insets(28,0,0,0));
            host.getChildren().setAll(anchor); host.applyCss(); host.layout();
            confirmation = new Popconfirm("移除此商品封面？");
            confirmation.setWidth(220);
            confirmation.setPlacement(BubblePlacement.BELOW); confirmation.setOnConfirm(() -> {});
            defer(40, () -> { if (!confirmation.show(anchor)) throw new AssertionError("无法显示气泡"); });
        },true);
        overlay("bubble-placement","气泡定位实际效果",560,325,host -> {
            var anchor = new Button("归档工作记录");
            StackPane.setAlignment(anchor,Pos.BOTTOM_CENTER);
            StackPane.setMargin(anchor,new Insets(0,0,28,0));
            host.getChildren().setAll(anchor); host.applyCss(); host.layout();
            confirmation = new Popconfirm("归档选中的记录？");
            confirmation.setWidth(225);
            confirmation.setPlacement(BubblePlacement.ABOVE_END);
            defer(40, () -> { if (!confirmation.show(anchor)) throw new AssertionError("无法显示气泡"); });
        },true);
        simple("puls-chart","从数据到原生图表",630,320,() -> chart(Kind.LINE));
        simple("puls-chart-appearance","图表外观 · 标记圆角、列宽和配色",620,315,() -> {
            var chart=chart(Kind.BAR); var a=PulsChartAppearance.defaults();
            chart.setAppearance(a.withMarks(a.marks().withColumnFill(.54).withBarCorner(9)).withPalette(List.of(BLUE,GREEN)));
            return chart;
        });
        simple("puls-close-button","关闭按钮 · 组合到详情页",520,154,() -> {
            var close=PulsCloseButton.create("关闭商品详情");
            var filler=new Region(); HBox.setHgrow(filler,Priority.ALWAYS);
            var header=row(label("商品详情"),filler,close); header.setStyle("-fx-padding:12;-fx-border-color:-color-border-default;-fx-border-radius:6;"); return header;
        });
        simple("puls-config","复用设置 · 同一徽标上限",560,163,() -> {
            var cfg = PulsConfig.of(Badge.class).set(Badge::setMaximum,9);
            var a=cfg.create(Badge::new); a.setContent(new Button("拣货待办")); a.setCount(12);
            var b=cfg.create(Badge::new); b.setContent(new Button("仓库异常")); b.setCount(23); return row(a,b);
        });
        add("puls-contribution-heatmap","贡献日历 · 周列与每日色阶",660,335,host -> host.getChildren().setAll(heat()));
        simple("puls-gauge","仪表盘 · 量程与目标色带",520,330,() -> gauge());
        overlay("puls-loading","加载遮罩",540,250,host -> {
            backdrop(host, "订单列表", "正在刷新真实控件的遮罩层（模拟记录）");
            PulsLoading.show(host,PulsLoading.Options.defaults("正在读取订单…"));
        },false);
        overlay("puls-message-toast","九方向轻消息",560,250,host -> {
            var a=new Button("保存");
            host.getChildren().setAll(a); host.applyCss(); host.layout();
            PulsMessageToast.show(a,"已保存设置",PulsMessageToast.Tone.SUCCESS,
                PulsMessageToast.Position.TOP_CENTER,Duration.seconds(3));
            PulsMessageToast.show(a,"2 条记录待复核",PulsMessageToast.Tone.INFO,
                PulsMessageToast.Position.BOTTOM_RIGHT,Duration.seconds(3));
        },true);
        overlay("puls-notification","应用内通知",560,264,host -> {
            backdrop(host,"订单工作区","本窗通知 · 下方为模拟数据");
            PulsNotification.install(host).show(new PulsNotification.Options("更新完成","已重新读取本地工作区",
                PulsNotification.Tone.SUCCESS,PulsNotification.Position.TOP_RIGHT,Duration.ZERO));
        },false);
        simple("puls-scroll-bars","滚动策略 · 同窗三种显示方式",655,289,() -> {
            var results = new HBox(12);
            var modes = List.of(PulsScrollBars.Visibility.ALWAYS,PulsScrollBars.Visibility.HOVER_OR_FOCUS,
                PulsScrollBars.Visibility.HIDDEN);
            var labels = List.of("常显","悬停或焦点","隐藏但可滚动");
            for (int i=0;i<3;i++) {
                var list=new ListView<String>(); for(int j=1;j<=18;j++) list.getItems().add("订单 #" + String.format("%03d",j));
                PulsScrollBars.setLocal(list,new PulsScrollBars.Options(modes.get(i),PulsScrollBars.Style.MINIMAL));
                list.setPrefSize(175,170); results.getChildren().add(stack(label(labels.get(i)),list));
            }
            return results;
        });
        simple("puls-statistic-card","增强统计卡 · 趋势与目标",620,260,() -> {
            var a=new PulsStatisticCard("拣货完成",76); a.setUnit("单"); a.setPreviousValue(61.0);
            a.setTargetValue(100.0); a.getTrend().setAll(17.0,37.0,54.0,76.0);
            var b=new PulsStatisticCard("破损率",1.7); b.setUnit("%"); b.setPreviousValue(2.5); b.setHigherIsBetter(false);
            a.setPrefWidth(240); b.setPrefWidth(240); return row(a,b);
        });
        simple("puls-styles","同一场景 · JavaFX、AtlantaFX 与 PLUS",570,180,() -> {
            var badge = new Badge(new Button("PLUS 待办")); badge.setCount(5);
            return row(new Button("原生按钮"),new atlantafx.base.controls.ToggleSwitch("原版控件"),badge);
        });
        simple("statistic","基础统计 · 数值与单位",500,175,() -> {
            var a=new Statistic("可售库存",12500); a.setPrecision(0); a.setGroupSeparator(",");
            return a;
        });
        simple("steps","步骤条 · 当前发货",600,180,() -> {
            var a=new Steps(Orientation.HORIZONTAL,List.of(new Steps.Step("确认","核对库存"),
                 new Steps.Step("发货","登记出库"),new Steps.Step("完成","当前待结单")));
            a.setProgress(1,false); return a;
        });
        simple("system-tray-notifications","系统托盘适配 · 当前环境探测",610,200,() -> {
            boolean supported = SystemTrayNotifications.isSupported();
            var result = new Badge(label("AWT SystemTray 能力检查"));
            result.setText(supported ? "SUPPORTED" : "UNSUPPORTED");
            result.setTone(supported ? Badge.Tone.SUCCESS : Badge.Tone.WARNING);
            return stack(row(result),label(supported ? "实际系统样式应在管理员启用通知后另验。":
                "当前 Linux Xorg 图形会话无系统托盘；应用可退回窗内 PulsNotification。"));
        });
        simple("timeline","时间线 · 最近履约",540,232,() -> {
            var t=new Timeline(); t.getEntries().addAll(new Timeline.Entry("09:10","订单已确认",Badge.Tone.SUCCESS),
                new Timeline.Entry("09:30","库存已预留",Badge.Tone.SUCCESS),
                new Timeline.Entry("11:00","待出库复核",Badge.Tone.WARNING)); return t;
        });
        overlay("tour","界面引导",660,415,host -> {
            var anchor=new Button("个人设置");
            var content=stack(label("工作台"),anchor,new Button("订单管理"));
            content.setAlignment(Pos.TOP_CENTER);
            content.setPadding(new Insets(35,0,0,0));
            host.getChildren().setAll(content); host.applyCss(); host.layout();
            guide=new Tour(List.of(new Tour.Stop(anchor,"个人设置","先检查通知与主题")));
            guide.setPlacement(BubblePlacement.BELOW);
            defer(40, () -> { if (!guide.start()) throw new AssertionError("无法显示引导"); });
        },true);

        queue.add(new Shot("chart-crosshair","十字线与分段配色",620,330,host->{
            var c=chart(Kind.LINE); c.setTitle("出货速度 · 逐段配色与最近点");
            c.setCrosshairOptions(CrosshairOptions.defaults());
            c.setSegmentPaintResolver(seg -> seg.to().value()>=seg.from().value() ? GREEN : AMBER);
            host.getChildren().setAll(c);
        },true,true));
        for(var k:Kind.values()) {
            String suffix=k.name().toLowerCase(Locale.ROOT).replace('_','-');
            add("kind-"+suffix,k.name(),490,275,host->host.getChildren().setAll(chart(k)));
        }
    }

    static void backdrop(StackPane host,String heading,String caption) {
        var t=label(heading); t.setStyle("-fx-font-size:22;-fx-font-weight:bold;");
        var box=stack(t,label(caption),new Button("查看台账"));
        box.setAlignment(Pos.TOP_LEFT); host.getChildren().setAll(box);
    }

    static Image art(int t) {
        var c=new Canvas(420,240); var g=c.getGraphicsContext2D();
        g.setFill(Color.web(t==1?"#e2f1e7":"#e0eeff")); g.fillRect(0,0,420,240);
        Color accent=t==1?GREEN:BLUE;
        g.setFill(accent); g.fillRoundRect(52,55,316,122,16,16);
        g.setFill(accent.brighter()); g.fillRoundRect(52,59,316,30,12,12);
        g.setStroke(Color.WHITE.deriveColor(0,1,1,.42)); g.setLineWidth(3);
        for(int x=83;x<346;x+=37) g.strokeLine(x,102,x,151);
        g.setFill(Color.WHITE); g.fillRoundRect(112,110,89,34,8,8);
        g.setFill(accent); g.fillText(t==1?"BOX • 002":"BOX • 001",126,131);
        g.setFill(accent.darker()); g.fillOval(87,168,39,36); g.fillOval(293,168,39,36);
        return c.snapshot(null,null);
    }

    static PulsContributionHeatmap heat() {
        var start=LocalDate.of(2026,1,1); var heat=new PulsContributionHeatmap(start,start.plusDays(181));
        heat.setLocale(Locale.SIMPLIFIED_CHINESE); heat.setFirstDayOfWeek(DayOfWeek.MONDAY);
        var data=new LinkedHashMap<LocalDate,Integer>(); var random=new Random(67);
        for(int i=0;i<=181;i++) if(i%7<5||i%11==0) data.put(start.plusDays(i), random.nextInt(13));
        heat.setValues(data); heat.setTitle("182 天活动色阶"); heat.setSubtitle("合成每日记录 · 随机种子固定");
        heat.setCellSize(13); heat.setCellGap(3); return heat;
    }

    static PulsGauge gauge() {
        var g=new PulsGauge(0,100,72); g.setTitle("拣货完成率"); g.setUnit("%");
        g.setSubtitle("绿色为目标区间"); g.setMajorTickCount(6); g.setMinorTickCount(3);
        g.getBands().setAll(new PulsGauge.Band(0,45,Color.web("#c78041"),"低位"),
            new PulsGauge.Band(70,100,Color.web("#4a9c73"),"目标"));
        return g;
    }

    static Datum d(String n,double v) { return new Datum(n,v); }
    static List<Datum> week(double a,double b,double c,double d,double e) {
        return List.of(d("周一",a),d("周二",b),d("周三",c),d("周四",d),d("周五",e));
    }
    static PulsChart chart(Kind k) {
        var c=new PulsChart(k);
        c.setTitle(switch(k) {
            case LINE->"折线图"; case AREA->"面积图"; case BAR->"柱状图"; case HORIZONTAL_BAR->"条形图";
            case STACKED_BAR->"堆叠柱状图"; case PIE->"饼图"; case DONUT->"环形图"; case SCATTER->"散点图";
            case BUBBLE->"气泡图"; case RADAR->"雷达图"; case HEATMAP->"矩阵热力图"; case TREEMAP->"矩形树图";
            case FUNNEL->"漏斗图"; case SANKEY->"桑基图"; case GAUGE->"仪表盘"; case WATERFALL->"瀑布图";
            case BOX_PLOT->"箱线图"; case HISTOGRAM->"直方图"; case LOLLIPOP->"棒棒糖图"; 
            case RANGE_BAND->"区间带"; case BULLET->"子弹图"; case CANDLESTICK->"蜡烛图"; case DUMBBELL->"哑铃图";
            case PARETO->"帕累托图"; case STACKED_AREA->"堆叠面积图"; case RADIAL_BAR->"径向条形图"; case WAFFLE->"华夫格";
        });
        c.setSubtitle("JavaFX 实窗 · 合成数据");
        c.setMinSize(0,0); c.setTarget(100);
        List<Datum> base=week(24,42,35,62,55), second=null;
        switch(k){
            case LINE,AREA,BAR,STACKED_BAR,STACKED_AREA -> second=week(17,21,29,34,43);
            case HORIZONTAL_BAR,PIE,DONUT,TREEMAP,LOLLIPOP,PARETO,WAFFLE,RADIAL_BAR ->
                base=List.of(d("零售",46),d("直营",25),d("批发",17),d("预订",12));
            case SCATTER -> {base=List.of(Datum.xy("样本 A",2,11),Datum.xy("样本 B",6,20),Datum.xy("样本 C",8,13),Datum.xy("样本 D",13,34));
                second=List.of(Datum.xy("样本 E",3,28),Datum.xy("样本 F",9,17),Datum.xy("样本 G",12,24));}
            case BUBBLE -> base=List.of(Datum.bubble("样本 A",2,12,3),Datum.bubble("样本 B",6,24,18),
                Datum.bubble("样本 C",9,11,8),Datum.bubble("样本 D",14,31,30));
            case RADAR -> {base=List.of(d("稳定",74),d("效率",84),d("识别",62),d("吞吐",88),d("时效",77));
                second=List.of(d("稳定",62),d("效率",68),d("识别",81),d("吞吐",69),d("时效",58));}
            case HEATMAP -> second=week(71,24,52,39,13);
            case FUNNEL -> base=List.of(d("浏览",100),d("咨询",76),d("下单",45),d("确认",31));
            case SANKEY -> {base=List.of(d("仓库 A",24),d("仓库 B",16));second=List.of(d("仓库 A",12),d("仓库 C",33));}
            case GAUGE -> {base=List.of(d("完成率",72));c.setGaugeConfigurator(g -> {
                g.setUnit("%"); g.getBands().setAll(new PulsGauge.Band(68,100,GREEN));});}
            case WATERFALL -> base=List.of(d("期初",85),d("到货",32),d("出库",-18),d("盘差",-9));
            case BOX_PLOT -> base=List.of(Datum.box("东区",5,14,21,27,37),Datum.box("西区",9,22,28,33,43),Datum.box("北区",6,12,20,33,39));
            case HISTOGRAM -> base=List.of(Datum.range("0-5",0,5,8),Datum.range("5-10",5,10,17),Datum.range("10-15",10,15,12),Datum.range("15-25",15,25,5));
            case RANGE_BAND -> base=List.of(Datum.range("一月",12,35),Datum.range("二月",24,48),Datum.range("三月",20,42),Datum.range("四月",33,55));
            case BULLET -> base=List.of(Datum.bullet("拣货",78,85),Datum.bullet("包裹",44,60),Datum.bullet("出库",53,49));
            case CANDLESTICK -> base=List.of(Datum.candle("一月",28,37,20,33),Datum.candle("二月",42,45,27,31),Datum.candle("三月",18,40,11,29),Datum.candle("四月",36,49,30,44));
            case DUMBBELL -> base=List.of(Datum.pair("华东",34,57),Datum.pair("华北",68,49),Datum.pair("华南",25,53));
            default -> {}
        }
        c.getSeries().setAll(new Series(k==Kind.HEATMAP?"早班":k==Kind.SANKEY?"直营":"本期",base));
        if(second!=null)c.getSeries().add(new Series(k==Kind.HEATMAP?"晚班":k==Kind.SANKEY?"批发":"对照",second));
        return c;
    }

    @Override public void stop() { if (!complete) throw new AssertionError("capture stopped after " + count); }
}
