/* SPDX-License-Identifier: MIT */
import io.github.aevorineon.atlantafxplus.controls.*;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.robot.Robot;
import javafx.stage.Stage;
import javafx.util.Duration;
import javax.imageio.ImageIO;

/** 文档配图：在真实 JavaFX 窗口内启动控件，包括候选弹层与本地文件队列。 */
public final class PlusFormsScreenshots extends Application {
    record Spec(String id, String title, String text, double height) {}
    record Preview(Node node, Runnable afterShowing) {
        Preview(Node node) { this(node, () -> {}); }
    }
    record Sku(String id, String name, String status, String price, String notes) {}
    static final List<Sku> ROWS = List.of(
        new Sku("A-001", "便携支架", "可售", "¥48.00", "华东仓：周一到周五每天 16:00 统一安排揽收。请先检查包装尺寸及收货备注。"),
        new Sku("B-002", "桌面收纳盒", "已预留", "¥79.00", "客户要求周三到货"),
        new Sku("A-003", "替换滤芯", "可售", "¥32.00", "保留原包装"));
    static final List<Spec> SPECS = List.of(
        new Spec("atlanta-descriptions", "AtlantaDescriptions", "订单详情 · 两列字段与整行备注", 248),
        new Spec("atlanta-span-report", "AtlantaSpanReport", "库存汇总 · 跨列标题与数值列", 260),
        new Spec("atlanta-table", "AtlantaTable", "库存清单 · 固定 SKU、订单状态与金额", 280),
        new Spec("autocomplete", "Autocomplete", "客户选择 · 输入「北」后的联想项", 290),
        new Spec("cascader", "Cascader", "仓库选择 · 大区与分仓级联", 294),
        new Spec("expandable-table-rows", "ExpandableTableRows", "库存明细 · A-001 已按业务键展开", 472),
        new Spec("keyed-table-selection", "KeyedTableSelection", "库存刷新 · 反转数据顺序仍保留 A-001", 285),
        new Spec("mention-area", "MentionArea", "多行备注 · #SKU 候选与光标对齐", 294),
        new Spec("mention", "Mention", "单行备注 · “@北”触发人员候选", 270),
        new Spec("overflow-table-cell", "OverflowTableCell", "备注列 · 超长文本省略与完整内容提示", 307),
        new Spec("plus-form-model", "PlusFormModel", "配送信息 · 嵌套路径同步写入", 235),
        new Spec("plus-form", "PlusForm", "商品编辑 · 提交校验和错误定位", 292),
        new Spec("plus-input-number", "PlusInputNumber", "数量与折扣 · 四分之一步进和控制按钮位置", 240),
        new Spec("plus-input-otp", "PlusInputOtp", "核对交接码 · 四格数字和分隔符", 236),
        new Spec("plus-input-tag", "PlusInputTag", "商品标签 · 可编辑自动配色、删除和输入区", 215),
        new Spec("plus-tag-palette", "PlusTagPalette", "标签调色板 · 标签输入框中的颜色映射", 220),
        new Spec("table-checks", "TableChecks", "表格勾选 · A-001 已勾选，预留行禁用", 287),
        new Spec("table-column-filter", "TableColumnFilter", "库存筛选 · 表头选中「可售」", 307),
        new Spec("table-column-summary", "TableColumnSummary", "库存报表 · 币种与金额页脚", 300),
        new Spec("table-data-pipeline", "TableDataPipeline", "搜索清单 · 仅显示 A- 前缀，保留原始三行", 291),
        new Spec("transfer", "Transfer", "拣货计划 · 双向选择可用与已选商品", 360),
        new Spec("upload", "Upload", "商品封面 · 本地合成图片队列（未上传）", 451),
        new Spec("rate", "Rate", "售后回访 · 半星与支持禁用的只读评分", 253)
    );
    private Stage window;
    private Scene scene;
    private Path dest;
    private int index;
    private Path uploadInput;

    @Override public void start(Stage stage) throws Exception {
        window = stage;
        dest = Files.createDirectories(Path.of(getParameters().getRaw().getFirst()));
        Application.setUserAgentStylesheet(Path.of(getParameters().getRaw().get(1)).toUri().toString());
        scene = new Scene(new VBox(), 704, 320);
        PlusStyles.install(scene);
        window.initStyle(javafx.stage.StageStyle.UNDECORATED);
        window.setTitle("AtlantaFX PLUS · 文档配图");
        window.setX(52);
        window.setY(48);
        window.setScene(scene);
        window.show();
        later(320, this::next);
    }

