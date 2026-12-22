package io.github.aevorineon.atlantafxplus.samples;

import io.github.aevorineon.atlantafxplus.controls.Avatar;
import io.github.aevorineon.atlantafxplus.controls.AvatarGroup;
import io.github.aevorineon.atlantafxplus.controls.Badge;
import io.github.aevorineon.atlantafxplus.controls.Countdown;
import io.github.aevorineon.atlantafxplus.controls.Statistic;
import io.github.aevorineon.atlantafxplus.controls.Timeline;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;

/** 对照 Element Plus 2.14.9 的数据展示示例；示例图片均在本地生成。 */
public final class DataDocExamples {
    private DataDocExamples() {}

    public static List<PlusExample> examples(String id) {
        return switch(id) {
            case "avatar" -> List.of(
                caseOf("basic","基础用法","圆形、方形分别对比不同尺寸。",DataDocExamples::avatarBasic,1),
                caseOf("types","展示类型","头像可以显示图像、图标或字符。",DataDocExamples::avatarTypes,2),
                caseOf("fallback","加载失败回退","用损坏的本地字节演示错误事件，不访问网络。",DataDocExamples::avatarFallback,3),
                caseOf("fit-container","图像适配","同时显示五种容器适配方式。",DataDocExamples::avatarFit,4),
                caseOf("avatar-group","头像组","堆叠头像并按上限显示剩余人数。",DataDocExamples::avatarGroup,5));
            case "badge" -> List.of(
                caseOf("basic","基础用法","计数、语义颜色、自定义颜色与内容。",DataDocExamples::badgeBasic,6),
                caseOf("max-value","最大值","数值超过上限显示加号；文字不截断。",DataDocExamples::badgeMax,7),
                caseOf("customizations","自定义内容","文字、图形槽、显隐与零值设置。",DataDocExamples::badgeCustom,8),
                caseOf("red-dot","圆点提醒","圆点不拦截下方按钮点击。",DataDocExamples::badgeDot,9),
                caseOf("offset","偏移","调整横纵偏移，观察锚点不变。",DataDocExamples::badgeOffset,10));
            case "timeline" -> List.of(
                caseOf("basic","基础用法","每项显示时间与内容。",DataDocExamples::timelineBasic,11),
                caseOf("mode","排列模式","起始侧、结束侧、交替排列可即时切换。",DataDocExamples::timelineMode,12),
                caseOf("custom-node","自定义标记","替换图形、大小、颜色或空心样式。",DataDocExamples::timelineDot,13),
                caseOf("custom-timestamp","自定义时间戳","可置顶、置底或隐藏时间。",DataDocExamples::timelineTime,14),
                caseOf("centered","垂直居中","较长条目下可将标记对齐至内容中心。",DataDocExamples::timelineCentered,15),
                caseOf("reverse","倒序显示","切换展示顺序不重建条目的输入节点。",DataDocExamples::timelineReverse,16));
            case "statistic" -> List.of(
                caseOf("basic","基础用法","统计数值保留 Number 精度，标题和图形可组合。",DataDocExamples::statisticBasic,17),
                caseOf("countdown","倒计时","基于绝对截止时间，支持格式、重置和结束回调。",DataDocExamples::statisticCountdown,18),
                caseOf("card-usage","数据卡片","用原生组件组合统计卡片与趋势信息。",DataDocExamples::statisticCards,19));
            default -> List.of();
        };
    }

    private static PlusExample caseOf(String id,String title,String info,Supplier<Node> content,int snippet) {
        return new PlusExample(id,title,info,content,DataDocExamples.class,snippet);
    }

    //snippet_1:start
    private static Node avatarBasic() {
        var samples=new VBox(12);
        for (Avatar.Shape shape:Avatar.Shape.values()) {
            var avatars=row();
            for (int size:List.of(56,46,36,26)) {
                var avatar=new Avatar("",size);
                avatar.setAvatarShape(shape);
                avatar.setImage(picture());
                avatars.getChildren().add(avatar);
            }
            samples.getChildren().addAll(new Label(shape==Avatar.Shape.CIRCLE?"圆形":"方形"),avatars);
        }
        return samples;
    }
    //snippet_1:end

