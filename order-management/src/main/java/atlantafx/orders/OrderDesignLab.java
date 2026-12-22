/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import atlantafx.base.controls.Breadcrumbs;
import atlantafx.base.controls.CaptionMenuItem;
import atlantafx.base.controls.CustomTextField;
import atlantafx.base.controls.MaskTextField;
import atlantafx.base.controls.Message;
import atlantafx.base.controls.ModalPane;
import atlantafx.base.controls.Notification;
import atlantafx.base.controls.PasswordTextField;
import atlantafx.base.controls.Popover;
import atlantafx.base.controls.SegmentedControl;
import atlantafx.base.controls.SelectableTextFlow;
import atlantafx.base.controls.Sidebar;
import atlantafx.base.controls.SidebarFooter;
import atlantafx.base.controls.SidebarGroup;
import atlantafx.base.controls.SidebarHeader;
import atlantafx.base.controls.SidebarNav;
import atlantafx.base.controls.SidebarSection;
import atlantafx.base.controls.Spacer;
import atlantafx.spins.DoubleArcSpin;
import atlantafx.orders.scaffold.ui.AdminDialogs;
import atlantafx.orders.scaffold.ui.AdminFeedback;
import atlantafx.orders.scaffold.ui.AdminForms;
import atlantafx.orders.scaffold.ui.AdminImages;
import atlantafx.orders.scaffold.ui.AdminSurfaces;
import atlantafx.base.layout.DeckPane;
import atlantafx.base.layout.InputGroup;
import atlantafx.base.controls.Tab;
import atlantafx.base.controls.TabContextMenu;
import atlantafx.base.controls.TabLine;
import atlantafx.base.controls.TabMenuButton;
import atlantafx.base.controls.Tile;
import atlantafx.base.controls.ToggleLabel;
import atlantafx.base.controls.ToggleSwitch;
import io.github.aevorineon.atlantafxpuls.controls.*;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import javafx.animation.PauseTransition;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.util.Duration;

/** 与实际业务同一主题的控件验收台；交互使用隔离的样例数据。 */
public final class OrderDesignLab {
    private OrderDesignLab() {}

    public static Parent create(StackPane application) {
        var subtitle = OrderManagementApp.label("用于验证业务中不宜强行塞入主流程的控件。这里的操作不会修改商品、库存或订单。", "orders-muted");
        subtitle.setWrapText(true);
        var grid = new VBox(16, new VBox(5, OrderManagementApp.label("组件与验收", "orders-page-title"), subtitle),
            section("AtlantaFX · 导航与输入", stock()),
            section("Puls · 履约规则与录入", entry()),
            section("Puls · 阶段、凭证和汇总", data(application)),
            section("AtlantaFX / Puls · 反馈交互", feedback(application)));
        grid.getStyleClass().add("orders-lab");
        grid.setMinWidth(0);
        AdminSurfaces.page(grid);
        var scroll = AdminSurfaces.pageScroll(new ScrollPane(grid));
        scroll.setId("orders-design-lab");
        return scroll;
    }

    private static Node stock() {
        var home = new Breadcrumbs.BreadCrumbItem<>("工作区");
        var rule = new Breadcrumbs.BreadCrumbItem<>("仓储规则");
        home.getChildren().add(rule);
        var path = new Breadcrumbs<>(rule);
        var enabled = new ToggleSwitch("启用打包复核");
        var segments = new SegmentedControl(new ToggleLabel("供应商"), new ToggleLabel("零售渠道"));
        var tabs = new TabLine(new Tab("履约"), new Tab("售后"));
        tabs.getTabs().getFirst().setContextMenu(new TabContextMenu(new CaptionMenuItem("标签操作"), new MenuItem("本地示例")));
        tabs.setRightNode(new TabMenuButton(tabs));
        var field = new CustomTextField();
        field.setPromptText("仓库名称");
        field.setLeft(new Label("库"));
        var masked = new MaskTextField("9999-9999");
        masked.setPromptText("库位编号");
        var password = new PasswordTextField();
        password.setPromptText("仅示例，不保存密码");
        var planner = new atlantafx.base.controls.Calendar();
        var sidebar = new Sidebar<String>();
        sidebar.setHeader(new SidebarHeader<>("操作预览", null));
        sidebar.setFooter(new SidebarFooter<>("隔离数据", null));
        var group = new SidebarGroup<String>("常用");
        group.getItems().addAll(java.util.List.of(new SidebarNav<>("收货检查"), new SidebarNav<>("备货流程")));
        group.setExpanded(true);
        sidebar.getItems().addAll(java.util.List.of(new SidebarSection<>("仓库"), group));
        sidebar.setPrefSize(180, 220);
        var slate = new SelectableTextFlow(new Text("可复制的记录：演示工作区 / 下单后安排库存复核。"));
        var tile = new Tile("渠道偏好", "这些组件绑定到当前示例，不会写入业务。");
        tile.setAction(enabled);
        var primary = new StackPane(new Label("标准备货 · 按货位分拣"));
        var alternate = new StackPane(new Label("加急备货 · 先出急件"));
        primary.getStyleClass().add("orders-kpi");
        alternate.getStyleClass().add("orders-kpi");
        var deck = new DeckPane(primary, alternate);
        deck.setTopNode(primary);
        deck.setId("orders-lab-deck");
        deck.setPrefHeight(66);
        var regular = new Button("标准路线");
        var express = new Button("加急路线");
        express.setId("orders-lab-deck-express");
        regular.setOnAction(_ -> deck.setTopNode(primary));
        express.setOnAction(_ -> deck.setTopNode(alternate));
        var deckActions = new HBox(8, new Label("备货路径"), new Spacer(), regular, express);
        deckActions.setAlignment(Pos.CENTER_LEFT);
        var coupled = new InputGroup(new Label("电话"), masked);
        coupled.setId("orders-lab-input-group");
        return new VBox(8, path, tile, segments, tabs, new FlowPane(8, 8, field, coupled, password),
            deckActions, deck, new FlowPane(14, 8, sidebar, planner), slate);
    }

