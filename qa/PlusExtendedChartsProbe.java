/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.CupertinoDark;
import atlantafx.base.theme.CupertinoLight;
import atlantafx.base.theme.Dracula;
import atlantafx.base.theme.NordDark;
import atlantafx.base.theme.NordLight;
import atlantafx.base.theme.ScaffoldThemes;
import atlantafx.base.theme.Theme;
import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import io.github.aevorineon.atlantafxplus.controls.PlusChart;
import io.github.aevorineon.atlantafxplus.controls.PlusChart.Datum;
import io.github.aevorineon.atlantafxplus.controls.PlusChart.Kind;
import io.github.aevorineon.atlantafxplus.controls.PlusChart.Series;
import java.util.EnumMap;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.robot.Robot;
import javafx.scene.shape.Arc;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;
import javafx.stage.Stage;
import javafx.util.Duration;

/** 10 类扩展图在 13 套主题下实际渲染，测量语义几何、CSV 和真实键盘选择。 */
public final class PlusExtendedChartsProbe extends Application {
    private static void check(boolean b,String what) { if (!b) throw new AssertionError(what); }
    @Override public void start(Stage stage) {
        try {
            var datasets = new EnumMap<Kind,List<Series>>(Kind.class);
            datasets.put(Kind.HISTOGRAM,List.of(new Series("区间",List.of(Datum.range("0–2",0,2,7), Datum.range("2–8",2,8,12)))));
            datasets.put(Kind.LOLLIPOP,List.of(new Series("净值",List.of(new Datum("甲",10),new Datum("乙",-8)))));
            datasets.put(Kind.RANGE_BAND,List.of(new Series("范围",List.of(Datum.range("前",1,16),Datum.range("后",4,28)))));
            datasets.put(Kind.BULLET,List.of(new Series("目标",List.of(Datum.bullet("发货",23,37),Datum.bullet("回款",44,40)))));
            datasets.put(Kind.CANDLESTICK,List.of(new Series("区间",List.of(Datum.candle("甲",20,32,10,27),Datum.candle("乙",28,36,17,19)))));
            datasets.put(Kind.DUMBBELL,List.of(new Series("对比",List.of(Datum.pair("甲",3,9),Datum.pair("乙",14,7)))));
            datasets.put(Kind.PARETO,List.of(new Series("损失",List.of(new Datum("乙",4),new Datum("甲",9),new Datum("丙",2)))));
            datasets.put(Kind.STACKED_AREA,List.of(
                new Series("甲",List.of(new Datum("一",10),new Datum("二",-4),new Datum("三",9))),
                new Series("乙",List.of(new Datum("一",6),new Datum("二",3),new Datum("三",7)))));
            datasets.put(Kind.RADIAL_BAR,List.of(new Series("指标",List.of(new Datum("甲",35),new Datum("乙",70)))));
            datasets.put(Kind.WAFFLE,List.of(new Series("渠道",List.of(new Datum("甲",3),new Datum("乙",2)))));
            check(datasets.size()==10,"图种数量");
            setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
            var chart = new PlusChart();
            chart.setTitle("扩展图表原生验收");
            chart.setXAxisLabel("维度");
            chart.setYAxisLabel("数值");
            chart.setValueLabelsVisible(true);
            var root = new StackPane(chart);
            stage.setScene(new Scene(root, 465, 380)); stage.show();
            var themes=new java.util.ArrayList<Theme>(List.of(new PrimerLight(),new PrimerDark(),
                new NordLight(),new NordDark(),new CupertinoLight(),new CupertinoDark(),new Dracula()));
            themes.addAll(ScaffoldThemes.all());
            for(var theme:themes) {
                setUserAgentStylesheet(theme.getUserAgentStylesheet());
                for(var entry:datasets.entrySet()) {
                    chart.setKind(entry.getKey()); chart.getSeries().setAll(entry.getValue());
                    root.applyCss();root.layout();root.applyCss();
                    var marks=chart.lookupAll(".plus-chart-mark");
                    check(marks.size()>=2,entry.getKey()+" 需要可聚焦的有效数据项");
                    for(var node:marks)check(node.isFocusTraversable()&&node.getAccessibleText()!=null
                        &&node.getBoundsInParent().getWidth()>0&&Double.isFinite(node.getBoundsInParent().getMinX()),
                        entry.getKey()+" 原生几何、文本或键盘");
                    switch(entry.getKey()) {
                        case HISTOGRAM -> {
                            var widths=chart.lookupAll(".plus-histogram-bin").stream().map(n->((Rectangle)n).getWidth()).sorted().toList();
                            check(widths.getLast()>widths.getFirst()*2.6,"区间宽度不能画成等距分类柱");
                        }
                        case PARETO -> {
                            var bars=chart.lookupAll(".plus-pareto-bar").stream().map(n->(Rectangle)n)
                                .sorted(java.util.Comparator.comparingDouble(Rectangle::getX)).toList();
                            check(bars.getFirst().getHeight()>bars.getLast().getHeight()&&chart.lookupAll(".plus-pareto-curve").size()==2,
                                "Pareto 排序和累计应同时显示");
                        }
                        case RANGE_BAND -> check(chart.lookup(".plus-range-band")!=null&&chart.lookupAll(".plus-range-mark").size()==2,"区间带");
                        case CANDLESTICK -> {
                            var rise=(Shape)chart.lookup(".plus-candle-up-fill");
                            var fall=(Shape)chart.lookup(".plus-candle-down-fill");
                            check(rise!=null&&fall!=null&&!rise.getFill().equals(fall.getFill()),"蜡烛涨跌色");
                            check(chart.toCsv().contains("low,high,target,open,close,before,after"),"CSV 未保留专用维度");
                        }
                        case DUMBBELL -> check(chart.lookupAll(".plus-dumbbell-link").size()==2,"比较线两向均显示");
                        case STACKED_AREA -> check(chart.lookupAll(".plus-stacked-area-band").size()>=4,"堆叠面积跨正负");
                        case RADIAL_BAR -> {
                            var lengths=chart.lookupAll(".plus-radial-value").stream().map(v->((Arc)v).getLength()).sorted().toList();
                            check(Math.abs(lengths.getLast()/lengths.getFirst()-2)<.001,"径向棒长度按数值");
                        }
                        case WAFFLE -> {
                            var sizes=chart.lookupAll(".plus-waffle-shares").stream()
                                .map(v->((javafx.scene.shape.Path)v).getElements().size()/5).sorted().toList();
                            check(sizes.equals(List.of(40,60)),"华夫格按最大余数分配 100 格");
                        }
                        default -> { }
                    }
                }
            }
            chart.setKind(Kind.CANDLESTICK); chart.getSeries().setAll(datasets.get(Kind.CANDLESTICK));
            chart.setExtendedOptions(new PlusChart.ExtendedOptions(.5,.3,2,5,2,.58,20,280,8,10,
                Color.BLUE,Color.ORANGE,Color.GRAY,Color.PURPLE));
            root.applyCss();root.layout();root.applyCss();
            check(Color.BLUE.equals(((Shape)chart.lookup(".plus-candle-up-fill")).getFill()),"自定义蜡烛色");
            boolean invalid=false;
            try {Datum.candle("无效",23,11,0,12);} catch(IllegalArgumentException e) {invalid=true;}
            check(invalid,"拒绝不一致的价位");
            stage.requestFocus();
            var delay=new PauseTransition(Duration.millis(270));
            delay.setOnFinished(e -> {
                try {
                    var target=chart.lookup(".plus-candle-up-fill");
                    target.requestFocus();
                    new Robot().keyType(KeyCode.ENTER);
                    var verify=new PauseTransition(Duration.millis(270));
                    verify.setOnFinished(ignored -> {
                        try {
                            check(chart.getSelection()!=null && chart.getSelection().datum().value()==27,"蜡烛 Enter");
                            System.out.println("PLUS_EXTENDED_CHARTS_PASS: 10 native kinds across 13 themes, dedicated geometry semantics, custom paints, CSV, physical Enter");
                            stage.close();
                        } catch(Throwable t) { fail(t); }
                    });
                    verify.play();
                } catch(Throwable t) {fail(t);}
            });
            delay.play();
        } catch(Throwable t) {fail(t);}
    }
    private static void fail(Throwable t) {t.printStackTrace();System.exit(1);}
    public static void main(String[] args){launch(args);}
}
