/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.samples;

import atlantafx.base.theme.Styles;
import io.github.aevorineon.atlantafxpuls.controls.Border;
import io.github.aevorineon.atlantafxpuls.controls.Borders;
import io.github.aevorineon.atlantafxpuls.controls.PulsConfig;
import io.github.aevorineon.atlantafxpuls.controls.BubblePlacement;
import io.github.aevorineon.atlantafxpuls.controls.ImageCropPane;
import io.github.aevorineon.atlantafxpuls.controls.ImageViewPane;
import io.github.aevorineon.atlantafxpuls.controls.Popconfirm;
import io.github.aevorineon.atlantafxpuls.controls.Steps;
import io.github.aevorineon.atlantafxpuls.controls.Tour;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.function.Supplier;
import javafx.animation.PauseTransition;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TableView;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

/** 以本地素材和可操作的原生节点展示图片、边框、引导、确认及步骤。 */
public final class MediaDocExamples {
    private MediaDocExamples() {
    }

    public static List<PulsExample> examples(String id) {
        return switch (id) {
            case "image-view" -> List.of(
                example("basic-usage", "基础用法与适配", "原样、等比包含、裁切覆盖和拉伸对照。", 1,
                    MediaDocExamples::imageFits),
                example("placeholder", "加载占位", "在图片显示前呈现自定义占位，并可重放加载过程。", 2,
                    MediaDocExamples::placeholder),
                example("viewer-placeholder", "预览占位", "查看器模态区域加载图片前呈现进度，使用本地模拟延迟。", 3,
                    MediaDocExamples::viewerPlaceholder),
                example("load-failed", "加载失败", "解码失败时查看器显示错误状态；可切换回可用图片。", 4,
                    MediaDocExamples::imageError),
                example("lazy-load", "延迟加载", "滚动局部列表，条目进入视口才生成图片，不请求公网。", 5,
                    MediaDocExamples::lazyImages),
                example("image-preview", "图片预览", "从第二张图片打开，使用遮罩层内的缩放、旋转和切换。", 6,
                    MediaDocExamples::initialPreview),
                example("manually-preview", "手动打开预览", "由独立按钮打开预览，不依赖点击缩略图。", 7,
                    MediaDocExamples::manualPreview),
                example("custom-toolbar", "自定义工具栏", "用应用自己的工具按钮直接选择图片，不替换默认遮罩层工具栏。", 8,
                    MediaDocExamples::toolbar),
                example("custom-progress", "自定义进度", "绑定当前图片序号，显示自定义的文字进度。", 9,
                    MediaDocExamples::progress),
                example("crop", "图片裁剪", "该额外示例用独立控件在内存中裁剪，保留宿主选择坐标；不会自动写文件。", 30,
                    MediaDocExamples::crop)
            );
            case "border" -> List.of(
                example("border", "边框样式", "预览实线、虚线、点线以及带标签的分隔。", 10,
                    MediaDocExamples::lines),
                example("radius", "圆角", "在实际边框节点对比 0、4、10 与 24 像素圆角。", 11,
                    MediaDocExamples::radius),
                example("shadow", "阴影", "组合 JavaFX DropShadow，呈现无、浅、常规和高四种视觉层次。", 12,
                    MediaDocExamples::shadows),
                example("fluent", "链式组合边框", "给同一个原生按钮组合主题线框、留白和虚线，不改变原控件 API。", 31,
                    MediaDocExamples::fluentBorders)
            );
            case "tour" -> List.of(
                example("basic", "基础引导", "启动三步引导，观察前进、后退、完成与退出。", 13,
                    MediaDocExamples::tourBasic),
                example("non-modal", "非模态引导", "引导开启时仍可操作旁边的计数按钮。", 14,
                    MediaDocExamples::tourNonModal),
                example("placement", "定位对照", "在 12 种方向与对齐方式中选择，空间不足时会自动避让。", 15,
                    MediaDocExamples::tourPlacement),
                example("mask", "自定义遮罩", "切换真正的模态引导，对比背景是否仍可操作。", 16,
                    MediaDocExamples::tourMask),
                example("indicator", "自定义指示器", "显示应用自己的当前步骤和完成文案，不透明修改内部标记。", 17,
                    MediaDocExamples::tourIndicator),
                example("target", "不同目标", "同一个引导兼容不同锚点；无锚点步骤居中且不显示箭头。", 18,
                    MediaDocExamples::tourTargets)
            );
            case "popconfirm" -> List.of(
                example("placement", "定位对照", "可实际测试四个方向各三种对齐方式，以及自动定位。", 19,
                    MediaDocExamples::confirmPlacement),
                example("basic-usage", "基础用法", "在原按钮位置询问是否清空草稿。", 20,
                    MediaDocExamples::confirmBasic),
                example("customize", "自定义图标与按钮", "自定义宽度、图标和操作区；先取消一次，再允许执行危险操作。", 21,
                    MediaDocExamples::confirmCustom),
                example("trigger-event", "触发事件", "累加并区分确认、取消和在外部关闭三种结果。", 22,
                    MediaDocExamples::confirmEvent)
            );
            case "steps" -> List.of(
                example("basic", "基础步骤条", "前后切换录入、核对、完成三个步骤。", 23,
                    MediaDocExamples::stepsBasic),
                example("with-status", "步骤状态", "通过开关标记当前步骤失败，继续操作可恢复。", 24,
                    MediaDocExamples::stepsStatus),
                example("centered", "居中对齐", "标题、说明和标记按各自的步骤列居中。", 25, MediaDocExamples::stepsCentered),
                example("with-description", "含说明的步骤", "附加说明让用户了解每一阶段需要做什么。", 26,
                    MediaDocExamples::stepsDescription),
                example("with-icon", "带图标的步骤", "通过原生图形工厂自定义每一步的标记。", 27,
                    MediaDocExamples::stepsIcon),
                example("vertical", "垂直步骤条", "在窄区域纵向排列阶段。", 28, MediaDocExamples::stepsVertical),
                example("simple", "简洁步骤条", "切换简洁模式，保留状态并隐藏说明。", 29,
                    MediaDocExamples::stepsSimple)
            );
            default -> throw new IllegalArgumentException("未知媒体示例页面：" + id);
        };
    }

