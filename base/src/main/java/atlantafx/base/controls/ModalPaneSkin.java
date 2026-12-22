/* SPDX-License-Identifier: MIT */

package atlantafx.base.controls;

import atlantafx.base.util.Animations;
import java.util.List;
import javafx.animation.Animation;
import javafx.animation.Timeline;
import javafx.beans.value.ChangeListener;
import javafx.event.Event;
import javafx.event.EventHandler;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SkinBase;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import org.jspecify.annotations.Nullable;

/**
 * {@link ModalPane}控件的默认外皮.
 */
public class ModalPaneSkin extends SkinBase<ModalPane> {

    protected @Nullable ModalPane control;

    protected final StackPane root;
    protected final ScrollPane scrollPane;
    protected final StackPane contentWrapper;

    protected final EventHandler<KeyEvent> keyHandler = createKeyHandler();
    protected final EventHandler<MouseEvent> mouseHandler = createMouseHandler();
    protected final ChangeListener<Animation.Status> animationInListener = createAnimationInListener();
    protected final ChangeListener<Animation.Status> animationOutListener = createAnimationOutListener();

    protected @Nullable List<ScrollBar> scrollbars;
    protected @Nullable Animation inTransition;
    protected @Nullable Animation outTransition;

    protected ModalPaneSkin(ModalPane control) {
        super(control);

        root = new StackPane();

        contentWrapper = new StackPane();
        contentWrapper.getStyleClass().add("scrollable-content");
        contentWrapper.setAlignment(Pos.CENTER);

        scrollPane = new ScrollPane();
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setFitToHeight(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setFitToWidth(true);
        scrollPane.setMaxHeight(20_000); // 未指定高度后滚动面板将无法工作
        scrollPane.setContent(contentWrapper);

        getChildren().add(scrollPane);
        control.getStyleClass().add("modal-pane");
        doHide();

        registerListeners();
    }

    protected void registerListeners() {
        registerChangeListener(getSkinnable().contentProperty(), _ -> {
            Node content = getSkinnable().getContent();

            // 转换为以节点为基础的
            if (inTransition != null && content != null) {
                inTransition.statusProperty().removeListener(animationInListener);
            }
            inTransition = null;

            if (outTransition != null && content != null) {
                outTransition.statusProperty().removeListener(animationOutListener);
            }
            outTransition = null;

            if (content != null) {
                contentWrapper.getChildren().setAll(content);
            } else {
                contentWrapper.getChildren().clear();
            }

            // JavaFX 将初始布局推迟到节点在现场第一个_shown_,
            // 这意味着使用节点界限的动画将无法奏效.
            // So, we have to call it manually to init boundsInParent beforehand.
            contentWrapper.layout();
        });

        registerChangeListener(getSkinnable().displayProperty(), _ -> {
            boolean display = getSkinnable().isDisplay();
            if (display) {
                show();
            } else {
                hide();
            }
        });

        registerChangeListener(getSkinnable().inTransitionFactoryProperty(), _ -> {
            // 让缓存值失效
            if (inTransition != null) {
                inTransition.statusProperty().removeListener(animationInListener);
            }
            inTransition = null;
        });

        registerChangeListener(getSkinnable().outTransitionFactoryProperty(), _ -> {
            // 让缓存值失效
            if (outTransition != null) {
                outTransition.statusProperty().removeListener(animationOutListener);
            }
            outTransition = null;
        });

        contentWrapper.paddingProperty().bind(getSkinnable().paddingProperty());
        contentWrapper.alignmentProperty().bind(getSkinnable().alignmentProperty());

        // 以按 ESC 隐藏覆盖。
        // 它只有在模式花板或其中一个孩子有重点时才起作用。
        scrollPane.addEventHandler(KeyEvent.KEY_PRESSED, keyHandler);

        // Hide overlay by clicking outside the content area. Don't use MOUSE_CLICKED,
        // 因为它与MUSESE_RELASED事件相同,因此无法阻止案件发生
        // 当用户在内容内按下鼠标按钮并在内容外放出时。
        scrollPane.addEventFilter(MouseEvent.MOUSE_PRESSED, mouseHandler);
    }

    @Override
    public void dispose() {
        super.dispose();

        unregisterChangeListeners(getSkinnable().contentProperty());
        unregisterChangeListeners(getSkinnable().displayProperty());
        unregisterChangeListeners(getSkinnable().inTransitionFactoryProperty());
        unregisterChangeListeners(getSkinnable().outTransitionFactoryProperty());

        contentWrapper.paddingProperty().unbind();
        contentWrapper.alignmentProperty().unbind();

        scrollPane.removeEventFilter(KeyEvent.KEY_PRESSED, keyHandler);
        scrollPane.removeEventFilter(MouseEvent.MOUSE_PRESSED, mouseHandler);
    }

    @SuppressWarnings("ShortCircuitBoolean")
    protected boolean isClickInArea(MouseEvent e, Node area) {
        return (e.getX() >= area.getLayoutX() & e.getX() <= area.getLayoutX() + area.getLayoutBounds().getWidth())
            && (e.getY() >= area.getLayoutY() & e.getY() <= area.getLayoutY() + area.getLayoutBounds().getHeight());
    }

    protected EventHandler<KeyEvent> createKeyHandler() {
        return event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                Node content  = getSkinnable().getContent();
                if (getSkinnable().getPersistent() && content != null) {
                    createCloseBlockedAnimation(content).playFromStart();
                } else {
                    hideAndConsume(event);
                }
            }
        };
    }

    protected EventHandler<MouseEvent> createMouseHandler() {
        return event -> {
            Node content = getSkinnable().getContent();
            if (event.getButton() != MouseButton.PRIMARY) {
                return;
            }

            if (content == null) {
                hideAndConsume(event);
                return;
            }

            if (isClickInArea(event, content)) {
                return;
            }

            if (scrollbars == null || scrollbars.isEmpty()) {
                scrollbars = scrollPane.lookupAll(".scroll-bar").stream()
                    .filter(node -> node instanceof ScrollBar)
                    .map(node -> (ScrollBar) node)
                    .toList();
            }

            var scrollBarClick = scrollbars.stream().anyMatch(scrollBar -> isClickInArea(event, scrollBar));
            if (!scrollBarClick) {
                if (getSkinnable().getPersistent()) {
                    createCloseBlockedAnimation(content).playFromStart();
                } else {
                    hideAndConsume(event);
                }
            }
        };
    }

    protected ChangeListener<Animation.Status> createAnimationInListener() {
        return (_, _, val) -> {
            if (val == Animation.Status.RUNNING) {
                doShow();
            }
        };
    }

    protected ChangeListener<Animation.Status> createAnimationOutListener() {
        return (_, _, val) -> {
            if (val == Animation.Status.STOPPED) {
                doHide();

                Node content = getSkinnable().getContent();
                if (content != null) {
                    Animations.reset(content);
                }
            }
        };
    }

    protected Timeline createCloseBlockedAnimation(Node content) {
        var t = Animations.zoomOut(content, Duration.millis(100), 0.98);
        t.setOnFinished(e -> Animations.reset(content));
        return t;
    }

    protected void show() {
        if (getSkinnable().getViewOrder() <= getSkinnable().getTopViewOrder()) {
            return;
        }

        Node content = getSkinnable().getContent();
        if (content == null) {
            doShow();
            return;
        }

        // JDK-8375363(JavaFX 27)的固定设备
        Animations.reset(content);

        if (inTransition == null && getSkinnable().getInTransitionFactory() != null) {
            inTransition = getSkinnable().getInTransitionFactory().apply(content);
            inTransition.statusProperty().addListener(animationInListener);
        }

        if (inTransition != null) {
            inTransition.playFromStart();
        } else {
            doShow();
        }
    }

    protected void hide() {
        if (getSkinnable().getViewOrder() >= ModalPane.Z_BACK) {
            return;
        }

        Node content = getSkinnable().getContent();
        if (content == null) {
            doHide();
            return;
        }

        if (outTransition == null && getSkinnable().getOutTransitionFactory() != null) {
            outTransition = getSkinnable().getOutTransitionFactory().apply(content);
            outTransition.statusProperty().addListener(animationOutListener);
        }

        if (outTransition != null) {
            outTransition.playFromStart();
        } else {
            doHide();
        }
    }

    protected void hideAndConsume(Event e) {
        hide();
        e.consume();
    }

    protected void doShow() {
        getSkinnable().setDisplay(true);
        getSkinnable().setOpacity(1);
        getSkinnable().setViewOrder(getSkinnable().getTopViewOrder());
    }

    protected void doHide() {
        getSkinnable().setOpacity(0);
        getSkinnable().setViewOrder(ModalPane.Z_BACK);
        getSkinnable().setDisplay(false);
    }
}