    private static Node entry() {
        var batch = AdminForms.create(new AdminForms.Layout(
            PulsForm.LabelPosition.LEFT, 100, PulsForm.Size.DEFAULT, false));
        var search = new Autocomplete();
        search.setSuggestions(List.of("前置库", "中心库", "退货库"));
        search.getEditor().setPromptText("输入仓库名");
        var zone = new Cascader<String>();
        zone.setOptions(List.of(new Cascader.Option<>("华东", "华东", List.of(
            new Cascader.Option<>("沪", "上海"), new Cascader.Option<>("苏", "苏州")))));
        var qty = new PulsInputNumber();
        qty.setValue(java.math.BigDecimal.valueOf(5));
        var tags = new PulsInputTag();
        tags.setAutomaticColors(true);
        tags.getTags().add("优先承运");
        var otp = new PulsInputOtp(4);
        var mention = new Mention();
        mention.setSuggestions(List.of("质检员", "验收组", "仓库主管"));
        var notes = new MentionArea();
        notes.setSuggestions(List.of("质检员", "验收组", "仓库主管"));
        notes.getEditor().setPromptText("输入 @ 添加新的接收人");
        var available = new Transfer<String>();
        available.setFilterable(true);
        available.getItems().setAll("仓库主管", "质检员", "承运人");
        var rate = new Rate();
        var upload = new Upload();
        upload.setDragEnabled(true);
        batch.addField("destination", "发货仓", search, () -> null);
        batch.addField("region", "配送区", zone, () -> null);
        batch.addField("quantity", "抽样数", qty, () -> null);
        batch.addField("tags", "标签", tags, () -> null);
        batch.addField("otp", "保险校验", otp, () -> null);
        batch.addField("mention", "责任人", mention, () -> null);
        batch.addField("notes", "质检备注", notes, () -> null);
        batch.addField("rate", "服务评分", rate, () -> null);
        batch.addField("upload", "本地凭证", upload, () -> null);
        return new VBox(12, batch, new Label("抄送人员"), available);
    }

    private static Node data(StackPane application) {
        var roles = new AvatarGroup();
        roles.getAvatars().setAll(new Avatar("采", 33), new Avatar("运", 33), new Avatar("审", 33));
        var priority = new Badge(new Label("待验耗材"));
        priority.setCount(3);
        priority.setTone(Badge.Tone.WARNING);
        var stat = new Statistic("样例明细数", 3);
        var deadline = new Countdown("模拟核验时限");
        var restart = new Button("重启 20 秒计时");
        restart.setOnAction(_ -> deadline.setDeadline(Instant.now().plusSeconds(20)));
        var steps = new Steps(Orientation.HORIZONTAL, List.of(new Steps.Step("创建", "已收件"),
            new Steps.Step("备货", "拍照留档"), new Steps.Step("发货", "更新物流")));
        steps.setProgress(1, false);
        var timeline = new Timeline();
        timeline.getEntries().setAll(List.of(new Timeline.Entry("09:00", "仓库确认", Badge.Tone.SUCCESS),
            new Timeline.Entry("09:30", "等待核验", Badge.Tone.WARNING)));
        var report = new AtlantaSpanReport(2, 2);
        report.setCells(List.of(new AtlantaSpanReport.Cell(0, 0, 1, 2, "本地交接摘要", true),
            new AtlantaSpanReport.Cell(1, 0, 1, 1, "仓库", false), new AtlantaSpanReport.Cell(1, 1, 1, 1, "A 区", false)));
        var description = new AtlantaDescriptions();
        description.setItems(List.of(new AtlantaDescriptions.Item("渠道", "示例渠道"),
            new AtlantaDescriptions.Item("配送区", "华东"), new AtlantaDescriptions.Item("策略", "先复核再发货")));
        var image = synthetic();
        var preview = new Button("打开演示凭证");
        preview.setOnAction(_ -> AdminImages.preview(application, image, "本地生成凭证"));
        var crop = new ImageCropPane();
        crop.setSource(image);
        var decorated = Borders.wrap(new Label("描述和凭证只使用本机素材")).lineBorder().padding(8).build().build();
        return new VBox(11, new FlowPane(13, 9, roles, priority, stat, deadline, restart), description,
            report, steps, timeline, decorated, preview, crop);
    }