    private static PulsExample example(String id, String title, String summary, int snippet,
                                       Supplier<Node> preview) {
        return new PulsExample(id, title, summary, preview, MediaDocExamples.class, snippet);
    }

    private static Node imageFits() {
        //snippet_1:start
        var image = landscape(0);
        var modes = new FlowPane(14, 9);
        for (String mode : List.of("原样", "包含", "覆盖", "拉伸")) {
            var view = new ImageView(image);
            view.setPreserveRatio(!mode.equals("拉伸"));
            if (mode.equals("包含") || mode.equals("拉伸")) {
                view.setFitWidth(114);
                view.setFitHeight(82);
            } else if (mode.equals("覆盖")) {
                view.setFitHeight(82);
            }
            var frame = new StackPane(view);
            frame.setMinSize(114, 82);
            frame.setPrefSize(114, 82);
            frame.setMaxSize(114, 82);
            frame.setClip(new Rectangle(114, 82));
            modes.getChildren().add(new VBox(5, frame, new Label(mode)));
        }
        //snippet_1:end
        return modes;
    }

    private static Node placeholder() {
        //snippet_2:start
        var placeholder = new Label("图片正在准备…");
        var content = new StackPane(placeholder);
        content.setMinHeight(112);
        var replay = new Button("重新加载");
        var delay = new PauseTransition(Duration.millis(900));
        delay.setOnFinished(_ -> content.getChildren().setAll(thumbnail(0)));
        replay.setOnAction(_ -> {
            content.getChildren().setAll(placeholder);
            delay.playFromStart();
        });
        replay.fire();
        //snippet_2:end
        return new VBox(8, content, replay);
    }

    private static Node viewerPlaceholder() {
        //snippet_3:start
        var host = boundedHost();
        var open = new Button("查看含加载状态的图片");
        open.setOnAction(_ -> {
            var spinner = new ProgressIndicator();
            spinner.setMaxSize(30, 30);
            host.getChildren().add(spinner);
            var delayedLoad = new PauseTransition(Duration.millis(850));
            delayedLoad.setOnFinished(_event -> {
                host.getChildren().remove(spinner);
                viewer().showOverlay(host);
            });
            delayedLoad.play();
        });
        host.getChildren().add(open);
        //snippet_3:end
        return host;
    }

