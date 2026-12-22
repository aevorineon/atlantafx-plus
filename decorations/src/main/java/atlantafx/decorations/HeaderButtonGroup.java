/* SPDX-License-Identifier: MIT */

package atlantafx.decorations;

import javafx.css.PseudoClass;
import javafx.scene.control.Control;
import javafx.scene.control.Skin;
import javafx.scene.layout.HeaderBar;
import javafx.scene.layout.HeaderButtonType;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Subscription;
import org.jspecify.annotations.Nullable;

import java.util.*;

/**
 * The HeaderButtonGroup represents a group consisting of one or more buttons
 * to control the window minimize, maximize, and close operations. The button
 * group uses the JavaFX stage {@link StageStyle#EXTENDED} and replaces the default
 * 按钮。
 *
 * <p>The group is styleable, and you can find a variety of predefined themes in the
 * {@link Decoration} enum.
 *
 * <p>Usage example:
 * <pre>{@code
 * var headerBar = new HeaderBar();
 *
 * var windowsButtons = HeaderButtonGroup.standardGroup();
 * windowsButtons.install(headerBar, stage);
 *
 * var root = new BorderPane();
 * root.setTop(headerBar);
 *
 * var scene = new Scene(root, 800, 600);
 * scene.getStylesheets().add(Decoration.WIN10_LIGHT.getStylesheet());
 *
 * stage.initStyle(StageStyle.EXTENDED);
 * stage.setScene(scene);
 * stage.setOnCloseRequest(e -> windowsButtons.uninstall(headerBar, stage));
 * stage.show();
 * }</pre>
 */
public class HeaderButtonGroup extends Control {

    protected static final PseudoClass PSEUDO_CLASS_MAXIMIZED = PseudoClass.getPseudoClass("maximized");
    protected static final PseudoClass PSEUDO_CLASS_INACTIVE = PseudoClass.getPseudoClass("inactive");
    protected static final String OS = System.getProperty("os.name", "generic").toLowerCase();
    protected static final boolean MAC = OS.contains("mac") || OS.contains("darwin");

    protected final List<HeaderButton> buttons;
    protected @Nullable Subscription stageMaximizedSubscription;
    protected @Nullable Subscription stageFocusedSubscription;

    /**
     * Creates a HeaderButtonGroup using the specified buttons.
     *
     * @param buttons 组合中要包含的按钮
     */
    public HeaderButtonGroup(HeaderButton... buttons) {
        this(Arrays.asList(buttons));
    }