    private static Node feedback(StackPane application) {
        var message = new Message("业务说明", "此处的反馈不会调用远程系统。");
        var inline = new Notification("可以为全部 13 套主题检查此通知。");
        var spin = DoubleArcSpin.create();
        var showPopover = new Button("查看交付提示");
        var popover = new Popover(new Label("在备货区检查商品编号。"));
        showPopover.setOnAction(_ -> popover.show(showPopover));
        var modalHost = new StackPane();
        var modal = new ModalPane();
        modal.getStyleClass().add("orders-modal");
        var modalButton = new Button("打开本地操作面板");
        modalButton.setId("orders-lab-modal-open");
        var detail = new Label("模态层使用原版 AtlantaFX，标题、正文与操作区由脚手架统一布局。");
        detail.setWrapText(true);
        var modalBox = AdminDialogs.modal(modal, "本地操作面板", detail, null, 360);
        AdminDialogs.closeButton(modalBox).setId("orders-lab-modal-close");
        modalButton.setOnAction(_ -> AdminDialogs.show(modal, modalBox));
        modalHost.setMinHeight(165);
        modalHost.getChildren().addAll(modalButton, modal);
        var confirm = new Button("检查气泡");
        confirm.setOnAction(_ -> AdminFeedback.popconfirm(confirm, "确认已完成质量抽检？", popup ->
            popup.setConfirmText("确认")));
        var tour = new Button("定位到气泡按钮");
        tour.setOnAction(_ -> new Tour(List.of(new Tour.Stop(confirm, "先验商品", "通过按钮查看本地气泡确认"))).start());
        var box = new Button("验证消息框");
        box.setOnAction(_ -> AdminFeedback.confirm(application, "操作确认", "确认继续检查，不会写入数据。")
            .result().thenAccept(result -> AdminFeedback.notify(application, "消息框动作",
                result.action().name(), PulsNotification.Tone.INFO)));
        var notification = new Button("显示应用内通知");
        notification.setOnAction(_ -> AdminFeedback.notify(application, "工作台示例",
            "这是一条本地通知。", PulsNotification.Tone.INFO));
        var toast = new Button("显示轻提示");
        toast.setOnAction(_ -> AdminFeedback.message(application, "凭证已核验",
            PulsMessageToast.Tone.SUCCESS, PulsMessageToast.Position.BOTTOM_CENTER, Duration.seconds(2)));
        var tray = new Button("显示桌面通知");
        tray.setOnAction(_ -> new PlusTrayNotification(application.getScene().getWindow(), "商品订单管理",
            "本地工作区的示例通知", PulsNotification.Tone.INFO).showFor(Duration.seconds(3)));
        var loading = new Button("模拟整窗重新加载");
        loading.setOnAction(_ -> AdminFeedback.trackLoading(application, "校验工作区…", () -> {
            var complete = new CompletableFuture<Void>();
            var timer = new PauseTransition(Duration.millis(1100));
            timer.setOnFinished(event -> complete.complete(null));
            timer.play();
            return complete;
        }));
        return new VBox(10, message, inline, spin, new FlowPane(8, 8, showPopover, confirm, tour, box,
            notification, toast, tray, loading), modalHost);
    }

    private static WritableImage synthetic() {
        var image = new WritableImage(160, 88);
        for (int y = 0; y < 88; y++) for (int x = 0; x < 160; x++)
            image.getPixelWriter().setColor(x, y, Color.hsb(192 + x * .30, .35, .50 + y / 290d));
        return image;
    }

    private static Node section(String title, Node content) {
        return AdminSurfaces.panel(new VBox(12, OrderManagementApp.label(title, "orders-section"), content));
    }
}
