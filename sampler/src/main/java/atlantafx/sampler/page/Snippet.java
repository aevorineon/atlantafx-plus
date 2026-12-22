/* SPDX-License-Identifier: MIT */

package atlantafx.sampler.page;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import javafx.geometry.Orientation;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Region;
import javafx.scene.shape.Path;
import javafx.scene.text.TextFlow;
import org.jspecify.annotations.Nullable;

public final class Snippet {

    private final Class<?> sourceClass;
    private final int id;
    private @Nullable SourcePane sourceView;
    private @Nullable String cachedText;

    public Snippet(Class<?> sourceClass, int id) {
        this.sourceClass = Objects.requireNonNull(sourceClass, "sourceClass");
        this.id = id;
    }

    public Node render() {
        if (sourceView == null) {
            String snippet = getSourceCode();
            sourceView = new SourcePane(snippet.isBlank() ? "未找到此示例的源码。" : snippet);
        }
        return sourceView;
    }

    public String getSourceCode() {
        if (cachedText != null) {
            return cachedText;
        }
        var sourceFileName = sourceClass.getSimpleName() + ".java";
        try (var stream = sourceClass.getResourceAsStream(sourceFileName)) {
            if (stream == null) {
                return "";
            }
            var sourceCode = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            var startTag = "//snippet_" + id + ":start";
            var endTag = "//snippet_" + id + ":end";
            var start = sourceCode.indexOf(startTag);
            var end = start < 0 ? -1 : sourceCode.indexOf(endTag, start + startTag.length());
            cachedText = end < 0 ? "" : sourceCode.substring(start + startTag.length(), end).stripIndent().trim();
            return cachedText;
        } catch (IOException e) {
            throw new UncheckedIOException("无法读取示例源码 " + sourceFileName, e);
        }
    }

    /** 保留 AtlantaFX 的原生高亮，以适合窗口的宽度展示格式化源码。 */
    public static final class SourcePane extends ScrollPane {
        private static final double MIN_WRAP_WIDTH = 268;
        private final String source;
        private final String formatted;
        private final SourceBody body;
        private int anchor;
        private int caret;

        public SourcePane(String source) {
            this.source = Objects.requireNonNull(source, "source");
            formatted = JavaSnippetLayout.format(source);
            body = new SourceBody(formatted);
            setContent(body);
            getStyleClass().add("snippet");
            setAccessibleText("只读 Java 源码，默认格式化与换行。拖选可复制所见文本，全选复制原始源码。");
            setFitToWidth(false);
            setFitToHeight(false);
            widthProperty().addListener((_, old, width) -> {
                boolean wrap = width.doubleValue() >= MIN_WRAP_WIDTH;
                if (wrap != isFitToWidth()) {
                    body.setMinWidth(wrap ? 0 : Region.USE_PREF_SIZE);
                    body.setWrap(wrap);
                    setFitToWidth(wrap);
                    setHbarPolicy(wrap ? ScrollBarPolicy.NEVER : ScrollBarPolicy.AS_NEEDED);
                    if (wrap) setHvalue(getHmin());
                }
            });
            setPannable(false);
            setHbarPolicy(ScrollBarPolicy.AS_NEEDED);
            setVbarPolicy(ScrollBarPolicy.AS_NEEDED);
            setFocusTraversable(true);
            setMinWidth(0);
            setPrefWidth(370);
            setMaxWidth(Double.MAX_VALUE);
            // 源码视口至少显示数行；更多内容使用内层滚动，而不加长整个页面。
            setPrefHeight(Math.clamp(45 + 19 * formatted.lines().count(), 126, 425));
            setMinHeight(Region.USE_PREF_SIZE);
            setMaxHeight(Region.USE_PREF_SIZE);
            setStyle("-fx-background-color: -color-bg-inset; -fx-background-radius: 8px;");

            body.flow.setCursor(Cursor.TEXT);
            body.flow.setOnMousePressed(event -> {
                if (event.getButton() == MouseButton.PRIMARY) {
                    requestFocus();
                    int offset = offsetAt(event.getSceneX(), event.getSceneY());
                    if (!event.isShiftDown()) {
                        anchor = offset;
                    }
                    selectTo(offset);
                    event.consume();
                }
            });
            body.flow.setOnMouseDragged(event -> {
                if (event.isPrimaryButtonDown()) {
                    selectTo(offsetAt(event.getSceneX(), event.getSceneY()));
                    event.consume();
                }
            });
            addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
                if (event.isShortcutDown() && event.getCode() == KeyCode.A) {
                    anchor = 0;
                    selectTo(formatted.length());
                    event.consume();
                } else if (event.isShortcutDown() && event.getCode() == KeyCode.C && anchor != caret) {
                    var clipboard = new ClipboardContent();
                    int from = Math.min(anchor, caret);
                    int to = Math.max(anchor, caret);
                    clipboard.putString(from == 0 && to == formatted.length()
                        ? source : formatted.substring(from, to));
                    Clipboard.getSystemClipboard().setContent(clipboard);
                    event.consume();
                }
            });
        }

        public String getSourceText() {
            return source;
        }

        public String getFormattedText() {
            return formatted;
        }

        private int offsetAt(double sceneX, double sceneY) {
            var point = body.flow.sceneToLocal(sceneX, sceneY);
            return Math.clamp(body.flow.getHitInfo(point).getInsertionIndex(), 0, formatted.length());
        }

        private void selectTo(int offset) {
            caret = offset;
            body.select(Math.min(anchor, caret), Math.max(anchor, caret));
        }
    }

    private static final class SourceBody extends Region {
        private static final double PADDING = 9;
        private final TextFlow flow;
        private final Path selection = new Path();
        private boolean wrap;

        private SourceBody(String source) {
            flow = BBSyntaxHighlighter.highlightSource(source);
            flow.setStyle("-fx-font-family: monospace;");
            selection.setStyle("-fx-fill: -color-accent-muted; -fx-stroke: transparent;");
            selection.setMouseTransparent(true);
            selection.setManaged(false);
            getChildren().addAll(selection, flow);
            flow.layoutBoundsProperty().addListener(_ -> updateSelection());
        }

        private void setWrap(boolean wrap) {
            this.wrap = wrap;
            requestLayout();
        }

        @Override public Orientation getContentBias() {
            return Orientation.HORIZONTAL;
        }

        private int start;
        private int end;

        private void select(int from, int to) {
            start = from;
            end = to;
            updateSelection();
        }

        private void updateSelection() {
            if (start == end) {
                selection.getElements().clear();
            } else {
                selection.getElements().setAll(flow.getRangeShape(start, end, true));
            }
        }

        @Override protected double computePrefWidth(double height) {
            // TextFlow 的原始宽度取决于最长的一行；只在 ScrollPane 内保留它。
            return Math.ceil(flow.prefWidth(-1)) + 2 * PADDING + 4;
        }

        @Override protected double computePrefHeight(double width) {
            double available = wrap && width > 0 ? width : computePrefWidth(-1);
            return Math.ceil(flow.prefHeight(Math.max(1, available - 2 * PADDING))) + 2 * PADDING;
        }

        @Override protected void layoutChildren() {
            double width = Math.max(1, getWidth() - 2 * PADDING);
            flow.resizeRelocate(PADDING, PADDING, width, flow.prefHeight(width));
            selection.setLayoutX(PADDING);
            selection.setLayoutY(PADDING);
            updateSelection();
        }
    }
}