    private static Node imageError() {
        //snippet_4:start
        var invalid = new Image(new ByteArrayInputStream(new byte[] {1, 2, 3}));
        var view = new ImageViewPane(List.of(
            new ImageViewPane.Item(invalid, "无法解码的示例"),
            new ImageViewPane.Item(landscape(1), "可解码的备用图片")
        ));
        //snippet_4:end
        return view;
    }

    private static Node lazyImages() {
        //snippet_5:start
        var list = new VBox(8);
        var rows = new java.util.ArrayList<StackPane>();
        var scroll = new javafx.scene.control.ScrollPane(list);
        scroll.setPrefViewportHeight(170);
        scroll.setFitToWidth(true);
        for (int index = 0; index < 8; index++) {
            var slot = new StackPane(new Label("等待滚动至图片 " + (index + 1)));
            slot.setMinHeight(96);
            rows.add(slot);
            list.getChildren().add(slot);
        }
        Runnable paintVisible = () -> {
            Node viewport = scroll.lookup(".viewport");
            if (viewport == null) {
                return;
            }
            var visible = viewport.localToScene(viewport.getLayoutBounds());
            for (int index = 0; index < rows.size(); index++) {
                var slot = rows.get(index);
                if (slot.getUserData() == null && visible.intersects(slot.localToScene(slot.getLayoutBounds()))) {
                    slot.setUserData(Boolean.TRUE);
                    slot.getChildren().setAll(thumbnail(index));
                }
            }
        };
        scroll.vvalueProperty().addListener(_ -> javafx.application.Platform.runLater(paintVisible));
        scroll.viewportBoundsProperty().addListener(_ -> javafx.application.Platform.runLater(paintVisible));
        //snippet_5:end
        return scroll;
    }

    private static Node initialPreview() {
        //snippet_6:start
        record PreviewFile(String fileName, ImageViewPane.Item picture) { }
        var first=new PreviewFile("lake.png",new ImageViewPane.Item(landscape(0,552,354),"青色山坡"));
        var second=new PreviewFile("sunset.png",new ImageViewPane.Item(landscape(1,552,354),"紫色日落"));
        var rows=List.of(first,second);
        var files=new TableView<PreviewFile>();
        files.setId("scaffold-preview-file-table");
        var names=new TableColumn<PreviewFile,String>("文件名");
        names.setCellValueFactory(cell->new ReadOnlyStringWrapper(cell.getValue().fileName()));
        var dimensions=new TableColumn<PreviewFile,String>("像素");
        dimensions.setCellValueFactory(cell->{
            var img=cell.getValue().picture().image();
            return new ReadOnlyStringWrapper((int)img.getWidth()+" × "+(int)img.getHeight());
        });
        files.getColumns().setAll(List.of(names,dimensions));
        files.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        files.setPrefHeight(140);
        files.getItems().setAll(rows);
        files.getSelectionModel().select(1);
        var open=new Button("预览选中文件");
        open.setId("workspace-preview-selected");
        open.getStyleClass().add(Styles.ACCENT);
        open.disableProperty().bind(files.getSelectionModel().selectedItemProperty().isNull());
        Runnable openSelection=()->{
            int index=files.getSelectionModel().getSelectedIndex();
            var scene=open.getScene();
            if(index<0||scene==null)return;
            var viewer=new ImageViewPane(rows.stream().map(PreviewFile::picture).toList());
            viewer.show(index);
            viewer.showOverlay(scene.getWindow());
        };
        open.setOnAction(e->openSelection.run());
        files.setRowFactory(view->{
            var row=new TableRow<PreviewFile>();
            row.setOnMouseClicked(e->{
                if(!row.isEmpty()&&e.getClickCount()==2){
                    files.getSelectionModel().select(row.getIndex());openSelection.run();
                }
            });
            return row;
        });
        return new VBox(9,new Label("文件管理：双击文件行打开全窗口图片预览"),files,open);
        //snippet_6:end
    }

    private static Node manualPreview() {
        //snippet_7:start
        var host = boundedHost();
        var open = new Button("手动打开");
        var view = viewer();
        open.setOnAction(_ -> view.showOverlay(host));
        host.getChildren().add(new VBox(10, thumbnail(0), open));
        //snippet_7:end
        return host;
    }