    /**
     * Creates a HeaderButtonGroup using the specified list of buttons.
     *
     * @param buttons 组合中要包含的按钮列表
     */
    public HeaderButtonGroup(List<HeaderButton> buttons) {
        super();

        getStyleClass().add("header-button-group");
        this.buttons = Collections.unmodifiableList(buttons);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Skin<?> createDefaultSkin() {
        return new HeaderButtonGroupSkin(this);
    }

    /**
     * 返回该组组成的不可修改的按钮列表。
     */
    public List<HeaderButton> getButtons() {
        return buttons;
    }

    /**
     * 从组中返回指定类型的按钮。
     *
     * @param type 要取回的页眉按钮类型
     */
    public Optional<HeaderButton> getButton(HeaderButtonType type) {
        return getButtons().stream()
            .filter(button -> Objects.equals(type, button.getType()))
            .findFirst();
    }

    /**
     * See {@link #install(HeaderBar, Stage, Alignment)}.
     */
    public void install(HeaderBar headerBar, Stage stage) {
        install(headerBar, stage, Alignment.AUTO);
    }

    /**
     * Installs this HeaderButtonGroup to the specified HeaderBar and Stage.
     *
     * <p>这包括解除 JavaFX 默认值, 定位组
     * 根据给定的对齐,设置所需的听众
     * 要正确工作的装饰主题。
     *
     * @param headerBar the HeaderBar to which this group will be installed
     * @param stage     the Stage in which the HeaderBar is displayed
     * @param alignment 按钮组的对齐
     */
    public void install(HeaderBar headerBar, Stage stage, @Nullable Alignment alignment) {
        removeButtons(headerBar);

        switch (alignment) {
            case AUTO -> setAutoAlignment(headerBar);
            case LEADING -> headerBar.setLeft(this);
            case TRAILING -> headerBar.setRight(this);
            case null -> setAutoAlignment(headerBar);
        }

        if (stageMaximizedSubscription == null) {
            stageMaximizedSubscription = stage.maximizedProperty().subscribe(() -> {
                var scene = stage.getScene();
                if (scene != null && scene.getRoot() != null) {
                    scene.getRoot().pseudoClassStateChanged(PSEUDO_CLASS_MAXIMIZED, stage.isMaximized());
                }
            });
        }

        if (stageFocusedSubscription == null) {
            stageFocusedSubscription = stage.focusedProperty().subscribe(() -> {
                var scene = stage.getScene();
                if (scene != null && scene.getRoot() != null) {
                    scene.getRoot().pseudoClassStateChanged(PSEUDO_CLASS_INACTIVE, !stage.isFocused());
                }
            });
        }

        HeaderBar.setSystemButtonHeight(stage, 0);
    }

    /**
     * Uninstalls this HeaderButtonGroup from the specified HeaderBar and Stage.
     *
     * <p>This method is the opposite of {@link #install(HeaderBar, Stage, Alignment)}.
     *
     * @param headerBar the HeaderBar from which this group will be uninstalled
     * @param stage     the Stage in which the HeaderBar is displayed
     */
    public void uninstall(HeaderBar headerBar, Stage stage) {
        if (stageMaximizedSubscription != null) {
            stageMaximizedSubscription.unsubscribe();
            stageMaximizedSubscription = null;
        }

        if (stageFocusedSubscription != null) {
            stageFocusedSubscription.unsubscribe();
            stageFocusedSubscription = null;
        }

        removeButtons(headerBar);

        HeaderBar.setSystemButtonHeight(stage, HeaderBar.USE_DEFAULT_SIZE);
    }

    protected void setAutoAlignment(HeaderBar headerBar) {
        if (MAC) {
            headerBar.setLeft(this);
        } else {
            headerBar.setRight(this);
        }
    }

    protected void removeButtons(HeaderBar headerBar) {
        if (headerBar.getRight() == this) {
            headerBar.setRight(null);
        } else if (headerBar.getLeft() == this) {
            headerBar.setLeft(null);
        }
    }

    //*************************************************************************

    /**
     * 创建标准 {@code HeaderButtonGroup} (最小化,最大化,关闭).
     *
     * <p>根据操作系统自动调整按钮顺序.
     */
    public static HeaderButtonGroup standardGroup() {
        return standardGroup(MAC ? Alignment.LEADING : Alignment.TRAILING);
    }

    /**
     * 创建标准 {@code HeaderButtonGroup} ,并按下与指定对齐相匹配的按钮顺序。
     *
     * <p>如果对齐 {@link Alignment#LEADING} (或位于左侧),按钮被倒转
     * (Close -> Minimize -> Maximize). If {@link Alignment#TRAILING}, Windows order is used.
     */
    public static HeaderButtonGroup standardGroup(Alignment alignment) {
        boolean reverse = (alignment == Alignment.LEADING);
        return standardGroup(reverse);
    }

    /**
     * 创建包含最小化,最大化,关闭按钮的标准 {@code HeaderButtonGroup}.
     *
     * @param reverse 如果 true,将按钮按倒序排列(关闭 -> 最小化 -> 最大化)
     */
    public static HeaderButtonGroup standardGroup(boolean reverse) {
        if (reverse) {
            return new HeaderButtonGroup(
                new HeaderButton(HeaderButtonType.CLOSE),
                new HeaderButton(HeaderButtonType.ICONIFY),
                new HeaderButton(HeaderButtonType.MAXIMIZE)
            );
        } else {
            return new HeaderButtonGroup(
                new HeaderButton(HeaderButtonType.ICONIFY),
                new HeaderButton(HeaderButtonType.MAXIMIZE),
                new HeaderButton(HeaderButtonType.CLOSE)
            );
        }
    }

    /**
     * 创建工具 {@code HeaderButtonGroup} (最小化, 关闭)。
     *
     * <p>根据操作系统自动调整按钮顺序.
     */
    public static HeaderButtonGroup utilityGroup() {
        return utilityGroup(MAC ? Alignment.LEADING : Alignment.TRAILING);
    }

    /**
     * 创建一个与指定的对齐匹配的按键命令的功能 {@code HeaderButtonGroup}。
     *
     * <p>如果对齐 {@link Alignment#LEADING} (或位于左侧),按钮被倒转
     * (关闭 -> 最小化)。如果 {@link Alignment#TRAILING},则使用 Windows 顺序。
     */
    public static HeaderButtonGroup utilityGroup(Alignment alignment) {
        boolean reverse = (alignment == Alignment.LEADING);
        return utilityGroup(reverse);
    }

    /**
     * 创建包含最小化和关闭按钮的 {@code HeaderButtonGroup} 工具。
     *
     * @param reverse if true, places the buttons in reversed order (Close -> Minimize)
     */
    public static HeaderButtonGroup utilityGroup(boolean reverse) {
        if (reverse) {
            return new HeaderButtonGroup(
                new HeaderButton(HeaderButtonType.CLOSE),
                new HeaderButton(HeaderButtonType.ICONIFY)
            );
        } else {
            return new HeaderButtonGroup(
                new HeaderButton(HeaderButtonType.ICONIFY),
                new HeaderButton(HeaderButtonType.CLOSE)
            );
        }
    }

    /**
     * 创建一个由单个关闭按钮组成的 {@code HeaderButtonGroup}。
     */
    public static HeaderButtonGroup closeOnlyGroup() {
        return new HeaderButtonGroup(
            new HeaderButton(HeaderButtonType.CLOSE)
        );
    }
}
