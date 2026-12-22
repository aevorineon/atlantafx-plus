/* SPDX-License-Identifier: MIT */

package atlantafx.base.layout;

import java.util.Comparator;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.Timeline;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ListChangeListener;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.layout.AnchorPane;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import org.jspecify.annotations.Nullable;

/**
 * 代表一个在甲板上显示所有子节点的相片,
 * 中,每次只能看到一个节点。它<b>不维护任何节点
 * 序列 </b> (模式),但只考虑顶端节点,该节点可以更改
 * by various transition effects.<p/>
 *
 * <h3> 查看顺序 </h3>
 *
 * <p>DeckPane管理着其子孙的{@link Node#viewOrderProperty()}.
 * 可见节点总是有最高的视图顺序值,而其余的节点
 * 默认值为零。按照此逻辑,不能设置
 * 儿童节点浏览命令是手动的,因为它会打破合同.
 *
 * <p>如果所有子节点的视图顺序值相同( 创建后为默认状态)
 * a new DeckPane), they are displayed in order specified by the root container, which
 * is {@link AnchorPane}. When a node is removed from the pane, its view order is
 * 自动恢复。
 */
public class DeckPane extends AnchorPane {

    protected static final Comparator<Node> Z_COMPARATOR = Comparator.comparingDouble(Node::getViewOrder);

    // 过渡持续时,动画节点必须位于顶端
    protected static final int Z_ANIMATED_IN = -20;
    protected static final int Z_ANIMATED_OUT = -15;

    // 最顶端的甲板节点
    protected static final int Z_DECK_TOP = -10;

    // 其余的节点
    protected static final int Z_DEFAULT = 0;

    /**
     * 创建新的空 DeckPane.
     */
    public DeckPane() {
        super();

        getChildren().addListener((ListChangeListener<Node>) change -> {
            while (change.next()) {
                // 恢复已删除节点的视图顺序
                if (change.wasRemoved()) {
                    change.getRemoved().forEach(node -> node.setViewOrder(Z_DEFAULT));
                }
            }
        });
    }

    /**
     * 与给定的孩子创建 DeckPane.
     *
     * @param children 此窗格初始包含的子节点。
     */
    public DeckPane(Node... children) {
        this();
        getChildren().addAll(children);
    }

    /**
     * 返回最高视图顺序值的节点,或
     * 如果所有子节点的视图顺序值都相同,则最后一个节点.
     */
    public @Nullable Node getTopNode() {
        var size = getChildren().size();

        if (size == 0) {
            return null;
        }

        return getChildren().stream()
            // 如果两个元素具有等分 viewOrder,则最后胜负
            // 与默认的分( ) 执行不同
            .reduce((o1, o2) -> Z_COMPARATOR.compare(o1, o2) >= 0 ? o2 : o1)
            // 如果都平等, 则返回最后一个节点
            .orElse(getChildren().get(size - 1));
    }

    /**
     * 在顶部设置给定的节点而不播放任何过渡。
     * 如果那个节点没有被加入到面板里,就什么都不做.
     *
     * @param target 要置于顶层的节点。
     */
    public void setTopNode(Node target) {
        if (!getChildren().contains(target)) {
            return;
        }

        var topNode = getTopNode();

        if (topNode == null || topNode == target) {
            return;
        }

        setViewOrder(topNode, Z_DEFAULT);
        setViewOrder(target, Z_DECK_TOP);
    }

    /**
     * 将当前顶端节点视图顺序设定为默认值.
     */
    public void resetTopNode() {
        var topNode = getTopNode();
        if (topNode != null) {
            setViewOrder(topNode, Z_DEFAULT);
        }
    }

    /**
     * 将给定的节点添加到窗格上,并将其绑入窗格边缘
     * using the provided offset. See {@link AnchorPane#setTopAnchor(Node, Double)}
     * 参考文献。
     *
     * @param offset 指定节点的相抵值。
     * @param nodes  要添加的节点数组。
     */
    public void addChildren(Insets offset, Node... nodes) {
        for (var node : nodes) {
            AnchorPane.setTopAnchor(node, offset.getTop());
            AnchorPane.setRightAnchor(node, offset.getRight());
            AnchorPane.setBottomAnchor(node, offset.getBottom());
            AnchorPane.setLeftAnchor(node, offset.getLeft());
        }
        getChildren().addAll(nodes);
    }

