/* SPDX-License-Identifier: MIT */

package atlantafx.validation.actions;

import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.control.Control;
import javafx.scene.control.Tooltip;
import javafx.stage.WindowEvent;
import atlantafx.validation.Descriptor;
import atlantafx.validation.Failure;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * Manages a shared {@link Tooltip} across multiple JavaFX {@link Node} targets.
 *
 * <p>此动作附加或解开一个基于节点是否包含样式类的工具提示
 * 匹配 {@link Descriptor} 的名称。当用户在受影响的节点上徘徊时,文本
 * 从{@link Failure} 验证结果中取出工具提示。
 */
public class TooltipAction implements Action {

    private final List<Node> nodes;
    private final Tooltip tooltip = new Tooltip();
    private final Function<Failure, String> extractor;

    private final EventHandler<WindowEvent> showingHandler;

    private @Nullable Failure failure;

    /**
     * 构造自定义失败消息提取器的 {@code TooltipAction}。
     *
     * @param extractor 用于从 {@link Failure} 中提取显示字符串的函数
     * @param nodes     用于管理工具提示的 JavaFX 目标节点
     */
    public TooltipAction(Function<Failure, String> extractor, Node... nodes) {
        this.nodes = List.of(nodes);
        this.extractor = extractor;

        this.showingHandler = _ -> updateText();
        this.tooltip.addEventHandler(WindowEvent.WINDOW_SHOWING, showingHandler);
    }

    /**
     * Constructs a {@code TooltipAction} with a default message extractor ({@link Failure#ALL_VIOLATIONS}).
     *
     * @param nodes 用于管理工具提示的 JavaFX 目标节点
     */
    public TooltipAction(Node... nodes) {
        this(Failure.ALL_VIOLATIONS, nodes);
    }

    @Override
    public void apply(Failure failure) {
        this.failure = failure;
        updateText();

        String styleClass = failure.descriptor().name();
        for (Node node : nodes) {
            boolean matchesStyle = node.getStyleClass().contains(styleClass);
            boolean linked = isLinkedTo(node);

            if (matchesStyle && !linked) {
                Tooltip.install(node, tooltip);
            }
        }
    }

    @Override
    public void clear(Descriptor descriptor) {
        String styleClass = descriptor.name();

        for (var node : nodes) {
            if (node.getStyleClass().contains(styleClass) && isLinkedTo(node)) {
                Tooltip.uninstall(node, tooltip);
            }
        }

        if (failure != null && Objects.equals(failure.descriptor().name(), styleClass)) {
            this.failure = null;
            updateText();
        }
    }

    /**
     * 返回用户配置的 {@link Tooltip} 基础管理。
     *
     * @return 受此动作控制的 {@link Tooltip} 实例
     */
    public Tooltip getTooltip() {
        return tooltip;
    }

    /**
     * 检查所管理的工具提示是否与给定的节点链接。
     */
    public boolean isLinkedTo(Node node) {
        if (node instanceof Control c && c.getTooltip() == tooltip) {
            return true;
        }
        return node.getProperties().containsValue(tooltip);
    }

    /**
     * 解除此动作并取消所有听众的注册.
     */
    public void dispose() {
        tooltip.removeEventHandler(WindowEvent.WINDOW_SHOWING, showingHandler);
        for (var node : nodes) {
            if (isLinkedTo(node)) {
                Tooltip.uninstall(node, tooltip);
            }
        }
    }

    protected void updateText() {
        if (failure == null) {
            tooltip.setText(null);
            return;
        }
        tooltip.setText(extractor.apply(failure));
    }
}