    private static Node toolbar() {
        //snippet_8:start
        var view = viewer();
        var first = new Button("打开第一张");
        var last = new Button("打开第三张");
        var rotate = new Button("旋转");
        first.setOnAction(_ -> view.show(0));
        last.setOnAction(_ -> view.show(2));
        rotate.setOnAction(_ -> view.rotateRight());
        var toolbar = new HBox(8, first, last, rotate);
        //snippet_8:end
        return new VBox(8, toolbar, view);
    }

    private static Node progress() {
        //snippet_9:start
        var view = viewer();
        var indicator = new Label();
        indicator.getStyleClass().add(Styles.ACCENT);
        indicator.textProperty().bind(view.indexProperty().map(index -> "当前画面 " + (index.intValue() + 1) + " / 3"));
        //snippet_9:end
        return new VBox(8, indicator, view);
    }

    private static Node lines() {
        //snippet_10:start
        var rows = new VBox(13);
        for (var variant : Border.Variant.values()) {
            var text = switch (variant) {
                case SOLID -> "实线";
                case DASHED -> "虚线";
                case DOTTED -> "点线";
            };
            rows.getChildren().add(Border.rule(Orientation.HORIZONTAL, variant, text, Border.Caption.LEADING));
        }
        //snippet_10:end
        return rows;
    }

    private static Node radius() {
        //snippet_11:start
        var row = new FlowPane(12, 12);
        for (int radius : new int[] {0, 4, 10, 24}) {
            var frame = new Border(new Label(radius + " px"), Border.Variant.SOLID);
            frame.setPrefSize(105, 59);
            frame.setStyle("-fx-border-radius: " + radius + "; -fx-background-radius: " + radius + ";");
            row.getChildren().add(frame);
        }
        //snippet_11:end
        return row;
    }

    private static Node shadows() {
        //snippet_12:start
        var row = new FlowPane(18, 16);
        for (int i = 0; i < 4; i++) {
            var frame = new Border(new Label(List.of("无", "浅", "常规", "高").get(i)), Border.Variant.SOLID);
            frame.setPrefSize(100, 66);
            frame.setStyle("-fx-background-color: -color-bg-default;");
            if (i > 0) {
                frame.setEffect(new DropShadow(3 + i * 5, 0, i * 2, Color.rgb(0, 0, 0, .21)));
            }
            row.getChildren().add(frame);
        }
        //snippet_12:end
        return row;
    }

    private static Node tourBasic() {
        //snippet_13:start
        var edit = new Button("编辑");
        var publish = new Button("发布");
        var archive = new Button("归档");
        var tour = new Tour(List.of(
            new Tour.Stop(edit, "编辑草稿", "先核对标题与正文。"),
            new Tour.Stop(publish, "公开发布", "确认内容完成之后点击。"),
            new Tour.Stop(archive, "归档成稿", "最后保留已发布的版本。")
        ));
        var start = new Button("开始引导");
        start.setOnAction(_ -> tour.start());
        //snippet_13:end
        return new FlowPane(8, 8, start, edit, publish, archive);
    }

    private static Node tourNonModal() {
        //snippet_14:start
        var target = new Button("功能入口");
        var count = new Label("其他区域仍然可用");
        var increase = new Button("操作其他区域");
        var number = new java.util.concurrent.atomic.AtomicInteger();
        increase.setOnAction(_ -> count.setText("已操作 " + number.incrementAndGet() + " 次"));
        var tour = new Tour(List.of(new Tour.Stop(target, "非模态说明", "试试操作旁边的按钮。")));
        target.setOnAction(_ -> tour.start());
        //snippet_14:end
        return new VBox(10, new FlowPane(9, 8, target, increase), count);
    }

    private static Node tourPlacement() {
        //snippet_15:start
        var left = new Button("左边锚点");
        var right = new Button("右边锚点");
        var row = new javafx.scene.layout.BorderPane();
        row.setMinHeight(85);
        row.setLeft(left);
        row.setRight(right);
        var tour = new Tour(List.of(
            new Tour.Stop(left, "对齐左侧节点", "导航到下一步观察弹层如何移动。"),
            new Tour.Stop(right, "对齐右侧节点", "锚点改变，而不是在同一位置改文字。")
        ));
        var position = new ComboBox<BubblePlacement>();
        position.getItems().setAll(BubblePlacement.values());
        position.setValue(BubblePlacement.AUTO);
        position.valueProperty().addListener((_, old, value) -> tour.setPlacement(value));
        left.setOnAction(_ -> tour.start());
        //snippet_15:end
        return new VBox(9, position, row);
    }

