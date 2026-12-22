/* SPDX-License-Identifier: MIT */

package atlantafx.sampler.page;

import atlantafx.base.controls.Spacer;
import atlantafx.base.controls.ToggleSwitch;
import atlantafx.base.theme.Styles;
import java.util.Objects;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.AccessibleRole;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.jspecify.annotations.Nullable;

// 此容器模拟 TabPane，规避原生 TabPane 的尺寸问题：
// https://bugs.openjdk.org/browse/JDK-8145490
public final class ExampleBox extends VBox {

    private static final PseudoClass SELECTED = PseudoClass.getPseudoClass("selected");
    private final ObjectProperty<@Nullable Label> selectedTab = new SimpleObjectProperty<>();
    private final ToggleSwitch stateToggle;

    public ExampleBox(Node preview, Snippet snippet) {
        this(preview, snippet, null);
    }

    public ExampleBox(Node preview, Snippet snippet, @Nullable Node description) {
        this(preview, snippet, description, "Preview", "Code", "copy source code");
    }

    public ExampleBox(Node preview, Snippet snippet, @Nullable Node description,
                      String previewLabel, String codeLabel, String copyLabel) {
        super();

        Objects.requireNonNull(preview, "preview");
        Objects.requireNonNull(snippet, "snippet");

        var previewTab = createTabLabel(previewLabel);
        var codeTab = createTabLabel(codeLabel);

        var copyBtn = new Button(copyLabel);
        copyBtn.setCursor(Cursor.HAND);
        copyBtn.setMinWidth(0);
        copyBtn.getStyleClass().addAll(Styles.FLAT, Styles.SMALL);

        stateToggle = new ToggleSwitch();
        stateToggle.setAccessibleText("Preview".equals(previewLabel) ? "Disable preview" : "禁用示例预览");
        HBox.setMargin(stateToggle, new Insets(0, 0, 0, 10));

        var tabs = new HBox(
            previewTab, codeTab,
            new Spacer(), copyBtn, stateToggle
        );
        tabs.getStyleClass().add("tabs");
        tabs.setAlignment(Pos.CENTER_LEFT);

        var content = new VBox();
        content.setMinWidth(0);
        content.setMinHeight(javafx.scene.layout.Region.USE_PREF_SIZE);
        setMinWidth(0);

        getStyleClass().add("example-box");
        if (description != null) {
            getChildren().add(description);
        }

        getChildren().addAll(tabs, content);

        // 初始化预览和源码的切换。

        stateToggle.selectedProperty().addListener((_, _, val) -> {
            if (selectedTab.get() == previewTab) {
                content.getChildren().forEach(c -> c.setDisable(val));
            }
        });

        copyBtn.setOnAction(_ -> {
            var cc = new ClipboardContent();
            cc.putString(snippet.getSourceCode());
            Clipboard.getSystemClipboard().setContent(cc);
        });

        selectedTab.addListener((_, old, val) -> {
            if (val == codeTab) {
                stateToggle.setDisable(true);
                content.getChildren().setAll(snippet.render());
            } else {
                stateToggle.setDisable(false);
                content.getChildren().setAll(preview);
            }

            if (old != null) {
                old.pseudoClassStateChanged(SELECTED, false);
            }
            if (val != null) {
                val.pseudoClassStateChanged(SELECTED, true);
            }
        });

        selectedTab.set(previewTab);
    }

    public void setAllowDisable(boolean allow) {
        stateToggle.setDisable(!allow);
        stateToggle.setVisible(allow);
        stateToggle.setManaged(allow);
    }

    private Label createTabLabel(String title) {
        var label = new Label(title);
        label.setOnMouseClicked(_ -> selectedTab.set(label));
        label.setFocusTraversable(true);
        label.setAccessibleRole(AccessibleRole.TAB_ITEM);
        label.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER || event.getCode() == KeyCode.SPACE) {
                selectedTab.set(label);
                event.consume();
            }
        });
        label.setMinWidth(0);
        label.setPrefWidth(120);
        label.setAlignment(Pos.CENTER);
        return label;
    }
}
