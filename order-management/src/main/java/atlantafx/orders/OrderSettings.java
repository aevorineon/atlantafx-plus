/* SPDX-License-Identifier: MIT */
package atlantafx.orders;

import atlantafx.orders.scaffold.access.AccessDeniedException;
import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.access.OrderDemoProfiles;
import atlantafx.orders.scaffold.access.PermissionView;
import atlantafx.orders.scaffold.ui.AdminSurfaces;
import static atlantafx.orders.scaffold.access.OrderAccess.*;
import atlantafx.base.controls.CustomTextField;
import atlantafx.base.controls.Popover;
import atlantafx.base.controls.SegmentedControl;
import atlantafx.base.controls.Tile;
import atlantafx.base.controls.ToggleLabel;
import atlantafx.base.controls.ToggleSwitch;
import atlantafx.base.layout.InputGroup;
import atlantafx.base.theme.Styles;
import atlantafx.base.theme.Theme;
import io.github.aevorineon.atlantafxpuls.controls.Avatar;
import io.github.aevorineon.atlantafxpuls.controls.Badge;
import io.github.aevorineon.atlantafxpuls.controls.BubblePlacement;
import io.github.aevorineon.atlantafxpuls.controls.ImageCropPane;
import io.github.aevorineon.atlantafxpuls.controls.MessageBox;
import io.github.aevorineon.atlantafxpuls.controls.PlusTrayNotification;
import io.github.aevorineon.atlantafxpuls.controls.Popconfirm;
import io.github.aevorineon.atlantafxpuls.controls.PulsMessageToast;
import io.github.aevorineon.atlantafxpuls.controls.PulsNotification;
import io.github.aevorineon.atlantafxpuls.controls.Tour;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;
import java.util.prefs.BackingStoreException;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.scene.image.Image;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.util.Duration;
import javafx.util.StringConverter;

/** 承载正在编辑的偏好草稿，仅在保存后影响下一次启动和业务通知。 */
final class OrderSettings {
    private static final String CSS = Objects.requireNonNull(OrderSettings.class.getResource("order-settings.css")).toExternalForm();
    private static final PseudoClass INVALID = PseudoClass.getPseudoClass("invalid");

    private final OrderPreferences.Store store;
    private final AccessSession access;
    private final List<Theme> themes;
    private final Path data;
    private final Consumer<OrderPreferences> apply;
    private final Consumer<Theme> preview;
    private final Runnable reload;

    OrderSettings(OrderPreferences.Store store, List<Theme> themes, Path data, Consumer<OrderPreferences> apply,
                  Consumer<Theme> preview, Runnable reload) {
        this(store, themes, data, apply, preview, reload, new AccessSession(OrderDemoProfiles.Profile.DEMO_ADMIN.principal()));
    }

    OrderSettings(OrderPreferences.Store store, List<Theme> themes, Path data, Consumer<OrderPreferences> apply,
                  Consumer<Theme> preview, Runnable reload, AccessSession access) {
        this.access = Objects.requireNonNull(access);
        this.store = Objects.requireNonNull(store);
        this.themes = List.copyOf(themes);
        this.data = Objects.requireNonNull(data);
        this.apply = Objects.requireNonNull(apply);
        this.preview = Objects.requireNonNull(preview);
        this.reload = Objects.requireNonNull(reload);
    }

    Node view() { return new Editor().page; }

