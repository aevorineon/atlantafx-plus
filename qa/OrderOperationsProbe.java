/* SPDX-License-Identifier: MIT */
import atlantafx.base.controls.Calendar;
import atlantafx.base.controls.TabLine;
import atlantafx.base.controls.ToggleLabel;
import atlantafx.base.controls.ToggleSwitch;
import atlantafx.orders.OrderManagementApp;
import atlantafx.orders.domain.OperationsStore;
import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.domain.OrderStore.Status;
import io.github.aevorineon.atlantafxpuls.controls.Countdown;
import io.github.aevorineon.atlantafxpuls.controls.PulsForm;
import io.github.aevorineon.atlantafxpuls.controls.PulsInputOtp;
import io.github.aevorineon.atlantafxpuls.controls.Rate;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyCombination;
import javafx.stage.Stage;
import javafx.stage.Window;

/** 从实际订单应用入口进入运营页面；所有事务均由已显示的业务控件触发。 */
public final class OrderOperationsProbe {
    private static Parent root;
    private static Stage stage;

    public static void main(String[] args) throws Exception {
        var directory = Files.createTempDirectory("operations-probe");
        var file = directory.resolve("workspace.dat");
        System.setProperty("puls.orders.file", file.toString());
        System.setProperty("java.util.prefs.userRoot", directory.resolve("prefs").toString());
        boolean desktop = args.length > 1 && args[1].equals("desktop");
        System.setProperty("puls.orders.theme", args.length == 0 ? "Primer Light" : args[0]);
        var fixtures = OrderStore.open(file);
        var weekly = fixtures.createDraft("本地待交接", "", Map.of("WRIST-001", 1));
        fixtures.transition(weekly.id(), Status.CONFIRMED);
        var complete = fixtures.createDraft("本地待回访", "", Map.of("CABLE-003", 1));
        fixtures.transition(complete.id(), Status.CONFIRMED);
        fixtures.transition(complete.id(), Status.SHIPPED);
        fixtures.transition(complete.id(), Status.COMPLETED);
        var operations = new OperationsStore(fixtures);
        var before = Files.readAllBytes(file);

        Platform.setImplicitExit(false);
        Platform.startup(() -> {});
        try {
            fx(() -> {
                stage = new Stage();
                new OrderManagementApp().start(stage);
                root = stage.getScene().getRoot();
                if (desktop) {
                    stage.getScene().getAccelerators().get(KeyCombination.keyCombination("Shortcut+Comma")).run();
                    layout();
                    find("orders-settings-desktop", ToggleSwitch.class).setSelected(true);
                    find("orders-settings-save", Button.class).fire();
                }
                stage.getScene().getAccelerators().get(KeyCombination.keyCombination("Shortcut+4")).run();
                layout();
                check(find("operations-view", ScrollPane.class).isVisible(), "工作台实际路由");
                var queue = find("operations-queue", TableView.class);
                check(queue.getItems().size() == 1, "只有已确认订单显示于待发货队列");
                queue.getSelectionModel().select(0);
                layout();
                var form = all("puls-form", PulsForm.class);
                var save = find("operations-schedule-save", Button.class);
                save.fire();
                check(form.getErrors().containsKey("worker"), "必填校验阻止空排期");
                check(operations.snapshot().isEmpty(), "空排期不写入");

                find("operations-worker", TextField.class).setText("张仓管");
                find("operations-station", TextField.class).setText("001-023");
                @SuppressWarnings("unchecked")
                var priority = (ComboBox<OperationsStore.Priority>) find("operations-priority", ComboBox.class);
                priority.setValue(OperationsStore.Priority.URGENT);
                var date = LocalDate.now().plusDays(1);
                find("operations-schedule-date", DatePicker.class).setValue(date);
                save.fire();
                layout();
                var plan = operations.snapshot().get(weekly.id()).plan();
                check(plan.date().equals(date) && plan.station().equals("001-023") && plan.worker().equals("张仓管"),
                    "真实安排含负责人、库位、日期");
                check(find("operations-deadline", Countdown.class).getDeadline()
                    .equals(plan.deadline(java.time.ZoneId.systemDefault())), "倒计时连接已保存的截止日期");
                var calendar = find("operations-calendar", Calendar.class);
                find("operations-filter-date", ToggleLabel.class).setSelected(true);
                check(queue.getItems().isEmpty(), "筛选其他日期排除订单");
                calendar.setValue(date);
                layout();
                check(queue.getItems().size() == 1, "日历选中履约日看到已保存订单");
                check(calendar.lookupAll(".day-cell").stream().anyMatch(node -> node.getPseudoClassStates().stream()
                    .anyMatch(pseudo -> pseudo.getPseudoClassName().equals("has-operations-work"))), "已保存日期获日历标记");

                queue.getSelectionModel().select(0);
                find("operations-copy-slip", Button.class).fire();
                check(Clipboard.getSystemClipboard().getString().contains(weekly.id()), "剪贴板包含真实拣货单");
                var otp = find("operations-label-suffix", PulsInputOtp.class);
                String suffix = OperationsStore.handoffSuffix(weekly);
                otp.setCode(suffix.equals("0000") ? "0001" : "0000");
                find("operations-handoff", Button.class).fire();
                check(operations.snapshot().get(weekly.id()).plan().verifiedAt() == null, "错误标签不能完成交接");
                check(!windowTrayVisible(), "错误标签不会触发桌面成功通知");
                otp.setCode(suffix);
                find("operations-handoff", Button.class).fire();
                layout();
                check(operations.snapshot().get(weekly.id()).plan().verifiedAt() != null, "实际交接保存成功");
                check(windowTrayVisible() == desktop, "交接写入后按个人偏好选择通知路线");

                var tabs = find("operations-tabs", TabLine.class);
                tabs.getSelectionModel().select(1);
                layout();
                check(queue.getItems().size() == 1, "只有已完成订单显示于回访队列");
                queue.getSelectionModel().select(0);
                layout();
                @SuppressWarnings("unchecked")
                var outcome = (ComboBox<OperationsStore.Outcome>) find("operations-review-outcome", ComboBox.class);
                outcome.setValue(OperationsStore.Outcome.REACHED);
                find("operations-review-save", Button.class).fire();
                check(operations.snapshot().get(complete.id()) == null, "无评价时不能保存已回访");
                var rating = find("operations-review-rating", Rate.class);
                ((Button) rating.getChildren().get(3)).fire();
                check(rating.getValue() == 4.0, "真实评分按键录入");
                find("operations-review-note", TextArea.class).setText("包装完整，满意");
                find("operations-review-save", Button.class).fire();
                check(operations.snapshot().get(complete.id()).review().rating() == 4, "真实回访已保存");
                find("operations-refresh", Button.class).fire();
                return null;
            });
            boolean refreshed = false;
            for (int tries = 0; tries < 30 && !refreshed; tries++) {
                Thread.sleep(60);
                refreshed = fx(() -> !find("operations-refresh", Button.class).isDisabled());
            }
            check(refreshed, "异步刷新完成并解除遮罩");
            var reopened = new OperationsStore(OrderStore.open(file));
            check(reopened.snapshot().get(weekly.id()).plan().verifiedAt() != null, "交接记录重开仍存在");
            check(reopened.snapshot().get(complete.id()).review().note().equals("包装完整，满意"), "回访重开仍存在");
            check(java.util.Arrays.equals(before, Files.readAllBytes(file)), "整个运营工作流不改订单/库存快照");
            System.out.println("ORDER OPERATIONS PASS: real app route, invalid form, named plan, marked calendar, selected date, actual cutoff, real clipboard, rejected/matching label, " +
                (desktop ? "desktop" : "in-window") + " notification policy, saved Rate + review, async reload, restart, order bytes unchanged.");
        } finally {
            fx(() -> { for (Window window : java.util.List.copyOf(Window.getWindows())) window.hide(); return null; });
            Platform.exit();
        }
    }

    private static <T> T fx(Callable<T> work) throws Exception {
        var task = new FutureTask<>(work);
        Platform.runLater(task);
        return task.get(20, TimeUnit.SECONDS);
    }

    private static void layout() { root.applyCss(); root.layout(); }

    private static <T> T find(String id, Class<T> type) {
        var node = root.lookup("#" + id);
        check(type.isInstance(node), "缺少控件：" + id);
        return type.cast(node);
    }

    private static <T> T all(String cls, Class<T> type) {
        var node = root.lookupAll("." + cls).stream().filter(type::isInstance).findFirst().orElse(null);
        check(node != null, "缺少表单：" + cls);
        return type.cast(node);
    }

    private static void check(boolean expected, String label) {
        if (!expected) throw new AssertionError(label);
    }

    private static boolean windowTrayVisible() {
        return Window.getWindows().stream().anyMatch(window -> window instanceof Stage notification
            && notification != stage && notification.isShowing() && "订单交接复核".equals(notification.getTitle()));
    }
}