    /**
     * 播放时将目标节点放在窗帘上方
     * 从下到上刷取过渡。如果窗格不包含
     * 该节点,将在播放过渡前被添加到结尾.
     *
     * @param target 要置于顶层的节点。
     */
    public void swipeUp(Node target) {
        var topNode = getTopNode();

        if (!prepareAndCheck(topNode, target)) {
            return;
        }

        Objects.requireNonNull(topNode);
        if (Duration.ZERO.equals(getAnimationDuration())) {
            onTransitionFinished(topNode, target);
            return;
        }

        setViewOrder(topNode, Z_ANIMATED_OUT);
        setViewOrder(target, Z_ANIMATED_IN);

        var transition = new ParallelTransition(
            moveYUpFromTopBorderToOffCanvas(topNode),  // out
            moveYUpFromBottomBorderToTopBorder(target) // in
        );
        transition.setOnFinished(_ -> onTransitionFinished(topNode, target));
        setAnimationActive(true);
        transition.play();
    }

    /**
     * 播放时将目标节点放在窗帘上方
     * 从上到下刷取过渡。如果窗格不包含
     * 该节点,将在播放过渡前被添加到结尾.
     *
     * @param target 要置于顶层的节点。
     */
    public void swipeDown(Node target) {
        var topNode = getTopNode();

        if (!prepareAndCheck(topNode, target)) {
            return;
        }

        Objects.requireNonNull(topNode);
        if (Duration.ZERO.equals(getAnimationDuration())) {
            onTransitionFinished(topNode, target);
            return;
        }

        setViewOrder(topNode, Z_ANIMATED_OUT);
        setViewOrder(target, Z_ANIMATED_IN);

        var transition = new ParallelTransition(
            moveYDownFromTopBorderToBottomBorder(topNode), // out
            moveYDownFromOffCanvasToTopBorder(target)      // in
        );
        transition.setOnFinished(_ -> onTransitionFinished(topNode, target));
        setAnimationActive(true);
        transition.play();
    }

    /**
     * 播放时将目标节点放在窗帘上方
     * 从右向左刷新转换。如果窗格不包含
     * 该节点,将在播放过渡前被添加到结尾.
     *
     * @param target 要置于顶层的节点。
     */
    public void swipeLeft(Node target) {
        var topNode = getTopNode();

        if (!prepareAndCheck(topNode, target)) {
            return;
        }

        Objects.requireNonNull(topNode);
        if (Duration.ZERO.equals(getAnimationDuration())) {
            onTransitionFinished(topNode, target);
            return;
        }

        setViewOrder(topNode, Z_ANIMATED_OUT);
        setViewOrder(target, Z_ANIMATED_IN);

        var transition = new ParallelTransition(
            moveXLeftFromLeftBorderToOffCanvas(topNode), // out
            moveXLeftFromRightBorderToLeftBorder(target)  // in
        );
        transition.setOnFinished(_ -> onTransitionFinished(topNode, target));
        setAnimationActive(true);
        transition.play();
    }

    /**
     * 播放时将目标节点放在窗帘上方
     * 从左向右刷新转换。如果窗格不包含
     * 该节点,将在播放过渡前被添加到结尾.
     *
     * @param target 要置于顶层的节点。
     */
    public void swipeRight(Node target) {
        var topNode = getTopNode();

        if (!prepareAndCheck(topNode, target)) {
            return;
        }

        Objects.requireNonNull(topNode);
        if (Duration.ZERO.equals(getAnimationDuration())) {
            onTransitionFinished(topNode, target);
            return;
        }

        setViewOrder(topNode, Z_ANIMATED_OUT);
        setViewOrder(target, Z_ANIMATED_IN);

        var transition = new ParallelTransition(
            moveXRightFromLeftBorderToRightBorder(topNode), // out
            moveXRightFromOffCanvasToLeftBorder(target)     // in
        );
        transition.setOnFinished(_ -> onTransitionFinished(topNode, target));
        setAnimationActive(true);
        transition.play();
    }