    private final class Editor {
        final BorderPane page = new BorderPane();
        final Label status = new Label();
        final Label display = new Label();
        final Label role = new Label();
        final Avatar avatar = new Avatar("", 56);
        final Button chooseAvatar = button("选择图片", Styles.BUTTON_OUTLINED, "orders-profile-avatar-change");
        final Button removeAvatar = button("移除", Styles.FLAT, "orders-profile-avatar-remove");
        final Label avatarHint = muted("支持 PNG、JPEG（不超过 4 MiB）。也可以拖入一张本地图片。");
        AvatarPhoto photo;
        Image photoPreview;
        MessageBox.Session cropSession;
        long importGeneration;
        boolean importing;
        final Badge edits = new Badge(new Label("资料预览"));
        final CustomTextField name = field("orders-profile-name", "如：王小明", 28);
        final CustomTextField team = field("orders-profile-team", "如：华东仓 · 运营", 36);
        final ComboBox<Theme> theme = new ComboBox<>();
        final ComboBox<OrderPreferences.LandingPage> home = new ComboBox<>();
        final ToggleLabel roomy = new ToggleLabel("标准");
        final ToggleLabel narrow = new ToggleLabel("紧凑");
        final SegmentedControl density = new SegmentedControl(roomy, narrow);
        final ToggleSwitch desktop = new ToggleSwitch();
        final Button help = button("设置引导", Styles.FLAT, "orders-settings-help");
        final Button save = button("保存设置", Styles.ACCENT, "orders-settings-save");
        final Button discard = button("放弃更改", Styles.FLAT, "orders-settings-discard");
        final Button restore = button("恢复默认", Styles.BUTTON_OUTLINED, "orders-settings-reset");
        final ScrollPane scroll = new ScrollPane();
        final Popconfirm reset = new Popconfirm("恢复个人资料和界面偏好？不会改动商品、库存或订单。");
        final Tour tour;
        Popover helpPopover;
        PlusTrayNotification desktopExample;
        boolean initialized;
        boolean restoring;

