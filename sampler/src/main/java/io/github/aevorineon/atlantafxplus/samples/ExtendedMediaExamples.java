package io.github.aevorineon.atlantafxplus.samples;

import io.github.aevorineon.atlantafxplus.controls.Border;
import io.github.aevorineon.atlantafxplus.controls.ImageViewPane;
import io.github.aevorineon.atlantafxplus.controls.Popconfirm;
import io.github.aevorineon.atlantafxplus.controls.Steps;
import io.github.aevorineon.atlantafxplus.controls.Tour;
import java.io.ByteArrayInputStream;
import java.util.List;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/** 使用合成本地素材演示原生覆盖层，不依赖外部服务。 */
public final class ExtendedMediaExamples {
    private ExtendedMediaExamples() {}
    public static Node create(String id) {
        return switch (id) {
            case "image-view" -> images();
            case "border" -> border();
            case "tour" -> tour();
            case "popconfirm" -> popconfirm();
            case "steps" -> steps();
            default -> throw new IllegalArgumentException(id);
        };
    }
    private static Node images() {
        var image = new Image(new ByteArrayInputStream(new byte[] {0, 1, 2, 3}));
        var viewer = new ImageViewPane(List.of(new ImageViewPane.Item(card("山间档案", "#1d466f", "#80bcdf"),"山间档案"),
            new ImageViewPane.Item(card("夜色地铁", "#443965", "#c897e0"),"夜色地铁"),
            new ImageViewPane.Item(image, "故意损坏的图片")));
        return panel("切换本地生成的两张图，测试缩放、旋转与坏图回退。",viewer);
    }
    private static Image card(String caption,String sky,String skyline) {
        var canvas = new Canvas(480,240);
        var pen=canvas.getGraphicsContext2D();
        pen.setFill(Color.web(sky));pen.fillRect(0,0,480,240);
        pen.setFill(Color.web(skyline));
        pen.fillPolygon(new double[]{0,90,165,244,335,480,480,0}, new double[]{154,128,162,103,154,113,240,240},8);
        pen.setFill(Color.WHITE);pen.setFont(javafx.scene.text.Font.font(31));pen.fillText(caption,24,55);
        return canvas.snapshot(null,null);
    }
    private static Node border() {
        var content=new Label("这里保留原生 JavaFX 节点");
        var frame=new StackPane(new Border(content,Border.Variant.SOLID));
        var style=new ComboBox<Border.Variant>();style.getItems().setAll(Border.Variant.values());style.setValue(Border.Variant.SOLID);
        style.setOnAction(e->{frame.getChildren().clear();frame.getChildren().add(new Border(content,style.getValue()));});
        return panel("比较实线、虚线、点线和不同的标签位置。",style,frame,
            Border.rule(Orientation.HORIZONTAL,Border.Variant.SOLID,"左侧",Border.Caption.LEADING),
            Border.rule(Orientation.HORIZONTAL,Border.Variant.DASHED,"中间",Border.Caption.CENTER),
            Border.rule(Orientation.HORIZONTAL,Border.Variant.DOTTED,"右侧",Border.Caption.TRAILING));
    }
    private static Node popconfirm() {
        var result=new Label("尚未操作");
        var anchor=new Button("移除记录");
        var confirm=new Popconfirm("要移除这条本地演示记录吗？");
        confirm.setOnResult(value->result.setText(switch(value){
            case CONFIRMED->"已确认移除";
            case CANCELLED->"主动取消";
            case DISMISSED->"确认框已关闭";
        }));
        anchor.setOnAction(e->confirm.show(anchor));
        return panel("在按钮旁显示确认气泡。确认和取消结果分开报告。",anchor,result);
    }
    private static Node steps() {
        var steps = new Steps(Orientation.HORIZONTAL,List.of(new Steps.Step("创建","草稿"),new Steps.Step("复核","检查字段"),new Steps.Step("发布","确认上线")));
        var value=new int[]{0};
        var failure=new CheckBox("当前步骤失败");
        Runnable render=()->steps.setProgress(value[0],failure.isSelected());
        failure.selectedProperty().addListener(o->render.run());
        var prev=new Button("上一步");prev.setOnAction(e->{value[0]=Math.max(0,value[0]-1);render.run();});
        var next=new Button("下一步");next.setOnAction(e->{value[0]=Math.min(2,value[0]+1);render.run();});
        render.run();
        return panel("改变进度，区分当前、成功和失败状态。",steps,new FlowPane(8,8,prev,next,failure));
    }
    private static Node tour() {
        var search=new Button("搜索");var filter=new Button("筛选");var export=new Button("导出");
        var bar=new HBox(10,search,filter,export);
        var status=new Label("等待启动引导");
        var launch=new Button("开始操作引导");
        var demo=new Tour(List.of(new Tour.Stop(search,"选择关键字","这里启动项目搜索。"),
            new Tour.Stop(filter,"缩小范围","在结果中选择需要的状态。"),
            new Tour.Stop(export,"导出结果","导出当前可见的本地数据。")));
        demo.setOnFinished(()->status.setText("已结束引导"));
        launch.setOnAction(e->{status.setText("引导进行中");demo.start();});
        var wrap=panel("按顺序定位真实按钮；可关闭后重跑。",bar,launch,status);
        wrap.sceneProperty().addListener((o,a,b)->{ if(b==null&&a!=null)demo.dismiss(); });
        return wrap;
    }
    private static VBox panel(String guidance,Node... controls) {
        var label=new Label(guidance);label.setWrapText(true);
        var panel = new VBox(12,label);
        panel.getChildren().addAll(controls);
        return panel;
    }
}