    private static Node tourMask() {
        //snippet_16:start
        var start = new Button("开始引导");
        var target = new Button("功能目标");
        var background = new Button("测试背景操作");
        var mode = new CheckBox("模态遮罩");
        var state = new Label("尚未操作背景");
        var actions = new java.util.concurrent.atomic.AtomicInteger();
        background.setOnAction(_ -> state.setText("背景已操作 " + actions.incrementAndGet() + " 次"));
        mode.setSelected(true);
        var tour = new Tour(List.of(new Tour.Stop(target, "观察目标", "模态引导时只有提示卡片可操作；关闭后背景恢复。")));
        tour.setMaskAppearance(Color.rgb(35, 55, 115, .42), 9);
        start.setOnAction(_ -> {
            if (tour.getIndex() < 0) {
                tour.setModal(mode.isSelected());
                tour.start();
            }
        });
        //snippet_16:end
        return new VBox(8, new FlowPane(8, 8, start, mode, target, background), state);
    }

    private static Node tourIndicator() {
        //snippet_17:start
        var target = new Button("核验账户");
        var badge = new Label("尚未开始");
        var tour = new Tour(List.of(new Tour.Stop(target, "账户检查", "使用完成按钮确认这个阶段。")));
        tour.setIndicatorFactory((index, total) -> new Label("阶段 " + (index + 1) + " · 共 " + total + " 项"));
        target.setOnAction(_ -> {
            if (tour.start()) {
                badge.setText("● 正在检查");
            }
        });
        tour.setOnFinished(() -> badge.setText("✓ 已完成"));
        //snippet_17:end
        return new HBox(8, target, badge);
    }

    private static Node tourTargets() {
        //snippet_18:start
        var start = new Button("逐个查看目标");
        var field = new javafx.scene.control.TextField();
        field.setPromptText("输入关键词");
        var box = new Border(new Label("项目预览区域"), Border.Variant.SOLID);
        var tour = new Tour(List.of(
            new Tour.Stop("引导说明", "无锚点时，这一页出现在窗口中央。"),
            new Tour.Stop(field, "输入目标", "此步骤绑定到文本输入框。"),
            new Tour.Stop(box, "容器目标", "容器也是一个有效的 JavaFX Node。")
        ));
        tour.setModal(true);
        start.setOnAction(_ -> tour.start(start));
        //snippet_18:end
        return new VBox(9, start, field, box);
    }

    private static Node confirmPlacement() {
        //snippet_19:start
        var grid = new FlowPane(7, 8);
        for (BubblePlacement position : BubblePlacement.values()) {
            var label = switch (position) {
                case AUTO -> "自动定位";
                case ABOVE -> "上侧居中";
                case ABOVE_START -> "上侧靠左";
                case ABOVE_END -> "上侧靠右";
                case BELOW -> "下侧居中";
                case BELOW_START -> "下侧靠左";
                case BELOW_END -> "下侧靠右";
                case LEFT -> "左侧居中";
                case LEFT_START -> "左侧靠上";
                case LEFT_END -> "左侧靠下";
                case RIGHT -> "右侧居中";
                case RIGHT_START -> "右侧靠上";
                case RIGHT_END -> "右侧靠下";
            };
            var anchor = new Button(label);
            anchor.setId("popconfirm-placement-" + position.name().toLowerCase(java.util.Locale.ROOT).replace('_', '-'));
            anchor.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
            var confirm = new Popconfirm("优先定位：" + label);
            confirm.setPlacement(position);
            anchor.setOnAction(_ -> confirm.show(anchor));
            grid.getChildren().add(anchor);
        }
        //snippet_19:end
        return grid;
    }

    private static Node confirmBasic() {
        //snippet_20:start
        var remove = new Button("清空草稿");
        var confirm = new Popconfirm("确认清空当前草稿吗？");
        var result = new Label("草稿仍在");
        confirm.setOnResult(value -> {
            if (value == Popconfirm.Result.CONFIRMED) {
                result.setText("示例草稿已清空");
            }
        });
        remove.setOnAction(_ -> confirm.show(remove));
        //snippet_20:end
        return new HBox(9, remove, result);
    }