        Editor() {
            page.setId("orders-personal-settings");
            page.getStyleClass().add("orders-personal-page");
            page.getStylesheets().add(CSS);

            Label header = OrderManagementApp.label("个人设置", "orders-page-title");
            var lead = new VBox(3, header, muted("设置本机的个人资料、启动页面、界面和通知。没有登录账号或远程同步。"));
            HBox.setHgrow(lead, Priority.ALWAYS);
            var headerBar = AdminSurfaces.heading(new HBox(12, lead, help));
            headerBar.setAlignment(Pos.CENTER_LEFT);
            headerBar.getStyleClass().add("orders-profile-heading");
            page.setTop(headerBar);

            theme.setId("orders-theme-select");
            theme.setAccessibleText("界面主题");
            theme.setMaxWidth(Double.MAX_VALUE);
            theme.getItems().setAll(themes);
            theme.setConverter(new StringConverter<>() {
                @Override public String toString(Theme value) { return value == null ? "" : value.getName(); }
                @Override public Theme fromString(String value) { throw new UnsupportedOperationException(); }
            });
            home.setId("orders-settings-home");
            home.setAccessibleText("启动页");
            home.getItems().setAll(OrderPreferences.LandingPage.values());
            home.setMaxWidth(Double.MAX_VALUE);
            density.setId("orders-settings-density");
            density.setAccessibleText("侧栏布局密度");
            roomy.setId("orders-settings-density-standard");
            narrow.setId("orders-settings-density-compact");
            desktop.setId("orders-settings-desktop");
            desktop.setAccessibleText("桌面状态通知");
            edits.setId("orders-settings-unsaved");
            edits.setTone(Badge.Tone.WARNING);
            edits.setDot(true);
            edits.setHidden(true);
            avatar.setId("orders-profile-avatar");
            avatar.setMouseTransparent(true);
            display.getStyleClass().add(Styles.TEXT_BOLD);
            display.setWrapText(true);
            role.getStyleClass().add("orders-muted");
            role.setWrapText(true);
            role.setId("orders-profile-team-preview");
            var demoRole = muted("");
            demoRole.setId("orders-profile-session");
            demoRole.textProperty().bind(javafx.beans.binding.Bindings.createStringBinding(() -> {
                var principal = access.principal();
                return principal == null ? "无本机演示身份" : "本机演示身份：" + principal.displayName();
            }, access.principalProperty()));
            var identity = new VBox(3, display, role, demoRole);
            identity.setMinWidth(0);
            HBox.setHgrow(identity, Priority.ALWAYS);
            var previewRow = new HBox(12, avatar, identity, edits);
            previewRow.setAlignment(Pos.CENTER_LEFT);
            previewRow.getStyleClass().add("orders-profile-preview");
            chooseAvatar.setAccessibleText("选择本地头像图片");
            removeAvatar.setAccessibleText("移除个人头像");
            chooseAvatar.setOnAction(event -> choosePhoto());
            removeAvatar.setOnAction(event -> {
                if (!access.allows(SETTINGS_WRITE.capability())) return;
                setPhoto(null);
                changed();
                showStatus("头像将在保存设置后移除。", false);
            });
            previewRow.setOnDragOver(event -> {
                if (access.allows(SETTINGS_WRITE.capability()) && !importing && cropSession == null && event.getDragboard().hasFiles()
                    && event.getDragboard().getFiles().size() == 1) event.acceptTransferModes(TransferMode.COPY);
                event.consume();
            });
            previewRow.setOnDragDropped(event -> {
                var files = event.getDragboard().getFiles();
                boolean accepted = access.allows(SETTINGS_WRITE.capability()) && !importing && cropSession == null && files.size() == 1;
                if (accepted) importPhoto(files.getFirst().toPath());
                event.setDropCompleted(accepted);
                event.consume();
            });
            previewRow.setId("orders-profile-avatar-drop");
            var avatarActions = new FlowPane(8, 5, chooseAvatar, removeAvatar);
            avatarActions.setAlignment(Pos.CENTER_LEFT);
            var profile = card("个人资料", new VBox(12, previewRow, avatarActions, avatarHint,
                fieldRow("显示名称", name, "会显示在工作台侧栏。最多 28 个字符。"),
                fieldRow("团队或岗位", team, "选填，仅作资料说明。最多 36 个字符。")));

            var themeInfo = button("主题说明", Styles.BUTTON_OUTLINED, "orders-settings-theme-info");
            HBox.setHgrow(theme, Priority.ALWAYS);
            var themeGroup = new InputGroup(theme, themeInfo);
            themeInfo.setOnAction(event -> {
                if (helpPopover == null) {
                    var detail = new VBox(6, new Label("13 套主题"),
                        muted("包含 AtlantaFX 的 7 套主题和 6 套工作台主题。同一主题会同时应用到 AtlantaFX 与 Puls 控件；切换后请保存。"));
                    detail.getStyleClass().add("orders-profile-popover");
                    detail.setPrefWidth(275);
                    helpPopover = new Popover(detail);
                    helpPopover.getRoot().getStylesheets().add(CSS);
                    helpPopover.setDetachable(false);
                    helpPopover.setCloseButtonEnabled(false);
                    helpPopover.setAutoHide(true);
                }
                if (helpPopover.isShowing()) helpPopover.hide();
                else helpPopover.show(themeInfo);
            });

            var appearance = card("外观与启动", new VBox(12,
                fieldRow("界面主题", themeGroup, "所选主题即时预览；放弃更改或切换页面时恢复已保存的主题。"),
                fieldRow("侧栏布局密度", density, "保存后紧凑模式会缩小导航区。"),
                fieldRow("启动页", home, "下次打开工作台时生效。")));

            var noticeSwitch = new Tile("桌面状态通知", "开启后，业务状态可用应用的桌面浮层提醒。不使用系统账户，也不会发送到外部。");
            noticeSwitch.setAction(desktop);
            var testNotice = button("试发本地通知", Styles.BUTTON_OUTLINED, "orders-settings-notification-test");
            testNotice.setOnAction(event -> testNotification());
            var feedback = card("通知偏好", new VBox(10, noticeSwitch,
                muted("预览按当前开关显示一条测试提示，不发送任何订单数据。"),
                testNotice));

            var file = new Label(data.toString());
            file.setWrapText(true);
            file.getStyleClass().add("orders-data-path");
            var refresh = button("重新读取工作区", Styles.BUTTON_OUTLINED, "orders-settings-reload");
            refresh.setOnAction(event -> {
                if (dirty()) {
                    var confirm = new Popconfirm("重新读取会丢弃未保存的个人设置，继续吗？");
                    confirm.setConfirmText("读取");
                    confirm.setOnConfirm(() -> {
                        load();
                        preview.accept(theme.getValue());
                        reload.run();
                    });
                    confirm.show(refresh);
                } else reload.run();
            });
            var local = card("本地数据", new VBox(10, file, refresh, muted("个人偏好单独保存；恢复默认不会删除此文件。")));
            var body = AdminSurfaces.page(new VBox(16, profile, appearance, feedback, local));
            body.getStyleClass().add("orders-profile-body");
            body.setMinWidth(0);
            scroll.setContent(body);
            AdminSurfaces.pageScroll(scroll);
            scroll.setId("orders-settings-scroll");
            scroll.getStyleClass().add("orders-profile-scroll");
            page.setCenter(scroll);

            status.setId("orders-settings-status");
            status.setWrapText(true);
            status.getStyleClass().add("orders-settings-status");
            var writable = access.allowedBinding(SETTINGS_WRITE.capability());
            for (var input : List.of(name, team, theme, home, density, desktop))
                input.disableProperty().bind(writable.not());
            for (var action : List.of(save, restore, discard, avatarActions))
                PermissionView.showWhen(action,access,SETTINGS_WRITE.capability());
            var actions = new FlowPane(8, 6, restore, discard, save);
            actions.setAlignment(Pos.CENTER_RIGHT);
            var footer = AdminSurfaces.footer(new VBox(5, status, actions));
            footer.getStyleClass().add("orders-profile-footer");
            actions.managedProperty().bind(writable);
            actions.visibleProperty().bind(writable);
            status.managedProperty().bind(status.textProperty().isNotEmpty());
            status.visibleProperty().bind(status.managedProperty());
            page.setBottom(footer);

            reset.setConfirmText("恢复");
            reset.setConfirmTone(Popconfirm.ButtonTone.WARNING);
            reset.setPlacement(BubblePlacement.ABOVE);
            reset.setOnConfirm(() -> persist(store.defaults(), true));
            restore.setOnAction(event -> {
                if (access.allows(SETTINGS_WRITE.capability())) reset.show(restore);
            });
            discard.setOnAction(event -> {
                load();
                preview.accept(theme.getValue());
                showStatus("已放弃未保存的更改。", false);
            });
            save.setOnAction(event -> save());

            tour = new Tour(List.of(new Tour.Stop(header, "设置属于本机", "此处只管理个人偏好。商品和订单数据不会改变。"),
                new Tour.Stop("界面主题与通知", "主题可立即预览，桌面状态通知可先试发，再决定是否启用。"),
                new Tour.Stop(save, "保存后才会生效", "点击「保存设置」后会保留到下次运行；离开页面不会自动保存。")));
            tour.setModal(true);
            help.setOnAction(event -> tour.start(help));
            page.sceneProperty().addListener((obs, oldScene, scene) -> {
                if (scene != null) {
                    // 分段控件的原始皮肤首次构造时会选中第一项；在皮肤就绪后回填。
                    page.applyCss();
                    load();
                    initialized = true;
                } else if (oldScene != null) {
                    initialized = false;
                    cancelAvatarEditor();
                    reset.dismiss();
                    tour.dismiss();
                    if (helpPopover != null) helpPopover.hide();
                    if (desktopExample != null) desktopExample.close();
                    if (theme.getValue() != null && !theme.getValue().getName().equals(store.current().theme())) {
                        preview.accept(lookupTheme(store.current().theme()));
                    }
                }
            });
            name.textProperty().addListener((obs, old, text) -> changed());
            team.textProperty().addListener((obs, old, text) -> changed());
            theme.valueProperty().addListener((obs, old, selected) -> {
                if (initialized && !restoring && selected != null) preview.accept(selected);
                changed();
            });
            home.valueProperty().addListener((obs, old, selected) -> changed());
            density.getToggleGroup().selectedToggleProperty().addListener((obs, old, selected) -> changed());
            desktop.selectedProperty().addListener((obs, old, selected) -> changed());
            load();
        }