    /**
     * 播放时将目标节点放在窗帘上方
     * 滑动从下到上过渡。如果窗格不包含
     * 该节点,将在播放过渡前被添加到结尾.
     *
     * @param target 要置于顶层的节点。
     */
    public void slideUp(Node target) {
        var topNode = getTopNode();

        if (!prepareAndCheck(topNode, target)) {
            return;
        }

        Objects.requireNonNull(topNode);
        if (Duration.ZERO.equals(getAnimationDuration())) {
            onTransitionFinished(topNode, target);
            return;
        }

        setViewOrder(topNode, Z_ANIMATED_OUT);
        setViewOrder(target, Z_ANIMATED_IN);

        var transition = moveYUpFromBottomBorderToTopBorder(target);
        transition.setOnFinished(_ -> onTransitionFinished(topNode, target));
        setAnimationActive(true);
        transition.play();
    }

    /**
     * 播放时将目标节点放在窗帘上方
     * 幻灯片从上到下过渡。如果窗格不包含
     * 该节点,将在播放过渡前被添加到结尾.
     *
     * @param target 要置于顶层的节点。
     */
    public void slideDown(Node target) {
        var topNode = getTopNode();

        if (!prepareAndCheck(topNode, target)) {
            return;
        }

        Objects.requireNonNull(topNode);
        if (Duration.ZERO.equals(getAnimationDuration())) {
            onTransitionFinished(topNode, target);
            return;
        }

        setViewOrder(topNode, Z_ANIMATED_OUT);
        setViewOrder(target, Z_ANIMATED_IN);

        var transition = moveYDownFromOffCanvasToTopBorder(target);
        transition.setOnFinished(_ -> onTransitionFinished(topNode, target));
        setAnimationActive(true);
        transition.play();
    }

    /**
     * 播放时将目标节点放在窗帘上方
     * 幻灯片从右向左过渡。如果窗格不包含
     * 该节点,将在播放过渡前被添加到结尾.
     *
     * @param target 要置于顶层的节点。
     */
    public void slideLeft(Node target) {
        var topNode = getTopNode();

        if (!prepareAndCheck(topNode, target)) {
            return;
        }

        Objects.requireNonNull(topNode);
        if (Duration.ZERO.equals(getAnimationDuration())) {
            onTransitionFinished(topNode, target);
            return;
        }

        setViewOrder(topNode, Z_ANIMATED_OUT);
        setViewOrder(target, Z_ANIMATED_IN);

        var transition = moveXLeftFromRightBorderToLeftBorder(target);
        transition.setOnFinished(_ -> onTransitionFinished(topNode, target));
        setAnimationActive(true);
        transition.play();
    }

    /**
     * 播放时将目标节点放在窗帘上方
     * 幻灯片从左到右的转换。如果窗格不包含
     * 该节点,将在播放过渡前被添加到结尾.
     *
     * @param target 要置于顶层的节点。
     */
    public void slideRight(Node target) {
        var topNode = getTopNode();

        if (!prepareAndCheck(topNode, target)) {
            return;
        }

        Objects.requireNonNull(topNode);
        if (Duration.ZERO.equals(getAnimationDuration())) {
            onTransitionFinished(topNode, target);
            return;
        }

        setViewOrder(topNode, Z_ANIMATED_OUT);
        setViewOrder(target, Z_ANIMATED_IN);

        var transition = moveXRightFromOffCanvasToLeftBorder(target);
        transition.setOnFinished(_ -> onTransitionFinished(topNode, target));
        setAnimationActive(true);
        transition.play();
    }

    //*************************************************************************
    // 属性                                                            //
    //*************************************************************************

    /**
     * 表示在更改顶端节点时所播放的过渡效果的持续时间.
     */
    public ObjectProperty<Duration> animationDurationProperty() {
        return animationDuration;
    }

    protected final ObjectProperty<Duration> animationDuration =
        new SimpleObjectProperty<>(this, "animationDuration", Duration.seconds(1));

    public Duration getAnimationDuration() {
        return animationDuration.get();
    }

    public void setAnimationDuration(@Nullable Duration animationDuration) {
        this.animationDuration.set(Objects.requireNonNullElse(animationDuration, Duration.ZERO));
    }

    /**
     * 显示过渡是否在进行中. 订阅此属性
     * 当动画开始或完成时通知。
     */
    public ReadOnlyBooleanProperty animationActiveProperty() {
        return animationActive.getReadOnlyProperty();
    }

