/* SPDX-License-Identifier: MIT */

package atlantafx.sampler.page;

import static javafx.scene.control.ScrollPane.ScrollBarPolicy.AS_NEEDED;
import static javafx.scene.control.ScrollPane.ScrollBarPolicy.NEVER;

import atlantafx.base.theme.Styles;
import atlantafx.sampler.util.NodeUtils;
import java.net.URI;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import org.jspecify.annotations.Nullable;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;

public abstract class OutlinePage extends StackPane implements Page {

    protected static final int OUTLINE_WIDTH = 200;

    protected final ScrollPane scrollPane = new ScrollPane();
    protected final VBox userContent = new VBox();
    protected final StackPane userContentArea = new StackPane(userContent);
    protected final Outline outline = new Outline(createOutlineHandler());
    private final StackPane pageBody = new StackPane();
    private @Nullable Region viewportOverlay;
    private @Nullable ScrollPane outlineScroller;
    protected boolean isRendered = false;

    protected OutlinePage() {
        super();

        userContent.getStyleClass().add("user-content");
        userContentArea.getStyleClass().add("user-content-area");
        getStyleClass().add("outline-page");

        createPageLayout();
    }

    protected void createPageLayout() {
        StackPane.setMargin(userContent, new Insets(0, OUTLINE_WIDTH, 0, 0));
        userContent.setMinWidth(Page.MAX_WIDTH - OUTLINE_WIDTH - 100);
        userContent.setMaxWidth(Page.MAX_WIDTH - OUTLINE_WIDTH - 100);

        scrollPane.setContent(userContentArea);
        NodeUtils.setScrollConstraints(scrollPane, AS_NEEDED, true, NEVER, true);
        scrollPane.setMaxHeight(20_000);

        // 滚动时同步右侧目录。
        scrollPane.vvalueProperty().addListener((_, _, _) ->
            // 滚动值改变后，等待布局再读取标题位置。
            Platform.runLater(() -> outline.select(getFirstVisibleHeader()))
        );

        pageBody.getChildren().setAll(scrollPane, outline);
        pageBody.getStyleClass().add("body");
        StackPane.setAlignment(outline, Pos.TOP_RIGHT);
        StackPane.setMargin(outline, new Insets(50, 20, 0, 0));

        setMinWidth(Page.MAX_WIDTH);
        getChildren().setAll(pageBody);
    }

    /** Plus 页面可在窄窗口下收起右侧目录，并为正文保留安全的宽度上限。 */
    protected void enableResponsiveContent() {
        setMinWidth(0);
        scrollPane.setMinWidth(0);
        // 文档页面按各示例的自然高度滚动，而不是把正文压进一屏。
        scrollPane.setFitToHeight(false);
        userContentArea.setMinWidth(0);
        userContent.setMinWidth(0);
        // 示例较多时，单独滚动右侧目录，末尾的 API 入口仍可到达。
        outline.setMinWidth(0);
        var right = new ScrollPane(outline);
        right.setId("plus-outline-scroll");
        right.setFitToWidth(true);
        right.setHbarPolicy(NEVER);
        right.setVbarPolicy(AS_NEEDED);
        right.setMinWidth(0);
        right.setPrefWidth(OUTLINE_WIDTH);
        right.setMaxWidth(OUTLINE_WIDTH);
        right.setStyle("-fx-background-color: transparent; -fx-padding: 0;");
        right.setPrefHeight(Region.USE_COMPUTED_SIZE);
        pageBody.getChildren().set(1, right);
        StackPane.setAlignment(right, Pos.TOP_RIGHT);
        StackPane.setMargin(right, new Insets(50, 20, 14, 0));
        outlineScroller = right;
        updateResponsiveWidth(0);
        scrollPane.viewportBoundsProperty().addListener((_, old, bounds) -> {
            if (bounds != null) {
                updateResponsiveWidth(bounds.getWidth());
            }
        });
    }