        private void load() {
            restoring = true;
            try {
                var value = store.current();
                cancelAvatarEditor();
                setPhoto(value.avatarPhoto());
                name.setText(value.displayName());
                team.setText(value.team());
                theme.setValue(lookupTheme(value.theme()));
                home.setValue(value.landingPage());
                density.getToggleGroup().selectToggle(value.compact() ? narrow : roomy);
                desktop.setSelected(value.desktopNotifications());
            } finally {
                restoring = false;
            }
            changed();
            showStatus(store.storageWarning(), store.storageWarning() != null);
        }

        private Theme lookupTheme(String name) {
            return themes.stream().filter(t -> t.getName().equals(name)).findFirst().orElseThrow();
        }

        private boolean dirty() {
            try { return !draft().equals(store.current()); }
            catch (IllegalArgumentException | NullPointerException ex) { return true; }
        }

        private OrderPreferences draft() {
            return new OrderPreferences(name.getText(), team.getText(), theme.getValue().getName(),
                narrow.isSelected(), desktop.isSelected(), home.getValue(), photo);
        }

        private void changed() {
            if (restoring) return;
            String raw = name.getText().strip();
            avatar.setInitials(OrderPreferences.initials(raw));
            avatar.setImage(photoPreview);
            avatar.setAccessibleText(raw.isEmpty() ? "个人头像预览" : "个人头像预览：" + raw);
            chooseAvatar.setDisable(importing);
            chooseAvatar.setText(photo == null ? "选择图片" : "更换图片");
            removeAvatar.setVisible(photo != null);
            removeAvatar.setManaged(photo != null);
            removeAvatar.setDisable(importing);
            display.setText(raw.isEmpty() ? "未填写显示名称" : raw);
            role.setText(team.getText().isBlank() ? "尚未填写团队或岗位" : team.getText().strip());
            edits.setHidden(!dirty());
            discard.setDisable(!dirty());
            name.pseudoClassStateChanged(INVALID, false);
            team.pseudoClassStateChanged(INVALID, false);
        }

