/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.PrimerDark;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart;
import io.github.aevorineon.atlantafxpuls.controls.PulsContributionHeatmap;
import io.github.aevorineon.atlantafxpuls.controls.PulsGauge;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.robot.Robot;
import javafx.scene.shape.Arc;
import javafx.stage.Stage;

/** 检查真实窗口中的仪表几何、主题切换和日期格键鼠操作。 */
public final class PulsGaugeCalendarProbe {
    private static Stage stage;
    private static PulsContributionHeatmap cal;
    private static PulsGauge gauge;
    private static PulsChart oldGauge;
    private static Robot robot;
    private static final LocalDate START=LocalDate.of(2024,2,26);
    private static final LocalDate END=LocalDate.of(2025,2,25);

    public static void main(String[] args)throws Exception {
        var ready=new CountDownLatch(1); Platform.startup(ready::countDown);
        if(!ready.await(15,TimeUnit.SECONDS)) throw new AssertionError("FX 启动超时");
        try {
            fx(()->{
                stage=new Stage();
                cal=new PulsContributionHeatmap(START,END); cal.setId("real-calendar");
                cal.setTitle("提交日历"); cal.setFirstDayOfWeek(DayOfWeek.MONDAY);
                cal.setLocale(Locale.SIMPLIFIED_CHINESE);
                cal.setValues(Map.of(START,2,START.plusDays(1),3,START.plusDays(3),12,START.plusDays(4),13));
                gauge=new PulsGauge(0,100,69); gauge.setId("standalone-gauge");
                gauge.setTitle("履约率"); gauge.setUnit("%");
                gauge.setValuePaint(Color.HOTPINK); gauge.setNeedlePaint(Color.CORNFLOWERBLUE);
                gauge.getBands().setAll(new PulsGauge.Band(0,60,Color.DARKORANGE,"待改善"),
                    new PulsGauge.Band(60,100,Color.SEAGREEN,"正常"));
                oldGauge=new PulsChart(PulsChart.Kind.GAUGE);
                oldGauge.setTitle("兼容单系列");
                oldGauge.getSeries().add(new PulsChart.Series("统计",List.of(new PulsChart.Datum("件",66))));
                oldGauge.setGaugeConfigurator(g->g.setSweepAngle(198));
                oldGauge.setPrefSize(370,278);
                stage.setScene(new Scene(new VBox(8,new HBox(8,gauge,oldGauge),cal),760,590));
                stage.getScene().setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
                stage.show(); stage.requestFocus(); robot=new Robot();
                return null;
            });
            Thread.sleep(240);
            fx(()->{
                stage.getScene().getRoot().applyCss();
                stage.getScene().getRoot().layout();
                var arc=(Arc)gauge.lookup(".puls-gauge-progress");
                require(Color.HOTPINK.equals(arc.getStroke()),"真实仪表弧显式颜色");
                require(Math.abs(arc.getLength()+165.6)<.1,"真实仪表 69% 弧长");
                require(gauge.lookupAll(".puls-gauge-band").size()==2,"真实两个阈值带");
                require(gauge.lookupAll(".puls-gauge-tick-major").size()==5,"真实五条主刻度");
                require(oldGauge.lookup(".puls-gauge")!=null&&oldGauge.lookup(".puls-chart-mark")!=null,"旧入口保留选中节点");
                var mon=cell(START); var tue=cell(START.plusDays(1)); var nextMon=cell(START.plusDays(7));
                require(mon.getLayoutY()<tue.getLayoutY()&&mon.getLayoutY()==nextMon.getLayoutY()
                    &&mon.getLayoutX()==tue.getLayoutX()&&mon.getLayoutX()<nextMon.getLayoutX(),"每周列及星期行");
                require(cal.lookupAll(".puls-contrib-cell").size()==366,"闰年区间正好 366 日");
                require(cal.lookupAll(".puls-contrib-swatch").size()==5,"真实 5 层图例");
                require(!mon.getBackground().getFills().getFirst().getFill().equals(tue.getBackground().getFills().getFirst().getFill()),"跨色阶颜色不同");
                gauge.setValuePaint(null); gauge.setValue(125);
                stage.getScene().setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
                return null;
            });
            Thread.sleep(180);
            fx(()->{
                stage.getScene().getRoot().applyCss();
                stage.getScene().getRoot().layout();
                var arc=(Arc)gauge.lookup(".puls-gauge-progress");
                require(!Color.HOTPINK.equals(arc.getStroke())&&arc.getStroke()!=null,"取消覆写可使用深色主题");
                require(Math.abs(arc.getLength()+240)<.1&&gauge.getValue()==125,"越界图形截断但数值保留");
                cal.selectDay(START); cell(START).requestFocus();
                return null;
            });
            Thread.sleep(120);
            fx(()->{ require(stage.getScene().getFocusOwner()==cell(START),"可见日期收到焦点"); robot.keyType(KeyCode.RIGHT); return null; });
            Thread.sleep(100);
            fx(()->{ require(stage.getScene().getFocusOwner()==cell(START.plusDays(7)),"真实右键移动一周"); robot.keyType(KeyCode.ENTER); return null; });
            Thread.sleep(100);
            fx(()->{ require(cal.getSelectedDay().date().equals(START.plusDays(7)),"真实 Enter 选择日期"); return null; });
            System.out.println("PULS GAUGE CALENDAR PASS: light/dark; configurable arc, 2 threshold bands, five ticks, old gauge mark, leap-year weeks/five levels and real keyboard date choice");
        } finally {
            fx(()->{ if(stage!=null)stage.close(); return null; }); Platform.exit();
        }
    }
    private static Button cell(LocalDate date) { return (Button)cal.lookup("#puls-contrib-"+date); }
    private static void require(boolean ok,String message) { if(!ok)throw new AssertionError(message); }
    private static <T>T fx(Callable<T> action)throws Exception {
        var t=new FutureTask<>(action); Platform.runLater(t); return t.get(15,TimeUnit.SECONDS);
    }
}