    private static Node confirmCustom() {
        //snippet_21:start
        var leave = new Button("离开编辑");
        var canDiscard = new javafx.beans.property.SimpleBooleanProperty(false);
        var status = new Label("还未确认");
        var confirm = new Popconfirm("有尚未保存的修改，是否放弃？");
        confirm.setWidth(220);
        var info = new Label("ℹ");
        info.setTextFill(Color.web("#626aef"));
        confirm.setIcon(info);
        confirm.setActionsFactory(actions -> {
            var keep = new Button("继续编辑");
            var discard = new Button("放弃修改");
            discard.getStyleClass().add(Styles.DANGER);
            discard.disableProperty().bind(canDiscard.not());
            keep.setOnAction(event -> actions.cancel().run());
            discard.setOnAction(event -> actions.confirm().run());
            var buttons = new HBox(6, keep, discard);
            buttons.setAlignment(Pos.CENTER_RIGHT);
            return buttons;
        });
        confirm.setOnCancel(() -> {
            canDiscard.set(true);
            status.setText("已继续编辑，可再次打开弹窗");
        });
        confirm.setOnConfirm(() -> status.setText("已放弃修改"));
        leave.setOnAction(_ -> confirm.show(leave));
        //snippet_21:end
        return new VBox(8, leave, status);
    }

    private static Node confirmEvent() {
        //snippet_22:start
        var action = new Button("查看确认事件");
        var report = new Label("尚未操作");
        var counts = new java.util.EnumMap<Popconfirm.Result, Integer>(Popconfirm.Result.class);
        var confirm = new Popconfirm("试试确认、取消或点击外部。");
        confirm.setOnResult(result -> {
            counts.merge(result, 1, Integer::sum);
            report.setText("确认 " + counts.getOrDefault(Popconfirm.Result.CONFIRMED, 0)
                + "；取消 " + counts.getOrDefault(Popconfirm.Result.CANCELLED, 0)
                + "；关闭 " + counts.getOrDefault(Popconfirm.Result.DISMISSED, 0));
        });
        action.setOnAction(_ -> confirm.show(action));
        //snippet_22:end
        return new HBox(10, action, report);
    }

    private static Node stepsBasic() {
        //snippet_23:start
        var bar = new Steps(Orientation.HORIZONTAL, labels("录入", "核对", "完成"));
        var next = new Button("下一步");
        var previous = new Button("上一步");
        next.setOnAction(_ -> bar.setProgress(Math.min(3, bar.getActiveIndex() + 1), false));
        previous.setOnAction(_ -> bar.setProgress(Math.max(0, bar.getActiveIndex() - 1), false));
        //snippet_23:end
        return new VBox(10, bar, new HBox(8, previous, next));
    }

    private static Node stepsStatus() {
        //snippet_24:start
        var bar = new Steps(Orientation.HORIZONTAL, labels("已检查", "审批", "下发"));
        bar.setProgress(1, false);
        var failure = new CheckBox("审批未通过");
        failure.selectedProperty().addListener((_, old, failed) -> bar.setProgress(1, failed));
        //snippet_24:end
        return new VBox(10, bar, failure);
    }

    private static Node stepsCentered() {
        //snippet_25:start
        var bar = new Steps(Orientation.HORIZONTAL, List.of(new Steps.Step("开始", "登记任务"),
            new Steps.Step("处理中", "相互核对"), new Steps.Step("完成", "结果已归档")));
        bar.setProgress(1, false);
        bar.setCentered(true);
        bar.setMaxWidth(440);
        var row = new StackPane(bar);
        StackPane.setAlignment(bar, Pos.CENTER);
        //snippet_25:end
        return row;
    }

    private static Node stepsDescription() {
        //snippet_26:start
        var bar = new Steps(Orientation.HORIZONTAL, List.of(
            new Steps.Step("创建", "录入当前月份的数据"),
            new Steps.Step("复核", "确认金额与责任人"),
            new Steps.Step("归档", "在只读空间保留副本")
        ));
        bar.setProgress(1, false);
        //snippet_26:end
        return bar;
    }

    private static Node stepsIcon() {
        //snippet_27:start
        var bar = new Steps(Orientation.HORIZONTAL, labels("填写", "核对", "发布"));
        bar.setMarkerFactory((index, step) -> new javafx.scene.text.Text(List.of("✎", "✓", "↗").get(index)));
        bar.setProgress(1, false);
        //snippet_27:end
        return bar;
    }

