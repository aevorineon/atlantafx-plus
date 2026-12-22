/* SPDX-License-Identifier: MIT */

import atlantafx.base.theme.PrimerLight;
import atlantafx.orders.scaffold.ui.AdminFeedback;
import atlantafx.orders.scaffold.ui.AdminForms;
import atlantafx.orders.scaffold.ui.AdminImages;
import atlantafx.orders.scaffold.ui.AdminTables;
import io.github.aevorineon.atlantafxpuls.controls.MessageBox;
import io.github.aevorineon.atlantafxpuls.controls.PulsForm;
import io.github.aevorineon.atlantafxpuls.controls.PulsMessageToast;
import io.github.aevorineon.atlantafxpuls.controls.PulsNotification;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TextField;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/** 用真实 JavaFX Stage 验证脚手架静态 API、退场清理和本地查询行为。 */
public final class OrdersScaffoldUiProbe {
    private record Row(String name, int stock) { }
    private static Stage window;
    private static StackPane root, main, other;
    private static VBox body;
    private static AdminTables.Query<Row> query;
    private static TableColumn<Row, Integer> stock;

    public static void main(String[] args) throws Exception {
        var ready = new CountDownLatch(1);
        var unexpected = new AtomicReference<Throwable>();
        Thread.setDefaultUncaughtExceptionHandler((_, error) -> {
            unexpected.compareAndSet(null, error);
            error.printStackTrace();
        });
        Platform.startup(ready::countDown);
        check(ready.await(15, TimeUnit.SECONDS), "JavaFX 启动");
        Platform.setImplicitExit(false);
        try {
            try {
                AdminFeedback.installNotifications(null);
                throw new AssertionError("必须拒绝后台线程");
            } catch (IllegalStateException expected) { /* 线程边界。 */ }
            fx(() -> {
                Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
                main = new StackPane();
                other = new StackPane();
                body = new VBox(12);
                main.getChildren().add(body);
                root = new StackPane(new HBox(4, main, other));
                window = new Stage();
                window.setScene(new Scene(root, 760, 620));
                window.show();
                var name = AdminTables.column("名称", Row::name);
                stock = AdminTables.column("库存", Row::stock);
                query = AdminTables.query(List.of(name, stock), new AdminTables.QueryOptions<Row>("搜索", 2,
                    (row, term) -> row.name().toLowerCase(java.util.Locale.ROOT).contains(term)));
                body.getChildren().add(query.view());
                query.replaceRows(List.of(new Row("AX", 5), new Row("BX", 2), new Row("C", 1),
                    new Row("DX", 3), new Row("E", 4)));
                check(query.pagination().getPageCount() == 3 && query.pagination().isVisible(), "总页数");
                check(names().equals(List.of("AX", "BX")), "第一页");
                stock.setSortType(TableColumn.SortType.ASCENDING);
                query.table().getSortOrder().setAll(List.of(stock));
                check(names().equals(List.of("C", "BX")), "对全部结果排序，而不是当前页");
                root.applyCss();
                root.layout();
                check(query.table().getStyleClass().contains("admin-table-boundary") && query.table().getBorder() != null
                    && query.table().getBorder().getStrokes().size() == 1, "表格只使用自身的一层边界");
                var nextControl = query.pagination().lookup(".right-arrow-button");
                check(nextControl instanceof Button, "真实分页下一页按钮");
                ((Button) nextControl).fire();
                check(query.pagination().getCurrentPageIndex() == 1 && names().equals(List.of("DX", "E")),
                    "下一页按钮保持排序");
                query.searchField().setText(" X ");
                check(query.getMatchingCount() == 3 && query.pagination().getCurrentPageIndex() == 0
                    && names().equals(List.of("BX", "DX")), "筛选归一化并返回第一页");
                query.setRowKey(Row::name);
                query.table().getSelectionModel().select(1);
                query.replaceRows(List.of(new Row("AX", 5), new Row("BX", 2), new Row("DX", 4)));
                check(query.selectedItemProperty().get().equals(new Row("DX", 4)), "快照刷新按稳定键选中新对象");
                query.setPageSizes(2, 4);
                query.setPageSize(4);
                check(query.pagination().getCurrentPageIndex() == 0 && names().size() == 3
                    && !query.pagination().isManaged(), "调节每页大小返回第一页，单页不占位");
                try (var filter = query.addFilter(new SimpleObjectProperty<>(true), false,
                        (row, active) -> row.stock() < 3)) {
                    check(names().equals(List.of("BX")), "搜索词与外部字段条件组合");
                    query.searchField().setText("ax");
                    check(query.resultStateProperty().get() == AdminTables.ResultState.NO_MATCHES && names().isEmpty(),
                        "筛选无结果不等同于仓库为空");
                    query.resetFilters();
                    check(names().equals(List.of("BX", "DX", "AX")) && query.table().getSortOrder().contains(stock),
                        "清空合并条件但保留排序");
                }
                query.searchField().setText("ax");
                check(query.getMatchingCount() == 1 && names().equals(List.of("AX"))
                    && !query.pagination().isManaged(), "单页隐藏且无占位");
                query.searchField().setText("absent");
                check(query.getMatchingCount() == 0 && names().isEmpty() && !query.pagination().isVisible(), "空页");
                query.replaceRows(List.of());
                check(query.resultStateProperty().get() == AdminTables.ResultState.EMPTY, "识别真实空仓库");
                query.resetFilters();
                query.showLoadFailure("隔离的磁盘失败样例", () -> query.replaceRows(List.of(new Row("Recovered", 1))));
                check(query.resultStateProperty().get() == AdminTables.ResultState.FAILED, "显示读取错误");
                root.applyCss(); root.layout();
                ((Button) query.table().getPlaceholder().lookup("#admin-query-empty-reset")).fire();
                check(names().equals(List.of("Recovered"))
                    && query.resultStateProperty().get() == AdminTables.ResultState.ROWS, "重试后退出失败态");
                var toast = AdminFeedback.message(main, "已完成", PulsMessageToast.Tone.SUCCESS);
                check(toast.isShowing(), "真实 toast");
                toast.close();
                var a = AdminFeedback.installNotifications(main);
                var b = AdminFeedback.installNotifications(other);
                var notice = AdminFeedback.notify(main, "入库记录", "已保存", PulsNotification.Tone.SUCCESS);
                check(a.getActiveCount() == 1 && b.getActiveCount() == 0, "仅指定宿主有通知");
                notice.close();
                check(a.getActiveCount() == 0, "通知可关闭");
                var confirm = AdminFeedback.confirm(main, "删除确认", "不会自动执行。");
                check(confirm.isShowing(), "真实消息框");
                ((Button) main.lookup("#message-box-cancel")).fire();
                check(confirm.result().toCompletableFuture().join().action() == MessageBox.Action.CANCEL, "取消结果");
                var anchor = new Button("本地操作");
                body.getChildren().addFirst(anchor);
                root.applyCss();
                root.layout();
                var bubble = AdminFeedback.popconfirm(anchor, "是否继续？", options -> options.setWidth(250));
                check(bubble.isShowing() && bubble.getWidth() == 250, "气泡锚定并保留配置");
                bubble.dismiss();
                var image = new WritableImage(20, 20);
                var images = List.of(new io.github.aevorineon.atlantafxpuls.controls.ImageViewPane.Item(image, "第一张"),
                    new io.github.aevorineon.atlantafxpuls.controls.ImageViewPane.Item(image, "第二张"));
                check(AdminImages.preview(root, images, 1), "预览第二张");
                check(!AdminImages.preview(root, image, "不能叠开"), "同宿主防止双预览");
                ((Button) root.lookup("#ap-image-close")).fire();
                check(root.lookup("#ap-image-close") == null, "可关闭预览");
            });
            var task = new CompletableFuture<Integer>();
            var completion = new AtomicReference<CompletableFuture<Integer>>();
            var closedOnFx = new AtomicReference<>(false);
            fx(() -> {
                completion.set(AdminFeedback.trackLoading(main,
                    new io.github.aevorineon.atlantafxpuls.controls.PulsLoading.Options(
                        "读取", true, null, null, null, () -> closedOnFx.set(Platform.isFxApplicationThread())),
                    () -> task).toCompletableFuture());
                check(main.lookup(".ap-loading-mask") != null, "加载遮罩已显示");
                var repeated = AdminFeedback.trackLoading(main, "再次读取", () -> {
                    throw new AssertionError("重复操作不应启动");
                });
                check(repeated.toCompletableFuture().isCompletedExceptionally(), "拒绝同宿主重复加载");
            });
            task.complete(7); // 后台完成。
            check(completion.get().get(5, TimeUnit.SECONDS) == 7, "异步值传回");
            fx(() -> {
                check(closedOnFx.get() && main.lookup(".ap-loading-mask") == null, "遮罩在 FX 线程清理");
                var result = AdminFeedback.trackLoading(main, "失败", () ->
                    CompletableFuture.failedFuture(new IllegalArgumentException("测试错误"))).toCompletableFuture();
                try {
                    result.join(); throw new AssertionError("异常必须传播");
                } catch (CompletionException expected) {
                    check(expected.getCause() instanceof IllegalArgumentException && main.lookup(".ap-loading-mask") == null,
                        "失败也清理遮罩");
                }
            });
            testForms();
            check(unexpected.get() == null, "未捕获的 FX 错误：" + unexpected.get());
            System.out.println("ORDERS_SCAFFOLD_UI_PASS: framed table/combined filter/no results/retry/pagination/selection, feedback, async form cancel/busy/detach");
        } finally {
            fx(() -> { if (window != null) window.close(); });
            Platform.exit();
        }
    }