    protected final ReadOnlyBooleanWrapper animationActive =
        new ReadOnlyBooleanWrapper(this, "animationActive");

    public boolean isAnimationActive() {
        return animationActive.get();
    }

    protected void setAnimationActive(boolean animationActive) {
        this.animationActive.set(animationActive);
    }

    /**
     * 设置在 DeckPane 顶端设置节点前的调用动作.
     */
    public ObjectProperty<@Nullable Consumer<Node>> beforeShowCallbackProperty() {
        return beforeShowCallback;
    }

    protected final ObjectProperty<@Nullable Consumer<Node>> beforeShowCallback =
        new SimpleObjectProperty<>(this, "beforeShowCallback");

    public @Nullable Consumer<Node> getBeforeShowCallback() {
        return beforeShowCallback.get();
    }

    public void setBeforeShowCallback(@Nullable Consumer<Node> callback) {
        this.beforeShowCallback.set(callback);
    }

    protected void runBeforeShowCallback(Node node) {
        if (getBeforeShowCallback() != null) {
            getBeforeShowCallback().accept(node);
        }
    }

    /**
     * 设置从 DeckPane从顶端删除顶端节点后要调用的调用动作.
     */
    public ObjectProperty<@Nullable Consumer<Node>> afterHideCallbackProperty() {
        return afterHideCallback;
    }

    protected final ObjectProperty<@Nullable Consumer<Node>> afterHideCallback =
        new SimpleObjectProperty<>(this, "afterHideCallback");

    public @Nullable Consumer<Node> getAfterHideCallback() {
        return afterHideCallback.get();
    }

    public void setAfterHideCallback(@Nullable Consumer<Node> callback) {
        this.afterHideCallback.set(callback);
    }

    protected void runAfterHideCallback(Node node) {
        if (getAfterHideCallback() != null) {
            getAfterHideCallback().accept(node);
        }
    }

    //*************************************************************************
    // Internal API                                                          //
    //*************************************************************************

    /**
     * 核实过渡是可能的,并准备初始条件.
     */
    @SuppressWarnings("BooleanMethodIsAlwaysInverted")
    protected boolean prepareAndCheck(@Nullable Node topNode, @Nullable Node target) {
        if (topNode == null || target == null || target == topNode || isAnimationActive()) {
            return false;
        }

        if (!getChildren().contains(target)) {
            getChildren().add(target);
        }

        runBeforeShowCallback(target);

        return true;
    }

    /**
     * 过渡完成后清理属性.
     */
    protected void onTransitionFinished(Node topNode, Node target) {
        resetNode(topNode);
        resetNode(target);

        setViewOrder(topNode, Z_DEFAULT);
        setViewOrder(target, Z_DECK_TOP);

        runAfterHideCallback(topNode);
        setAnimationActive(false);
    }

    protected Timeline moveYUpFromTopBorderToOffCanvas(Node node) {
        var clip = new Rectangle();
        clip.setWidth(getWidth());
        node.setClip(clip);

        // 参与动画的属性
        clip.setHeight(getHeight());
        clip.translateYProperty().set(0);
        node.translateYProperty().set(0);

        var timeline = new Timeline();
        timeline.getKeyFrames().add(
            new KeyFrame(
                animationDuration.getValue(),
                new KeyValue(clip.heightProperty(), 0),
                new KeyValue(clip.translateYProperty(), getHeight()),
                new KeyValue(node.translateYProperty(), -getHeight())
            ));

        return timeline;
    }

    protected Timeline moveYUpFromBottomBorderToTopBorder(Node node) {
        var clip = new Rectangle();
        clip.setWidth(getWidth());
        node.setClip(clip);

        // 参与动画的属性
        clip.setHeight(0);
        node.translateYProperty().set(getHeight());

        var timeline = new Timeline();

        timeline.getKeyFrames().add(
            new KeyFrame(
                animationDuration.getValue(),
                new KeyValue(clip.heightProperty(), getHeight()),
                new KeyValue(node.translateYProperty(), 0)
            ));

        return timeline;
    }