    //snippet_2:start
    private static Node avatarTypes() {
        var image=new Avatar();
        image.setImage(picture());
        var icon=new Avatar();
        icon.setPlaceholder(new Label("♙"));
        return row(image,icon,new Avatar("用户"));
    }
    //snippet_2:end

    //snippet_3:start
    private static Node avatarFallback() {
        var avatar=new Avatar("旧",60);
        avatar.setPlaceholder(new Label("默认"));
        var state=new Label("正常图像");
        avatar.setImage(picture());
        var retry=new Button("模拟损坏图片");
        avatar.setOnImageError(e->state.setText("已收到失败事件，显示占位"));
        retry.setOnAction(e->avatar.setImage(new Image(new ByteArrayInputStream(new byte[]{9,5,0}))));
        return row(avatar,retry,state);
    }
    //snippet_3:end

    //snippet_4:start
    private static Node avatarFit() {
        var samples=row();
        for (Avatar.Fit fit:Avatar.Fit.values()) {
            var avatar=new Avatar("",68);
            avatar.setAvatarShape(Avatar.Shape.SQUARE);
            avatar.setImage(picture());
            avatar.setImageFit(fit);
            var cell=new VBox(5,avatar,new Label(switch(fit) {
                case FILL -> "填满"; case CONTAIN -> "等比容纳"; case COVER -> "居中裁切";
                case NONE -> "原始尺寸"; case SCALE_DOWN -> "仅缩小";
            }));
            cell.setAlignment(Pos.CENTER);
            samples.getChildren().add(cell);
        }
        return samples;
    }
    //snippet_4:end

    //snippet_5:start
    private static Node avatarGroup() {
        var group=new AvatarGroup();
        group.setOverlap(13);
        group.getAvatars().setAll(new Avatar("陈"),new Avatar("周"),new Avatar("王"),new Avatar("李"),new Avatar("吴"));
        var limit=new Spinner<Integer>(1,5,3);
        group.maxProperty().bind(limit.valueProperty());
        return new VBox(12,group,row(new Label("显示上限"),limit));
    }
    //snippet_5:end

    //snippet_6:start
    private static Node badgeBasic() {
        var comments=new Badge(new Button("评论")); comments.setCount(12);
        var replies=new Badge(new Button("回复")); replies.setCount(3);
        var accent=new Badge(new Button("任务")); accent.setCount(1); accent.setTone(Badge.Tone.ACCENT);
        var accent2=new Badge(new Button("待重试")); accent2.setCount(2); accent2.setBadgeColor(Color.DARKGREEN);
        var custom=new Badge(new Button("收件箱")); custom.setBadgeGraphic(new Label("●"));
        return row(comments,replies,accent,accent2,custom);
    }
    //snippet_6:end

    //snippet_7:start
    private static Node badgeMax() {
        var low=new Badge(new Button("评论")); low.setCount(200); low.setMaximum(99);
        var high=new Badge(new Button("回复")); high.setCount(108); high.setMaximum(10);
        var raw=new Badge(new Button("文字")); raw.setText("108"); raw.setMaximum(10);
        return row(low,high,raw);
    }
    //snippet_7:end

    //snippet_8:start
    private static Node badgeCustom() {
        var custom=new Badge(new Button("待处理")); custom.setText("新"); custom.setTone(Badge.Tone.SUCCESS);
        var sale=new Badge(new Button("审核")); sale.setBadgeGraphic(new Label("特别"));
        sale.setBadgeStyle("-fx-padding: .12em .7em;");
        var hide=new CheckBox("隐藏"); custom.hiddenProperty().bind(hide.selectedProperty());
        var zero=new Badge(new Button("收件箱")); zero.setCount(0);
        var showZero=new CheckBox("显示 0"); zero.showZeroProperty().bind(showZero.selectedProperty());
        return new VBox(12,row(custom,sale,zero),row(hide,showZero));
    }
    //snippet_8:end