    private void updateResponsiveWidth(double viewportWidth) {
        boolean showOutline = viewportWidth >= 740;
        Region toc = outlineScroller != null ? outlineScroller : outline;
        toc.setVisible(showOutline);
        toc.setManaged(showOutline);
        outline.setVisible(showOutline);
        StackPane.setMargin(userContent, new Insets(0, showOutline ? OUTLINE_WIDTH : 14, 0, 0));
    }

    /** 在整个正文滚动视口上叠加一个控件，导航栏和目录仍在其外。 */
    protected void addViewportOverlay(Region overlay) {
        addViewportOverlay(overlay, false);
    }

    /** 边缘面板横跨整个视口时，允许遮罩覆盖右侧目录，左侧主导航仍在外。 */
    protected void addViewportOverlay(Region overlay, boolean coversOutline) {
        Objects.requireNonNull(overlay, "overlay");
        if (viewportOverlay != null) {
            throw new IllegalStateException("正文视口只接受一个遮罩层");
        }
        overlay.setManaged(false);
        Region toc = outlineScroller != null ? outlineScroller : outline;
        if (coversOutline) {
            // 模态皮肤负责切换自己的 z 顺序；动画结束后目录恢复到原层。
            toc.viewOrderProperty().bind(javafx.beans.binding.Bindings.when(overlay.viewOrderProperty().lessThan(0))
                .then(0.0).otherwise(-20.0));
        } else {
            toc.setViewOrder(-20);
        }
        viewportOverlay = overlay;
        pageBody.getChildren().add(1, overlay);
        scrollPane.viewportBoundsProperty().addListener(_ -> updateViewportOverlay());
        scrollPane.skinProperty().addListener(_ -> Platform.runLater(this::updateViewportOverlay));
        pageBody.layoutBoundsProperty().addListener(_ -> updateViewportOverlay());
        Platform.runLater(this::updateViewportOverlay);
    }

    private void updateViewportOverlay() {
        var overlay = viewportOverlay;
        var viewport = overlay == null ? null : scrollPane.lookup(".viewport");
        if (overlay != null && viewport != null) {
            var bounds = pageBody.sceneToLocal(viewport.localToScene(viewport.getLayoutBounds()));
            overlay.resizeRelocate(bounds.getMinX(), bounds.getMinY(), bounds.getWidth(), bounds.getHeight());
        }
    }

    protected Consumer<Heading> createOutlineHandler() {
        return heading -> {
            if (!Objects.equals(heading, Heading.TOP)) {
                Parent container = heading.anchor().getParent();
                int indexInParent = container.getChildrenUnmodifiable().indexOf(heading.anchor());

                Node target;
                double targetY;

                if (container.getChildrenUnmodifiable().size() > indexInParent + 1) {
                    // 将相邻内容节点的中部作为定位目标。
                    target = container.getChildrenUnmodifiable().get(indexInParent + 1);
                    var bounds = target.getBoundsInParent();
                    targetY = bounds.getMaxY() - (bounds.getHeight() / 2);
                } else {
                    target = heading.anchor();
                    targetY = target.getBoundsInParent().getMaxY();
                }

                double height = scrollPane.getContent().getBoundsInLocal().getHeight();
                scrollPane.setVvalue(targetY / height);
            } else {
                scrollPane.setVvalue(0);
            }
        };
    }

    private @Nullable String getFirstVisibleHeader() {
        var scrollBounds = scrollPane.localToScene(scrollPane.getBoundsInParent());
        Label lastHeading = null;
        for (var node : userContent.getChildren()) {
            if (!(node instanceof Label heading)) {
                continue;
            }

            var headingBounds = heading.localToScene(heading.getBoundsInLocal());
            if (outline.contains(heading.getText())) {
                // 只有完整进入视口的标题可作为当前目录位置。
                if (scrollBounds.contains(headingBounds)) {
                    return heading.getText();
                } else {
                    lastHeading = heading;
                }
            }
        }

        return lastHeading != null ? lastHeading.getText() : null;
    }