    protected Timeline moveYDownFromTopBorderToBottomBorder(Node node) {
        var clip = new Rectangle();
        clip.setWidth(getWidth());
        node.setClip(clip);

        // 参与动画的属性
        clip.setHeight(getHeight());
        node.translateYProperty().set(0);

        var timeline = new Timeline();
        timeline.getKeyFrames().add(
            new KeyFrame(
                animationDuration.getValue(),
                new KeyValue(clip.heightProperty(), 0),
                new KeyValue(node.translateYProperty(), getHeight())
            ));

        return timeline;
    }

    protected Timeline moveYDownFromOffCanvasToTopBorder(Node node) {
        var clip = new Rectangle();
        clip.setWidth(getWidth());
        node.setClip(clip);

        // 参与动画的属性
        clip.setHeight(0);
        clip.translateYProperty().set(getHeight());
        node.translateYProperty().set(-getHeight());

        var timeline = new Timeline();

        timeline.getKeyFrames().add(
            new KeyFrame(
                animationDuration.getValue(),
                new KeyValue(clip.heightProperty(), getHeight()),
                new KeyValue(clip.translateYProperty(), 0),
                new KeyValue(node.translateYProperty(), 0)
            ));

        return timeline;
    }

    protected Timeline moveXLeftFromLeftBorderToOffCanvas(Node node) {
        var clip = new Rectangle();
        clip.setHeight(getHeight());
        node.setClip(clip);

        // 参与动画的属性
        clip.setWidth(getWidth());
        clip.translateXProperty().set(0);
        node.translateXProperty().set(0);

        var timeline = new Timeline();
        timeline.getKeyFrames().add(
            new KeyFrame(
                animationDuration.getValue(),
                new KeyValue(clip.widthProperty(), 0),
                new KeyValue(clip.translateXProperty(), getWidth()),
                new KeyValue(node.translateXProperty(), -getWidth())
            ));

        return timeline;
    }

    protected Timeline moveXLeftFromRightBorderToLeftBorder(Node node) {
        var clip = new Rectangle();
        clip.setHeight(getHeight());
        node.setClip(clip);

        // 参与动画的属性
        clip.setWidth(0);
        node.translateXProperty().set(getWidth());

        var timeline = new Timeline();

        timeline.getKeyFrames().add(
            new KeyFrame(
                animationDuration.getValue(),
                new KeyValue(clip.widthProperty(), getWidth()),
                new KeyValue(node.translateXProperty(), 0)
            ));

        return timeline;
    }

    protected Timeline moveXRightFromLeftBorderToRightBorder(Node node) {
        var clip = new Rectangle();
        clip.setHeight(getHeight());
        node.setClip(clip);

        // 参与动画的属性
        clip.setWidth(getWidth());
        node.translateXProperty().set(0);

        var timeline = new Timeline();
        timeline.getKeyFrames().add(
            new KeyFrame(
                animationDuration.getValue(),
                new KeyValue(clip.widthProperty(), 0),
                new KeyValue(node.translateXProperty(), getWidth())
            ));

        return timeline;
    }

    protected Timeline moveXRightFromOffCanvasToLeftBorder(Node node) {
        var clip = new Rectangle();
        clip.setHeight(getHeight());
        node.setClip(clip);

        // 参与动画的属性
        clip.setWidth(0);
        clip.translateXProperty().set(getWidth());
        node.translateXProperty().set(-getWidth());

        var timeline = new Timeline();

        timeline.getKeyFrames().add(
            new KeyFrame(
                animationDuration.getValue(),
                new KeyValue(clip.widthProperty(), getWidth()),
                new KeyValue(clip.translateXProperty(), 0),
                new KeyValue(node.translateXProperty(), 0)
            ));

        return timeline;
    }

    /**
     * 将给定的节点重置到默认状态.
     */
    protected void resetNode(Node node) {
        node.setClip(null);
        node.setTranslateX(0);
        node.setTranslateY(0);
    }

    /**
     * 设置节点视图顺序。只接受预先定义的值
     * to avoid messing up with magical numbers.
     */
    protected void setViewOrder(Node node, int viewOrder) {
        if (viewOrder == Z_DEFAULT
            || viewOrder == Z_DECK_TOP
            || viewOrder == Z_ANIMATED_IN
            || viewOrder == Z_ANIMATED_OUT) {
            node.setViewOrder(viewOrder);
        } else {
            throw new IllegalArgumentException("Unknown view order value: " + viewOrder);
        }
    }
}
