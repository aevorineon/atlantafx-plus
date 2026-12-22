/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.ui;

import io.github.aevorineon.atlantafxpuls.controls.PulsForm;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.Supplier;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.value.ChangeListener;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/** 统一表单布局和验证交接；底层仍然是完整的 PLUS PulsForm。 */
public final class AdminForms {
    private static final Object ACTIVE = new Object();
    private static final Object BUSY = new Object();
    private static final String UI_CSS = Objects.requireNonNull(
        AdminForms.class.getResource("admin-form-table.css")).toExternalForm();

    private AdminForms() { }

    /** TOP 布局同样允许使用 labelWidth 来设定统一的表单配置。 */
    public record Layout(PulsForm.LabelPosition labelPosition, double labelWidth, PulsForm.Size size,
                         boolean inline) {
        public Layout {
            Objects.requireNonNull(labelPosition, "labelPosition");
            Objects.requireNonNull(size, "size");
            if (!Double.isFinite(labelWidth) || labelWidth < 0) throw new IllegalArgumentException("标签宽度须有限且非负。");
        }

        public static Layout defaults() {
            return new Layout(PulsForm.LabelPosition.RIGHT, 110, PulsForm.Size.DEFAULT, false);
        }
    }

    public enum SubmitState { SUBMITTED, INVALID, DETACHED, BUSY, CANCELLED }
    public record Submission<T>(SubmitState state, T value) { }

    public static PulsForm create() { return create(Layout.defaults()); }

    public static PulsForm create(Layout layout) {
        FxScope.requireThread();
        Objects.requireNonNull(layout, "layout");
        var form = new PulsForm();
        form.setLabelPosition(layout.labelPosition());
        form.setLabelWidth(layout.labelWidth());
        form.setSize(layout.size());
        form.setInline(layout.inline());
        return form;
    }

    /**
     * 一个有标题和说明的业务字段分组。用于并列或相邻的业务分组；
     * 表单占据整个对话框时，请由对话框提供边框，不必再套一层。
     */
    public static VBox section(String title, String description, Node... fields) {
        FxScope.requireThread();
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(description, "description");
        var section = new VBox(10);
        section.setMinWidth(0);
        if (!title.isBlank()) {
            var heading = new Label(title);
            heading.getStyleClass().add("admin-form-section-title");
            heading.setWrapText(true);
            section.getChildren().add(heading);
        }
        if (!description.isBlank()) {
            var hint = new Label(description);
            hint.getStyleClass().add("admin-query-muted");
            hint.setWrapText(true);
            section.getChildren().add(hint);
        }
        section.getChildren().addAll(List.of(fields));
        style(section, "admin-form-section");
        return section;
    }

    static void style(Parent node, String name) {
        if (!node.getStyleClass().contains(name)) node.getStyleClass().add(name);
        if (!node.getStylesheets().contains(UI_CSS)) node.getStylesheets().add(UI_CSS);
    }

    /** 提交从发起异步验证起到写入结束；可用于按钮和加载状态绑定。 */
    public static ReadOnlyBooleanProperty submittingProperty(PulsForm form) {
        FxScope.requireThread();
        return busy(Objects.requireNonNull(form, "form")).getReadOnlyProperty();
    }

    /** 当用户关闭编辑器或丢弃草稿时，取消尚未开始写入的验证，不能撤销已开始的写入。 */
    public static boolean cancelValidation(PulsForm form) {
        FxScope.requireThread();
        if (!(Objects.requireNonNull(form, "form").getProperties().get(ACTIVE) instanceof Pending<?> pending)
                || pending.started) return false;
        pending.finish(SubmitState.CANCELLED, null, null);
        // 完成回调可能同步开始新的提交，不要清掉新一轮的验证。
        if (!form.getProperties().containsKey(ACTIVE)) form.clearValidation();
        return true;
    }

    private static ReadOnlyBooleanWrapper busy(PulsForm form) {
        return (ReadOnlyBooleanWrapper) form.getProperties().computeIfAbsent(BUSY,
            _ -> new ReadOnlyBooleanWrapper(form, "submitting"));
    }

    /**
     * 在 PLUS 表单验证成功之后调用业务动作。验证未通过、不再有效或已脱离场景，不写入业务。
     * 同一表单会阻挡重复提交；事务、权限、回滚以及取消已开始的写入仍由业务层负责。
     */
    public static <T> CompletionStage<Submission<T>> submit(PulsForm form,
            Supplier<? extends CompletionStage<T>> save) {
        FxScope.requireAttached(form);
        Objects.requireNonNull(save, "save");
        if (form.getProperties().containsKey(ACTIVE)) {
            return CompletableFuture.completedFuture(new Submission<T>(SubmitState.BUSY, null)).minimalCompletionStage();
        }
        var submission = new Pending<>(form, save);
        form.getProperties().put(ACTIVE, submission);
        form.sceneProperty().addListener(submission.attachment);
        busy(form).set(true);
        if (submission.result.isDone()) return submission.result.minimalCompletionStage();
        try {
            form.validateAsync().whenComplete((valid, error) ->
                FxScope.onFx(() -> submission.validated(Boolean.TRUE.equals(valid), error)));
        } catch (RuntimeException error) {
            submission.finish(null, null, error);
        } catch (Error error) {
            submission.finish(null, null, error);
            throw error;
        }
        return submission.result.minimalCompletionStage();
    }

    private static final class Pending<T> {
        private final CompletableFuture<Submission<T>> result = new CompletableFuture<>();
        private final PulsForm form;
        private final Supplier<? extends CompletionStage<T>> save;
        private boolean detached, started;
        private final ChangeListener<Scene> attachment = (_, previous, now) -> {
            if (previous != now) {
                detached = true;
                if (!started) finish(SubmitState.DETACHED, null, null);
            }
        };

        Pending(PulsForm form, Supplier<? extends CompletionStage<T>> save) {
            this.form = form;
            this.save = save;
        }

        void validated(boolean valid, Throwable failure) {
            if (result.isDone()) return;
            if (detached || form.getScene() == null) { finish(SubmitState.DETACHED, null, null); return; }
            if (failure != null) { finish(null, null, failure); return; }
            if (!valid) { finish(SubmitState.INVALID, null, null); return; }
            started = true;
            try {
                Objects.requireNonNull(save.get(), "保存操作须返回 CompletionStage。")
                    .whenComplete((value, error) -> FxScope.onFx(() -> finish(SubmitState.SUBMITTED, value, error)));
            } catch (RuntimeException error) {
                finish(null, null, error);
            } catch (Error error) {
                finish(null, null, error);
                throw error;
            }
        }

        void finish(SubmitState state, T value, Throwable error) {
            if (!form.getProperties().remove(ACTIVE, this)) return;
            form.sceneProperty().removeListener(attachment);
            busy(form).set(false);
            if (error == null) result.complete(new Submission<>(state, value));
            else result.completeExceptionally(error);
        }
    }
}