    private static void testForms() throws Exception {
        var saves = new AtomicInteger();
        var validation = new CompletableFuture<String>();
        var save = new CompletableFuture<Integer>();
        var running = new AtomicReference<CompletableFuture<AdminForms.Submission<Integer>>>();
        fx(() -> {
            var form = AdminForms.create();
            var text = new TextField();
            form.addRulesField("name", "名称", text, text.textProperty(),
                List.of(PulsForm.Rule.sync(value -> value.isBlank() ? "必填" : null, PulsForm.Trigger.SUBMIT)));
            var fieldSection = AdminForms.section("测试字段", "仅作验证", form);
            body.getChildren().add(fieldSection);
            check(fieldSection.getStyleClass().contains("admin-form-section") && form.getParent() == fieldSection,
                "一个语义字段组直接承载表单");
            var invalid = AdminForms.submit(form, () -> CompletableFuture.completedFuture(saves.incrementAndGet()))
                .toCompletableFuture().join();
            check(invalid.state() == AdminForms.SubmitState.INVALID && saves.get() == 0, "校验失败不写");
            text.setText("核验通过");
            running.set(AdminForms.submit(form, () -> { saves.incrementAndGet(); return save; }).toCompletableFuture());
            check(AdminForms.submittingProperty(form).get() && !AdminForms.cancelValidation(form), "已开始写入保持忙态且不能撤销");
            check(AdminForms.submit(form, () -> CompletableFuture.completedFuture(saves.incrementAndGet()))
                .toCompletableFuture().join().state() == AdminForms.SubmitState.BUSY && saves.get() == 1, "拒绝重复提交");
        });
        save.complete(12);
        var saved = running.get().get(5, TimeUnit.SECONDS);
        check(saved.state() == AdminForms.SubmitState.SUBMITTED && saved.value() == 12, "真实业务结果");
        fx(() -> {
            var pending = AdminForms.create();
            var text = new TextField("有效值");
            pending.addRulesField("async", "异步字段", text, text.textProperty(),
                List.of(PulsForm.Rule.async(_ -> validation, PulsForm.Trigger.SUBMIT)));
            body.getChildren().add(pending);
            running.set(AdminForms.submit(pending, () -> CompletableFuture.completedFuture(saves.incrementAndGet()))
                .toCompletableFuture());
            body.getChildren().remove(pending);
            check(running.get().join().state() == AdminForms.SubmitState.DETACHED, "脱离时终止未开始写入");
        });
        validation.complete(null);
        var cancelLater = new CompletableFuture<String>();
        fx(() -> {
            check(saves.get() == 1, "过期异步校验不写入");
            var form = AdminForms.create();
            var input = new TextField("第二次异步验证");
            form.addRulesField("async", "字段", input, input.textProperty(),
                List.of(PulsForm.Rule.async(_ -> cancelLater, PulsForm.Trigger.SUBMIT)));
            body.getChildren().add(form);
            running.set(AdminForms.submit(form, () -> CompletableFuture.completedFuture(saves.incrementAndGet()))
                .toCompletableFuture());
            check(AdminForms.submittingProperty(form).get(), "异步校验阶段已通知忙态");
            check(AdminForms.cancelValidation(form) && running.get().join().state() == AdminForms.SubmitState.CANCELLED
                && !AdminForms.submittingProperty(form).get(), "尚未写入可以取消并恢复忙态");
        });
        cancelLater.complete(null);
        fx(() -> check(saves.get() == 1, "取消后的异步校验不写入"));
    }

    private static List<String> names() {
        return query.table().getItems().stream().map(Row::name).toList();
    }

    private static void fx(Runnable action) throws Exception {
        var task = new FutureTask<Void>(action, null);
        Platform.runLater(task);
        task.get(40, TimeUnit.SECONDS);
    }

    private static void check(boolean condition, String details) {
        if (!condition) throw new AssertionError(details);
    }
}