    //snippet_9:start
    private static Node badgeDot() {
        var button=new Button("消息");
        var badge=new Badge(button);
        badge.setDot(true);
        var status=new Label("还有新消息");
        button.setOnAction(e->{badge.setDot(false); status.setText("已读");});
        return row(badge,status);
    }
    //snippet_9:end

    //snippet_10:start
    private static Node badgeOffset() {
        var badge=new Badge(new Button("调节标记偏移"));
        badge.setCount(12);
        var x=new Slider(-20,28,8);
        var y=new Slider(-14,22,4);
        badge.offsetXProperty().bind(x.valueProperty());
        badge.offsetYProperty().bind(y.valueProperty());
        return new VBox(18,row(badge),row(new Label("横向"),x,new Label("纵向"),y));
    }
    //snippet_10:end

    //snippet_11:start
    private static Node timelineBasic() {
        return timeline(new Timeline.Entry("2018-04-15","活动开始",Badge.Tone.ACCENT).withTimestampPlacement(Timeline.TimestampPlacement.BOTTOM),
            new Timeline.Entry("2018-04-13","审核通过",Badge.Tone.SUCCESS).withTimestampPlacement(Timeline.TimestampPlacement.BOTTOM),
            new Timeline.Entry("2018-04-11","资料准备完毕",Badge.Tone.NEUTRAL).withTimestampPlacement(Timeline.TimestampPlacement.BOTTOM));
    }
    //snippet_11:end

    //snippet_12:start
    private static Node timelineMode() {
        var path=standardTimeline();
        var modes=new ComboBox<Timeline.Mode>();
        modes.getItems().setAll(Timeline.Mode.values()); modes.setValue(Timeline.Mode.START);
        modes.setConverter(new javafx.util.StringConverter<>() {
            public String toString(Timeline.Mode m) { return m==null?"":switch(m){case START->"起始侧"; case END->"结束侧"; case ALTERNATE->"交替";}; }
            public Timeline.Mode fromString(String s) { return null; }
        });
        path.modeProperty().bind(modes.valueProperty());
        return new VBox(10,row(new Label("排列模式"),modes),path);
    }
    //snippet_12:end

    //snippet_13:start
    private static Node timelineDot() {
        return timeline(
            new Timeline.Entry("09:25",new Label("自定义图标"),Badge.Tone.ACCENT,new Label("◆")),
            new Timeline.Entry("10:10","自定义颜色",Badge.Tone.NEUTRAL).withDot(false,Color.DARKGREEN,10),
            new Timeline.Entry("11:40","自定义大小",Badge.Tone.SUCCESS).withDot(false,null,18),
            new Timeline.Entry("12:20","空心标记",Badge.Tone.WARNING).withDot(true,Color.DARKORANGE,14),
            new Timeline.Entry("13:10","默认标记",Badge.Tone.ACCENT));
    }
    //snippet_13:end

    //snippet_14:start
    private static Node timelineTime() {
        return timeline(
            new Timeline.Entry("2018-04-12","上方显示时间",Badge.Tone.ACCENT),
            new Timeline.Entry("2018-04-13","下方显示时间",Badge.Tone.SUCCESS).withTimestampPlacement(Timeline.TimestampPlacement.BOTTOM),
            new Timeline.Entry("2018-04-14","隐藏时间",Badge.Tone.NEUTRAL).withTimestampPlacement(Timeline.TimestampPlacement.HIDDEN));
    }
    //snippet_14:end

    //snippet_15:start
    private static Node timelineCentered() {
        var detail=new VBox(6,new Label("设计评审"),new Label("使用可编辑的 JavaFX 节点作为正文"),new TextField("在这里更新结论"));
        return timeline(new Timeline.Entry("10:25",detail,Badge.Tone.ACCENT).withCentered(true),
            new Timeline.Entry("16:50","评审结束",Badge.Tone.SUCCESS));
    }
    //snippet_15:end