    private void next() throws Exception {
        if (index == SPECS.size()) {
            if (uploadInput != null) {
                Files.deleteIfExists(uploadInput.resolve("cover-ocean.png"));
                Files.deleteIfExists(uploadInput.resolve("cover-amber.png"));
                Files.deleteIfExists(uploadInput);
            }
            System.out.println("PLUS_FORMS_SCREENSHOTS_PASS " + index);
            Platform.exit();
            return;
        }
        Spec spec = SPECS.get(index++);
        Preview preview = preview(spec.id());
        var group = new VBox(13, label(spec.title(), true), label(spec.text(), false), preview.node());
        group.setPadding(new Insets(18, 22, 18, 22));
        group.setAlignment(Pos.TOP_LEFT);
        group.setPrefSize(704, spec.height());
        group.setStyle("-fx-background-color: -color-bg-default;");
        scene.setRoot(group);
        window.setWidth(704);
        window.setHeight(spec.height());
        window.requestFocus();
        group.applyCss();
        group.layout();
        later(180, () -> {
            preview.afterShowing().run();
            later(510, () -> {
                assertShown(spec, group);
                snap(spec.id(), group);
                later(85, this::next);
            });
        });
    }

    private void assertShown(Spec spec, VBox group) {
        if (!window.isShowing() || group.getWidth() < 690 || group.getHeight() < spec.height()-2)
            throw new IllegalStateException(spec.id()+" dimensions " + group.getWidth() + "x" + group.getHeight());
        switch (spec.id()) {
            case "autocomplete" -> require(((Autocomplete) group.getChildren().get(2)).isSuggestionsShowing(), spec);
            case "mention" -> require(((Mention) group.getChildren().get(2)).isSuggestionsShowing(), spec);
            case "mention-area" -> require(((MentionArea) group.getChildren().get(2)).isSuggestionsShowing(), spec);
            case "table-column-filter", "overflow-table-cell" ->
                require(javafx.stage.Window.getWindows().stream().anyMatch(w -> w != window && w.isShowing()), spec);
            default -> { }
        }
    }

    private static void require(boolean value, Spec spec) {
        if (!value) throw new IllegalStateException("未显示候选或菜单 " + spec.id());
    }

    private void snap(String id, Region root) throws Exception {
        var bounds = root.localToScreen(root.getLayoutBounds());
        var pixels = root.snapshot(null, null);
        int w = (int)pixels.getWidth(), h = (int)pixels.getHeight();
        var out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        var graphics=out.createGraphics();
        graphics.drawImage(toAwt(pixels),0,0,null);
        for (var popup : List.copyOf(javafx.stage.Window.getWindows())) {
            if (popup == window || !popup.isShowing() || popup.getScene() == null) continue;
            var content = popup.getScene().getRoot();
            content.applyCss();
            content.layout();
            var position = content.localToScreen(content.getLayoutBounds());
            var parameters = new javafx.scene.SnapshotParameters();
            parameters.setFill(javafx.scene.paint.Color.TRANSPARENT);
            var layer = content.snapshot(parameters,null);
            graphics.drawImage(toAwt(layer), (int)Math.round(position.getMinX()-bounds.getMinX()),
                (int)Math.round(position.getMinY()-bounds.getMinY()), null);
        }
        graphics.dispose();
        if (!ImageIO.write(out, "png", dest.resolve(id+".png").toFile())) throw new IllegalStateException("PNG unavailable");
        System.out.printf("CAPTURED %s %dx%d%n", id, w, h);
    }

