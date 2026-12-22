/* SPDX-License-Identifier: MIT */
import atlantafx.base.theme.PrimerLight;
import atlantafx.orders.OrderWorkspace;
import atlantafx.orders.domain.OrderStore;
import atlantafx.orders.scaffold.access.AccessSession;
import atlantafx.orders.scaffold.access.OrderDemoProfiles.Profile;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;

/** 实窗验证动态显隐，无权限时即使旧表单直接触发提交也不写入文件。 */
public final class OrderRoleRevocationProbe {
    public static void main(String[] args) throws Exception {
        var work = Files.createTempDirectory("plus-role-revocation");
        var path = work.resolve("orders.dat");
        var store = OrderStore.open(path);
        store.createProduct("QA-KEEP", "隔离测试库存", new BigDecimal("12.50"), 2);
        var before = Files.readAllBytes(path);
        var startup = new FutureTask<>(() -> null);
        Platform.startup(startup);
        startup.get(15, TimeUnit.SECONDS);
        var test = new FutureTask<>(() -> {
            testRoleRevocation(store);
            return null;
        });
        try {
            Platform.runLater(test);
            test.get(25, TimeUnit.SECONDS);
            check(Arrays.equals(before, Files.readAllBytes(path)), "撤权后原始订单文件不应改变");
        } finally {
            Platform.exit();
        }
        System.out.println("ORDER ROLE REVOCATION PASS: visible and managed action grants, stale dialog submit, backend bytes unchanged");
    }

    private static void testRoleRevocation(OrderStore store) {
        var stage = new Stage();
        var access = new AccessSession(Profile.DEMO_ADMIN.principal());
        var workspace = new OrderWorkspace(store, access);
        Parent view = workspace.productsView();
        Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        stage.setScene(new Scene(view, 900, 630));
        stage.show();
        try {
            var launch = get(view, "products-new", Button.class);
            check(launch.isVisible() && launch.isManaged(), "管理员应显示新增按钮");
            var failure = new java.util.concurrent.atomic.AtomicReference<Throwable>();
            Platform.runLater(() -> {
                var dialog = Window.getWindows().stream()
                    .filter(w -> w instanceof Stage child && child.getOwner() == stage && w.isShowing())
                    .findFirst().orElseThrow();
                try {
                    Parent form = dialog.getScene().getRoot();
                    get(form, "product-sku", TextField.class).setText("QA-REVOKED");
                    get(form, "product-name", TextField.class).setText("禁止保存的商品");
                    get(form, "product-price", TextField.class).setText("1.00");
                    get(form, "product-stock", TextField.class).setText("1");
                    // 刻意保留打开时合法的旧表单，测试提交瞬间的有效授权。
                    access.install(Profile.DEMO_VIEWER.principal());
                    check(!launch.isVisible() && !launch.isManaged() && !launch.isFocusTraversable(),
                        "撤权后不得显示、占位或保留 Tab 焦点");
                    get(form, "commerce-save", Button.class).fire();
                    check(dialog.isShowing(), "拒绝保存时不能直接关闭表单");
                    check(get(form, "commerce-form-error", Label.class).getText().contains("没有操作权限"),
                        "撤权后提交应显示明确提示");
                    check(store.products().stream().noneMatch(p -> p.sku().equals("QA-REVOKED")),
                        "撤权后不能改变内存快照");
                } catch (Throwable error) {
                    failure.set(error);
                } finally {
                    dialog.hide();
                }
            });
            launch.fire();
            if (failure.get() != null) throw new AssertionError("旧表单越权校验失败", failure.get());
            launch.fire();
            check(Window.getWindows().stream().noneMatch(w -> w instanceof Stage s && s.getOwner() == stage && w.isShowing()),
                "撤权后从旧按钮直接调用不能打开新增表单");
            access.install(Profile.DEMO_OPERATOR.principal());
            check(launch.isVisible() && launch.isManaged(), "恢复有权限的角色后自动显示");
        } finally {
            stage.hide();
        }
    }

    private static <T extends Node> T get(Parent root, String id, Class<T> type) {
        return type.cast(java.util.Objects.requireNonNull(root.lookup("#" + id), id));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