    private static Node stepsVertical() {
        //snippet_28:start
        var bar = new Steps(Orientation.VERTICAL, List.of(
            new Steps.Step("规划", "确定展示目标"),
            new Steps.Step("执行", "制作原型"),
            new Steps.Step("回顾", "记录验证结果")
        ));
        bar.setProgress(1, false);
        //snippet_28:end
        return bar;
    }

    private static Node stepsSimple() {
        //snippet_29:start
        var bar = new Steps(Orientation.HORIZONTAL, List.of(
            new Steps.Step("准备", "第一阶段说明"), new Steps.Step("处理", "第二阶段说明"),
            new Steps.Step("完成", "第三阶段说明")
        ));
        var mode = new CheckBox("简洁模式");
        mode.setSelected(true);
        bar.setSimple(true);
        mode.selectedProperty().addListener((_, old, value) -> bar.setSimple(value));
        var wrap = new VBox(8, bar, mode);
        wrap.setPadding(new Insets(8));
        //snippet_29:end
        return wrap;
    }

    private static Node fluentBorders() {
        //snippet_31:start
        var config = PulsConfig.of(Button.class)
            .set(Button::setText, "核对订单")
            .set(Button::setAccessibleHelp, "演示装饰后的原生按钮")
            .then(button -> button.getStyleClass().add(Styles.ACCENT));
        var button = config.create(Button::new);
        var status = new Label("点击按钮，验证原生事件仍然有效");
        button.setOnAction(event -> status.setText("已核对订单"));
        var decorated = Borders.wrap(button)
            .lineBorder().style(Border.Variant.SOLID).padding(9).build()
            .emptyBorder().padding(5).build()
            .lineBorder().style(Border.Variant.DASHED)
                .color(Color.web("#638adb")).radius(12).padding(9).build()
            .build();
        //snippet_31:end
        return new VBox(9, decorated, status);
    }

    private static Node crop() {
        //snippet_30:start
        var pane = new ImageCropPane();
        pane.setSource(landscape(1));
        var selection = new Label("拖动图片或缩放后，读取当前裁剪区域。");
        var inspect = new Button("查看裁剪范围");
        inspect.setOnAction(_ -> selection.setText(String.valueOf(pane.selection())));
        //snippet_30:end
        return new VBox(8, pane, inspect, selection);
    }

    private static List<Steps.Step> labels(String... names) {
        return java.util.Arrays.stream(names).map(name -> new Steps.Step(name, "")).toList();
    }

    private static ImageViewPane viewer() {
        return new ImageViewPane(List.of(
            new ImageViewPane.Item(landscape(0), "青色山坡"),
            new ImageViewPane.Item(landscape(1), "紫色日落"),
            new ImageViewPane.Item(landscape(2), "橙色海面")
        ));
    }

    private static StackPane boundedHost() {
        var host = new StackPane();
        host.setPrefSize(610, 430);
        host.setMinHeight(415);
        return host;
    }

    private static ImageView thumbnail(int index) {
        var thumb = new ImageView(landscape(index));
        thumb.setPreserveRatio(true);
        thumb.setFitHeight(80);
        return thumb;
    }

    private static Image landscape(int index) {
        return landscape(index,270,152);
    }

    private static Image landscape(int index,double width,double height) {
        var canvas = new Canvas(width,height);
        var g = canvas.getGraphicsContext2D();
        g.scale(width/270,height/152);
        var hue = 158 + index * 105;
        g.setFill(Color.hsb(hue, .25, .94));
        g.fillRect(0, 0, 270, 152);
        g.setFill(Color.hsb(hue + 31, .70, .88));
        g.fillOval(193, 18, 38, 38);
        g.setFill(Color.hsb(hue, .62, .57));
        g.fillPolygon(new double[] {0, 67, 116, 159, 215, 270}, new double[] {140, 55, 91, 44, 92, 139}, 6);
        g.setFill(Color.hsb(hue + 22, .53, .78));
        g.fillPolygon(new double[] {0, 88, 151, 227, 270}, new double[] {152, 86, 140, 92, 152}, 5);
        return canvas.snapshot(new SnapshotParameters(), null);
    }
}
