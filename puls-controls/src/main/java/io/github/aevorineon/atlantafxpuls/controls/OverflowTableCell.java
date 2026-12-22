package io.github.aevorineon.atlantafxpuls.controls;

import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.ContextMenuEvent;
import javafx.util.Callback;

import java.util.Objects;
import java.util.function.Function;

/**
 * 用于原生 TableView 的只读文本单元格。检测实际呈现的 JavaFX
 * 截断标记，不依靠字符数估算或内部皮肤 API。
 * 只用于需要通过提示或剪贴板显示完整文本的列。
 */
public final class OverflowTableCell<S, T> extends TableCell<S, T> {
    private final Function<? super T, String> formatter;
    private final String copyLabel;
    private final Function<? super T, String> tooltipFormatter;
    private boolean tooltipDirty = true;
    private String formattedTooltip;
    private Tooltip overflowTip;
    private ContextMenu copyMenu;

    public OverflowTableCell(Function<? super T, String> formatter) {
        this(formatter, "复制单元格");
    }

    public OverflowTableCell(Function<? super T, String> formatter, String copyLabel) {
        this(formatter, copyLabel, null);
    }

    private OverflowTableCell(Function<? super T, String> formatter, String copyLabel,
                              Function<? super T, String> tooltipFormatter) {
        this.formatter = Objects.requireNonNull(formatter, "formatter");
        this.tooltipFormatter = tooltipFormatter;
        this.copyLabel = Objects.requireNonNull(copyLabel, "copyLabel");
        setEditable(false);
        setMnemonicParsing(false);
        getStyleClass().add("atp-overflow-table-cell");
        indexProperty().addListener((obs, oldIndex, newIndex) -> hidePopups());
        addEventHandler(ContextMenuEvent.CONTEXT_MENU_REQUESTED, this::showCopyMenu);
    }

    /** 启用标准本地化复制菜单和渲染器。 */
    public static <S, T> Callback<TableColumn<S, T>, TableCell<S, T>> factory(
            Function<? super T, String> formatter) {
        return factory(formatter, "复制单元格");
    }

    /** 应用可在不替换单元格皮肤的情况下本地化复制菜单。 */
    public static <S, T> Callback<TableColumn<S, T>, TableCell<S, T>> factory(
            Function<? super T, String> formatter, String copyLabel) {
        Objects.requireNonNull(formatter, "formatter");
        Objects.requireNonNull(copyLabel, "copyLabel");
        return column -> new OverflowTableCell<>(formatter, copyLabel);
    }

    /**
     * 单元格和复制保持显示格式，只有溢出提示使用额外的类型化格式。
     * 提示格式返回空值或空白可按行禁用提示。
     */
    public static <S,T> Callback<TableColumn<S,T>,TableCell<S,T>> factoryWithTooltip(
            Function<? super T,String> display,Function<? super T,String> tooltip) {
        Objects.requireNonNull(display,"display");
        Objects.requireNonNull(tooltip,"tooltip");
        return column -> new OverflowTableCell<>(display,"复制单元格",tooltip);
    }

    public static <S> Callback<TableColumn<S, String>, TableCell<S, String>> textFactory() {
        return factory(Function.identity());
    }

    @Override
    protected void updateItem(T value, boolean empty) {
        super.updateItem(value, empty);
        tooltipDirty = true;
        String fullText = empty || value == null ? null : formatter.apply(value);
        if (!Objects.equals(getText(), fullText) || empty) {
            hidePopups();
            setText(fullText);
        } else if(tooltipFormatter!=null) {
            // 两行可具有相同显示文本，但上下文提示不同。
            clearTooltip();
            requestLayout();
        }
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        String fullText = getText();
        if (!isEmpty() && fullText != null && !fullText.isBlank() && isTextTruncated()) {
            if(tooltipDirty) {
                formattedTooltip=tooltipFormatter==null?fullText:tooltipFormatter.apply(getItem());
                tooltipDirty=false;
            }
            if(formattedTooltip==null||formattedTooltip.isBlank()){
                clearTooltip();
                return;
            }
            if (overflowTip == null) {
                overflowTip = new Tooltip();
                overflowTip.setWrapText(true);
                overflowTip.setMaxWidth(440);
                overflowTip.getStyleClass().add("atp-overflow-table-tip");
            }
            overflowTip.setText(formattedTooltip);
            if (getTooltip() != overflowTip) setTooltip(overflowTip);
        } else {
            clearTooltip();
        }
    }

    private void showCopyMenu(ContextMenuEvent event) {
        String fullText = getText();
        if (event.isConsumed() || isEmpty() || fullText == null || fullText.isBlank() || getScene() == null
                || getScene().getWindow() == null || !getScene().getWindow().isShowing()) return;
        if (copyMenu == null) {
            var item = new MenuItem(copyLabel);
            item.setOnAction(action -> copyDisplayedText());
            copyMenu = new ContextMenu(item);
            copyMenu.getStyleClass().add("atp-overflow-table-menu");
        }
        if (overflowTip != null) overflowTip.hide();
        copyMenu.show(this, event.getScreenX(), event.getScreenY());
        event.consume();
    }

    /** 复制完整格式化值；遇到空行不复制。 */
    public boolean copyDisplayedText() {
        String fullText = getText();
        if (isEmpty() || fullText == null || fullText.isBlank()) return false;
        var content = new ClipboardContent();
        content.putString(fullText);
        return Clipboard.getSystemClipboard().setContent(content);
    }

    private void clearTooltip() {
        if (overflowTip != null) {
            overflowTip.hide();
            if (getTooltip() == overflowTip) setTooltip(null);
        }
    }

    private void hidePopups() {
        clearTooltip();
        if (copyMenu != null) copyMenu.hide();
    }
}