    protected void addPageHeader() {
        var pageHeader = new PageHeader(this);
        userContent.getChildren().add(pageHeader);
    }

    protected void addNode(Node node) {
        userContent.getChildren().add(node);
    }

    protected void addFormattedText(String text) {
        addFormattedText(text, false);
    }

    protected void addFormattedText(String text, boolean handleUrl) {
        userContent.getChildren().add(createFormattedText(text, handleUrl));
    }

    protected void addSection(String title, Node content) {
        var titleIcon = new FontIcon(Feather.HASH);
        titleIcon.getStyleClass().add("icon-subtle");

        var titleLabel = new Label(title);
        titleLabel.getStyleClass().add(Styles.TITLE_3);
        titleLabel.setGraphic(titleIcon);
        titleLabel.setGraphicTextGap(10);
        titleLabel.setPadding(new Insets(20, 0, 0, 0));

        userContent.getChildren().addAll(titleLabel, content);
        outline.add(new Heading(title, titleLabel));
    }

    @Override
    public Pane getView() {
        return this;
    }

    @Override
    public boolean canDisplaySourceCode() {
        return true;
    }

    @Override
    public @Nullable URI getJavadocUri() {
        return URI.create(String.format(JFX_JAVADOC_URI_TEMPLATE, "control/" + getName()));
    }

    @Override
    public Node getSnapshotTarget() {
        return userContentArea;
    }

    @Override
    public void reset() {
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        if (isRendered) {
            return;
        }

        isRendered = true;
        onRendered();
    }

    // 需要节点进入场景树后才能取得的属性可在此处理。
    protected void onRendered() {
    }

    //*************************************************************************

    public record Heading(String title, Node anchor) {

        private static final Heading TOP = new Heading("Top", new Text());

        public Heading {
            Objects.requireNonNull(title, "title");
            Objects.requireNonNull(anchor, "anchor");
        }
    }

    public static class Outline extends VBox {

        private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");

        private final Set<String> toc = new LinkedHashSet<>();
        private final Consumer<Heading> clickHandler;
        private @Nullable Label selected;

        public Outline(Consumer<Heading> clickHandler) {
            super();

            this.clickHandler = Objects.requireNonNull(clickHandler, "clickHandler");

            // 目录末尾默认保留两项。
            getChildren().add(new Separator());
            getChildren().add(createEntry(Heading.TOP));
            setPickOnBounds(false); // 透明区域不拦截滚动输入。

            getStyleClass().add("outline");
            setMinWidth(OUTLINE_WIDTH);
            setMaxWidth(OUTLINE_WIDTH);
        }

        public void add(Heading heading) {
            var label = createEntry(heading);
            if (getChildren().size() == 2) { // 目录顶部项目。
                label.pseudoClassStateChanged(SELECTED, true);
                this.selected = label;
            }

            Objects.requireNonNull(heading, "heading");
            getChildren().add(getChildren().size() - 2, label);
            toc.add(heading.title());
        }

        public boolean contains(@Nullable String title) {
            return title != null && toc.contains(title);
        }

        public void select(@Nullable String title) {
            if (selected != null) {
                selected.pseudoClassStateChanged(SELECTED, false);
            }

            for (var node : getChildren()) {
                if (node instanceof Label label && Objects.equals(label.getText(), title)) {
                    label.pseudoClassStateChanged(SELECTED, true);
                    selected = label;
                    break; // 若标题重复，只选中第一项。
                }
            }
        }

        private Label createEntry(Heading heading) {
            var label = new Label(heading.title());
            label.setWrapText(true);
            label.setMaxWidth(Double.MAX_VALUE);
            label.setOnMouseClicked(e -> {
                if (e.getClickCount() == 1 && e.getButton() == MouseButton.PRIMARY) {
                    clickHandler.accept(heading);
                }
            });
            return label;
        }
    }
}