    private static BufferedImage toAwt(javafx.scene.image.Image pixels) {
        int w=(int)pixels.getWidth(), h=(int)pixels.getHeight();
        var image=new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);
        int[] argb=new int[w*h];
        pixels.getPixelReader().getPixels(0,0,w,h,javafx.scene.image.PixelFormat.getIntArgbInstance(),argb,0,w);
        image.setRGB(0,0,w,h,argb,0,w);
        return image;
    }

    private Preview preview(String id) throws Exception {
        return switch(id) {
            case "atlanta-descriptions" -> {
                var details = new AtlantaDescriptions();
                details.setMinimumColumnWidth(195);
                details.setColumns(2);
                details.setItems(List.of(new AtlantaDescriptions.Item("订单编号", "A-001"),
                    new AtlantaDescriptions.Item("当前状态", "待拣货"),
                    new AtlantaDescriptions.Item("出货仓", "华东区 · 一号仓"),
                    new AtlantaDescriptions.Item("数量", "6 件"),
                    new AtlantaDescriptions.Item("拣货备注", new Label("先核对商品，再记入交接。"), 2)));
                yield new Preview(details);
            }
            case "atlanta-span-report" -> {
                var report = new AtlantaSpanReport(4, 3);
                report.setCells(List.of(
                    new AtlantaSpanReport.Cell(0,0,1,3,"华东仓 · 12 月库存汇总",true),
                    new AtlantaSpanReport.Cell(1,0,1,1,"仓库",true),
                    new AtlantaSpanReport.Cell(1,1,1,1,"可售",true),
                    new AtlantaSpanReport.Cell(1,2,1,1,"已预留",true),
                    new AtlantaSpanReport.Cell(2,0,1,1,"一号仓",false),
                    new AtlantaSpanReport.Cell(2,1,1,1,"42",false),
                    new AtlantaSpanReport.Cell(2,2,1,1,"6",false),
                    new AtlantaSpanReport.Cell(3,0,1,1,"二号仓",false),
                    new AtlantaSpanReport.Cell(3,1,1,1,"27",false),
                    new AtlantaSpanReport.Cell(3,2,1,1,"4",false)));
                yield new Preview(report);
            }
            case "atlanta-table", "expandable-table-rows", "keyed-table-selection", "overflow-table-cell",
                "table-checks", "table-column-filter", "table-column-summary", "table-data-pipeline" -> tableCard(id);
            case "autocomplete" -> {
                var customer = new Autocomplete();
                customer.setMaxWidth(350);
                customer.getEditor().setPromptText("输入客户名称");
                customer.setSuggestions(List.of("北海门店","北城旗舰店","北仓自提点","东港门店"));
                yield new Preview(customer, () -> { customer.getEditor().requestFocus(); customer.setText("北"); });
            }
            case "cascader" -> {
                var picker = new Cascader<String>();
                picker.setMaxWidth(555);
                picker.setOptions(List.of(
                    new Cascader.Option<>("A", "华东区", List.of(new Cascader.Option<>("A1","一号仓",List.of(),false),
                        new Cascader.Option<>("A2","二号仓",List.of(),false)), false),
                    new Cascader.Option<>("B", "华南区", List.of(new Cascader.Option<>("B1","配送中心",List.of(),false)), false)));
                picker.selectValues(List.of("A","A1"));
                picker.setPanelMetrics(32, 100);
                picker.setPanelMode(true);
                yield new Preview(picker);
            }
            case "mention" -> {
                var n = new Mention();
                n.setTriggers('@','#');
                n.setSuggestions(List.of("北仓管理员","北仓质检员","南仓值班员"));
                n.setWhole(true);
                n.setMaxWidth(390);
                yield new Preview(n, () -> {
                    n.getEditor().requestFocus();
                    n.getEditor().setText("交接人：");
                    n.getEditor().end();
                    n.getEditor().appendText("@北");
                    n.getEditor().end();
                });
            }
            case "mention-area" -> {
                var n = new MentionArea();
                n.setTriggers('@','#');
                n.setSuggestions(List.of("SKU-42","SKU-98"));
                n.setMaxWidth(520);
                n.getEditor().setPrefRowCount(3);
                yield new Preview(n, () -> {
                    n.getEditor().requestFocus();
                    n.getEditor().setText("本班次盘点完毕。\n需复核的商品：");
                    n.getEditor().end();
                    n.getEditor().appendText("#SKU");
                    n.getEditor().end();
                });
            }
            case "plus-form-model" -> {
                var model = new PlusFormModel(Map.of("receiver", Map.of("name", "北海门店", "method","上门配送")));
                var form = new PlusForm();
                var name = new TextField();
                var delivery = new TextField();
                name.textProperty().bindBidirectional(model.property("receiver.name", String.class));
                delivery.textProperty().bindBidirectional(model.property("receiver.method", String.class));
                form.addField("receiver.name","收货方",name,null);
                form.addField("receiver.method","配送方式",delivery,null);
                var snapshot = new Label("模型值 · receiver.name = " + model.read("receiver.name"));
                snapshot.getStyleClass().add("text-muted");
                yield new Preview(new VBox(12,form,snapshot));
            }
            case "plus-form" -> {
                var form = new PlusForm();
                form.setLabelWidth(120);
                form.setStatusIcon(true);
                var sku = new TextField();
                sku.setPromptText("例如 A-001");
                form.addField("sku","SKU",sku,() -> sku.getText().isBlank() ? "请输入 SKU" : null);
                var name = new TextField("便携支架");
                form.addField("name","商品名称",name,() -> name.getText().isBlank() ? "请输入名称" : null);
                var button = new Button("保存商品");
                button.getStyleClass().add("accent");
                button.setOnAction(e -> form.validate());
                yield new Preview(new VBox(12,form,button), button::fire);
            }
            case "plus-input-number" -> {
                var quantity = number("1.50");
                var discount = number("8.25");
                discount.setControlsPosition(PlusInputNumber.ControlsPosition.RIGHT);
                discount.setAffixes(new Label("折扣"), new Label("%"));
                yield new Preview(new HBox(22, new VBox(8,new Label("双侧：可售数量"),quantity),
                    new VBox(8,new Label("右侧：折扣比例"),discount)));
            }
            case "plus-input-otp" -> {
                var otp = new PlusInputOtp(4);
                otp.setSize(PlusInputOtp.Size.LARGE);
                otp.setIndexedSeparator(i -> i == 1 ? new Label("–") : null);
                otp.setCode("2048");
                var status = new Label(otp.isComplete() ? "已填满四格 · 仅为本地交接复核示例" : "尚未填满");
                status.getStyleClass().add("text-muted");
                yield new Preview(new VBox(13,otp,status));
            }
            case "plus-input-tag", "plus-tag-palette" -> {
                var tags = new PlusInputTag();
                tags.setMaxTags(6);
                tags.setClearable(true);
                if (id.equals("plus-input-tag")) tags.setAutomaticColors(true);
                else tags.setTagPalette(PlusTagPalette::automatic);
                tags.getTags().addAll("补货","常售","质检","华东仓");
                tags.getEditor().setPromptText("输入标签后按 Enter");
                yield new Preview(tags);
            }
            case "transfer" -> {
                var skus = new Transfer<String>();
                skus.getItems().setAll("A-001 · 便携支架","B-002 · 桌面收纳盒","A-003 · 替换滤芯","C-004 · 旅行防护套");
                skus.setFilterable(true);
                skus.setChosenItems(List.of("B-002 · 桌面收纳盒"));
                skus.setAvailableCheckedKeys(List.of("A-001 · 便携支架"));
                skus.setPrefHeight(258);
                yield new Preview(skus);
            }
            case "upload" -> {
                var upload = new Upload();
                upload.setListType(Upload.ListType.PICTURE_CARD);
                upload.setMaxFiles(3);
                upload.setMaxBytes(4L*1024*1024);
                upload.setAutoUpload(false);
                upload.setMultiple(true);
                upload.setSubmitButtonVisible(false);
                var input = Files.createTempDirectory("plus-form-shot-upload-");
                uploadInput = input;
                var first = samplePicture(input.resolve("cover-ocean.png"), 0x297E96, 0x123D56);
                var second = samplePicture(input.resolve("cover-amber.png"), 0xE4A642, 0xA54B27);
                if (upload.addFiles(List.of(first,second)) != 2) throw new IllegalStateException("上传示例队列失效");
                yield new Preview(upload);
            }
            case "rate" -> {
                var score = new Rate(5);
                score.setAllowHalf(true);
                score.setValue(3.5);
                var history = new Rate(5);
                history.setValue(4);
                history.setDisable(true);
                yield new Preview(new VBox(11, new HBox(16,new Label("本次"),score,new Label("3.5 / 5")),
                    new HBox(16,new Label("上次"),history,new Label("4.0 / 5 · 只读记录"))));
            }
            default -> throw new AssertionError(id);
        };
    }

    private static PlusInputNumber number(String value) {
        var quantity = new PlusInputNumber();
        quantity.setBounds(BigDecimal.ZERO,new BigDecimal("99.99"));
        quantity.setPrecision(2);
        quantity.setStep(new BigDecimal("0.25"));
        quantity.setValue(new BigDecimal(value));
        quantity.setPrefWidth(235);
        return quantity;
    }

    private static Preview tableCard(String id) {
        var table = new AtlantaTable<Sku>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        var sku = col("SKU", 106, Sku::id);
        var name = col("商品名称", 145, Sku::name);
        var status = col("库存状态", 125, Sku::status);
        var price = col("金额", 98, Sku::price);
        var notes = col("备注", 180, Sku::notes);
        table.getColumns().addAll(List.of(sku, name, status, price));
        table.getItems().setAll(ROWS);
        table.setPrefHeight(id.equals("expandable-table-rows") ? 360 : 166);
        return switch (id) {
            case "atlanta-table" -> {
                table.setPinnedColumns(List.of(sku), List.of(price));
                yield new Preview(table);
            }
            case "expandable-table-rows" -> {
                var exp = new ExpandableTableRows<Sku, String>(Sku::id,
                    item -> new VBox(5,new Label("配送说明："+item.status()), new Label("原库存行 "+item.id()+" 保持不变。")), 72);
                table.setRowFactory(exp.rowFactory());
                table.getColumns().addFirst(exp.expanderColumn());
                exp.setMultiple(true);
                exp.setExpandedKeys(Set.of("A-001"));
                yield new Preview(table);
            }
            case "keyed-table-selection" -> {
                table.getSelectionModel().select(0);
                var snapshot = KeyedTableSelection.snapshot(table, Sku::id);
                table.getItems().setAll(ROWS.reversed());
                KeyedTableSelection.restore(table,snapshot,Sku::id);
                yield new Preview(new VBox(9,table,new Label("刷新后仍选中："+table.getSelectionModel().getSelectedItem().id())));
            }
            case "overflow-table-cell" -> {
                notes.setCellFactory(OverflowTableCell.textFactory());
                table.getColumns().add(notes);
                yield new Preview(table, () -> {
                    var cell = table.lookupAll(".atp-overflow-table-cell").stream()
                        .filter(n -> n instanceof TableCell<?,?> c && c.getText()!=null && c.getText().startsWith("华东仓")).findFirst().orElseThrow();
                    var b=cell.localToScreen(cell.getBoundsInLocal());
                    var robot=new Robot();
                    robot.mouseMove(b.getMinX()+12,b.getMinY()+9);
                    robot.mouseClick(javafx.scene.input.MouseButton.SECONDARY);
                });
            }
            case "table-checks" -> {
                var check = new TableChecks<Sku,String>(table,Sku::id);
                check.setReserveSelection(true);
                check.setSelectable(item -> item.status().equals("可售"));
                table.getColumns().addFirst(check.column());
                check.setChecked("A-001",true);
                yield new Preview(table);
            }
            case "table-column-filter" -> {
                var pipeline = new TableDataPipeline<Sku,String>(table,FXCollections.observableArrayList(ROWS),Sku::id);
                var filter = new TableColumnFilter<Sku,String>("库存状态",pipeline,Sku::status,List.of(
                    new TableColumnFilter.Option<>("可售","可售"),new TableColumnFilter.Option<>("已预留","已预留")));
                status.setGraphic(filter);
                filter.setSelectedValues(Set.of("可售"));
                yield new Preview(table,filter::show);
            }
            case "table-column-summary" -> {
                var sum = new TableColumnSummary<Sku>(table);
                sum.setValue(sku,new SimpleStringProperty("合计"));
                sum.setValue(price,new SimpleStringProperty("¥159.00"));
                yield new Preview(new VBox(table,sum));
            }
            case "table-data-pipeline" -> {
                var pipeline = new TableDataPipeline<Sku,String>(table,FXCollections.observableArrayList(ROWS),Sku::id);
                var query = new TextField("A-");
                query.setMaxWidth(260);
                pipeline.setFilter(row -> row.id().startsWith(query.getText()));
                query.textProperty().addListener((_,_,term)->pipeline.setFilter(row->row.id().startsWith(term)));
                yield new Preview(new VBox(8, new HBox(12,new Label("SKU 前缀"),query),table));
            }
            default -> throw new AssertionError(id);
        };
    }

    private static TableColumn<Sku,String> col(String title, double width, Function<Sku,String> getter) {
        var column = new TableColumn<Sku,String>(title);
        column.setPrefWidth(width);
        column.setCellValueFactory(row -> new ReadOnlyStringWrapper(getter.apply(row.getValue())));
        return column;
    }

    /** 本地合成封面只作为 Upload 测试输入；图里的控件由真实 JavaFX 绘制。 */
    private static Path samplePicture(Path path,int from,int to) throws Exception {
        var image=new BufferedImage(152,96,BufferedImage.TYPE_INT_RGB);
        var g=image.createGraphics();
        g.setPaint(new java.awt.GradientPaint(0,0,new java.awt.Color(from),152,96,new java.awt.Color(to)));
        g.fillRect(0,0,152,96);
        g.setColor(new java.awt.Color(255,255,255,190));
        g.fillRoundRect(45,22,62,49,17,17);
        g.setColor(new java.awt.Color(to));
        g.fillOval(68,39,16,16);
        g.dispose();
        ImageIO.write(image,"png",path.toFile());
        return path;
    }

    private static Label label(String value, boolean title) {
        var label=new Label(value);
        label.getStyleClass().add(title? "title-4" : "text-muted");
        label.setWrapText(true);
        return label;
    }

    @FunctionalInterface interface Step { void run() throws Exception; }
    private static void later(double ms, Step step) {
        var p=new PauseTransition(Duration.millis(ms));
        p.setOnFinished(_ -> {
            try { step.run(); }
            catch (Exception failure) { failure.printStackTrace(); Platform.exit(); System.exit(1); }
        });
        p.play();
    }

    public static void main(String[] args) { launch(args); }
}