        private void setPhoto(AvatarPhoto next) {
            if (!Objects.equals(next, photo)) {
                photo = next;
                photoPreview = next == null ? null : next.image();
            }
        }

        private void cancelAvatarEditor() {
            importGeneration++;
            importing = false;
            if (cropSession != null) {
                var old = cropSession;
                cropSession = null;
                old.close();
            }
        }

        private void choosePhoto() {
            if (page.getScene() == null || importing || cropSession != null) return;
            var chooser = new FileChooser();
            chooser.setTitle("选择本地头像");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG、JPEG 图片",
                "*.png", "*.jpg", "*.jpeg", "*.PNG", "*.JPG", "*.JPEG"));
            var file = chooser.showOpenDialog(page.getScene().getWindow());
            if (file != null) importPhoto(file.toPath());
        }

        private void importPhoto(Path source) {
            if (!access.allows(SETTINGS_WRITE.capability())) return;
            if (page.getScene() == null || importing || cropSession != null) return;
            long token = ++importGeneration;
            importing = true;
            changed();
            showStatus("正在读取本地头像…", false);
            CompletableFuture.supplyAsync(() -> {
                try {
                    return ProductImageCodec.normalize(source);
                } catch (IOException failure) {
                    throw new CompletionException(failure);
                }
            }).whenComplete((image, failure) -> Platform.runLater(() -> {
                if (token != importGeneration || page.getScene() == null) return;
                importing = false;
                changed();
                if (failure != null) {
                    showStatus("无法读取头像。请选择 4 MiB 以内的有效 PNG 或 JPEG 图片。", true);
                    return;
                }
                cropPhoto(image);
            }));
        }

        private void cropPhoto(byte[] normalized) {
            if (!(page.getScene().getRoot() instanceof StackPane overlayOwner)) return;
            var editor = new ImageCropPane();
            editor.setId("orders-profile-avatar-crop");
            editor.setSource(new Image(new ByteArrayInputStream(normalized)));
            var message = new Label("调整用于头像的正方形区域。取消不会改变当前头像。");
            message.setWrapText(true);
            var content = new VBox(8, editor, message);
            content.setPrefWidth(350);
            long token = importGeneration;
            AvatarPhoto[] selected = new AvatarPhoto[1];
            cropSession = MessageBox.show(overlayOwner, new MessageBox.Options()
                .title("裁剪个人头像").content(_ -> content)
                .customClass("orders-avatar-crop-dialog")
                .closeOnClickModal(false).showCancelButton(true)
                .cancelButtonText("取消").confirmButtonText("使用此头像")
                .confirmButtonClass("orders-avatar-crop-apply")
                .cancelButtonClass("orders-avatar-crop-cancel")
                .beforeClose(attempt -> {
                    if (attempt.action() != MessageBox.Action.CONFIRM) {
                        return CompletableFuture.completedFuture(MessageBox.Decision.allow());
                    }
                    try {
                        selected[0] = AvatarPhoto.crop(normalized, editor.selection());
                        return CompletableFuture.completedFuture(MessageBox.Decision.allow());
                    } catch (IOException | RuntimeException error) {
                        return CompletableFuture.completedFuture(MessageBox.Decision.reject("无法生成头像，请重新选择或裁剪。"));
                    }
                }));
            cropSession.result().thenAccept(result -> {
                if (token != importGeneration || page.getScene() == null) return;
                cropSession = null;
                if (result.action() == MessageBox.Action.CONFIRM && selected[0] != null) {
                    setPhoto(selected[0]);
                    changed();
                    showStatus("头像已选好；保存设置后更新侧栏。", false);
                } else {
                    showStatus(null, false);
                }
            });
        }

        private void save() {
            if (importing) {
                showStatus("正在读取头像，请稍候再保存。", false);
                return;
            }
            if (!validate(name, 28, "显示名称", true) || !validate(team, 36, "团队或岗位", false)) return;
            if (theme.getValue() == null || home.getValue() == null) {
                showStatus("请选择主题和启动页。", true);
                return;
            }
            persist(draft(), false);
        }

        private boolean validate(TextField input, int max, String label, boolean required) {
            try {
                OrderPreferences.clean(input.getText(), max, label, required);
                return true;
            } catch (IllegalArgumentException error) {
                showStatus(error.getMessage(), true);
                input.pseudoClassStateChanged(INVALID, true);
                scroll.setVvalue(0);
                input.requestFocus();
                return false;
            }
        }

        private void persist(OrderPreferences next, boolean resetDefaults) {
            try {
                access.require(SETTINGS_WRITE.capability());
                store.save(next);
            } catch (AccessDeniedException error) {
                showStatus("当前演示角色没有修改个人设置的权限。", true);
                return;
            } catch (BackingStoreException error) {
                showStatus("未能保存个人设置，请检查系统偏好存储权限后重试。", true);
                return;
            }
            apply.accept(next);
            load();
            String message = resetDefaults ? "已恢复默认个人设置。" : "个人设置已保存。";
            if (!store.isPersistent()) message = "设置仅在本次运行有效。";
            showStatus(message, false);
            PulsMessageToast.show(save, message, PulsMessageToast.Tone.SUCCESS,
                PulsMessageToast.Position.TOP_CENTER, Duration.seconds(2.6));
        }

        private void showStatus(String message, boolean error) {
            status.setText(message != null ? message : access.allows(SETTINGS_WRITE.capability())
                ? "" : "当前为只读模式。可以查看个人设置，但不能保存变更。");
            status.pseudoClassStateChanged(INVALID, error);
        }

        private void testNotification() {
            if (page.getScene() == null) return;
            if (desktopExample != null) desktopExample.close();
            if (desktop.isSelected()) {
                var example = new PlusTrayNotification(page.getScene().getWindow(), "桌面通知测试",
                    "这是本地预览，不包含业务数据。", PulsNotification.Tone.INFO);
                desktopExample = example;
                example.setOnDismissed(_ -> {
                    if (desktopExample == example) desktopExample = null;
                });
                example.showFor(Duration.seconds(3));
            } else if (page.getScene().getRoot() instanceof StackPane root) {
                PulsNotification.install(root).show("应用内通知测试", "这是本地预览，不包含业务数据。");
            }
        }
    }

    private static CustomTextField field(String id, String prompt, int max) {
        var field = new CustomTextField();
        field.setId(id);
        field.setPromptText(prompt);
        field.setMaxWidth(Double.MAX_VALUE);
        field.setTextFormatter(new TextFormatter<String>(change -> change.getControlNewText().codePointCount(
            0, change.getControlNewText().length()) <= max ? change : null));
        return field;
    }

    private static Region fieldRow(String title, Region control, String hint) {
        var label = new Label(title);
        label.getStyleClass().add(Styles.TEXT_BOLD);
        if (control instanceof InputGroup group) label.setLabelFor(group.getChildren().getFirst());
        else label.setLabelFor(control);
        return new VBox(5, label, control, muted(hint));
    }

    private static Region card(String title, Node content) {
        var card = AdminSurfaces.panel(new VBox(12, OrderManagementApp.label(title, "orders-section"), content));
        card.getStyleClass().add("orders-profile-card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private static Label muted(String text) {
        var label = OrderManagementApp.label(text, "orders-muted");
        label.setWrapText(true);
        return label;
    }

    private static Button button(String label, String style, String id) {
        var result = new Button(label);
        result.getStyleClass().add(style);
        result.setId(id);
        return result;
    }
}