    //snippet_16:start
    private static Node timelineReverse() {
        var input=new TextField("倒序后保留这行文字");
        var path=timeline(new Timeline.Entry("09:00","准备",Badge.Tone.NEUTRAL),
            new Timeline.Entry("11:10",input,Badge.Tone.ACCENT),new Timeline.Entry("18:00","完成",Badge.Tone.SUCCESS));
        var reverse=new CheckBox("倒序");
        path.reverseProperty().bind(reverse.selectedProperty());
        return new VBox(12,reverse,path);
    }
    //snippet_16:end

    //snippet_17:start
    private static Node statisticBasic() {
        var users=new Statistic("日活跃用户",268500);
        var ratio=new Statistic("用户比例",138); ratio.setSuffix(" / 100");
        ratio.setTitleGraphic(new Label("用户比例 ⓘ"));
        var total=new Statistic("交易总量",new BigDecimal("12345.678")); total.setPrefix("¥ "); total.setPrecision(2);
        var feedback=new Statistic("反馈次数",562); feedback.setPrefixGraphic(new Label("✉"));
        return row(users,ratio,total,feedback);
    }
    //snippet_17:end

    //snippet_18:start
    private static Node statisticCountdown() {
        var sale=new Countdown("开放申领");
        sale.setDeadline(Instant.now().plusSeconds(25));
        var vip=new Countdown("剩余体验时长");
        vip.setFormat("HH:mm:ss[ 剩余]");
        vip.setDeadline(Instant.now().plusSeconds(45));
        var message=new Label("计时基于绝对截止时间");
        vip.setOnFinished(()->message.setText("体验结束"));
        var reset=new Button("重置");
        reset.setOnAction(e->{vip.setDeadline(Instant.now().plusSeconds(45)); message.setText("已重置");});
        var next=new Countdown("距离下一个整日");
        next.setFormat("DD[ 天 ]HH:mm:ss");
        next.setDeadline(java.time.LocalDate.now().plusDays(1).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant());
        return new VBox(10,row(sale,vip,next),row(reset,message));
    }
    //snippet_18:end

    //snippet_19:start
    private static Node statisticCards() {
        var active=new Statistic("日活跃用户",268500);
        var month=new Statistic("月活跃用户",783250);
        var totals=new Statistic("当日订单",1257);
        return row(card(active,"较昨日  ↑ 12%","success"),
            card(month,"较上月  ↓ 3.2%","danger"),card(totals,"较昨日  ↑ 16%","success"));
    }
    //snippet_19:end

    private static Node card(Statistic metric,String text,String tone) {
        metric.getStyleClass().add("plus-statistic-card");
        var note=new Label(text); note.getStyleClass().add("text-"+tone);
        return new VBox(8,metric,note);
    }
    private static Timeline timeline(Timeline.Entry... data) {
        var view=new Timeline(); view.getEntries().setAll(data); return view;
    }
    private static Timeline standardTimeline() {
        return timeline(new Timeline.Entry("09:00","活动开始",Badge.Tone.ACCENT),
            new Timeline.Entry("10:10","确认申请",Badge.Tone.WARNING),new Timeline.Entry("17:20","处理完成",Badge.Tone.SUCCESS));
    }
    private static FlowPane row(Node... items) {
        var pane=new FlowPane(24,14,items); pane.setAlignment(Pos.CENTER_LEFT); return pane;
    }
    private static WritableImage picture() {
        var image=new WritableImage(97,58);
        var writer=image.getPixelWriter();
        for (int y=0;y<58;y++) for(int x=0;x<97;x++) {
            boolean disk=Math.hypot(x-54,y-27)<15;
            writer.setColor(x,y,disk?Color.web("#ffe2a8"):Color.hsb(167+x*.7+y,.42,.65+x*.002));
        }
        return image;
    }
}
