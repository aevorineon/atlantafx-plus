/* SPDX-License-Identifier: MIT */
package atlantafx.sampler.page.puls;

import atlantafx.base.controls.Message;
import atlantafx.base.theme.Styles;
import java.util.EnumMap;
import java.util.List;
import javafx.animation.PauseTransition;
import javafx.beans.InvalidationListener;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.util.Duration;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2OutlinedAL;

/** 这里只用 Popup 放置原版 AtlantaFX Message，不创建 Puls 消息。 */
final class AtlantaMessagePositions {
    private AtlantaMessagePositions() { }

    //snippet_1:start
    static Node create() {
        record Severity(String name, String style, Material2OutlinedAL icon, String fill) {
            @Override public String toString() { return name; }
        }
        var primary = new Severity("Primary · 主要", Styles.ACCENT, Material2OutlinedAL.INFO,
            "ladder(-color-bg-overlay, #a4c9ff 0%, #a4c9ff 45%, #2457aa 55%, #2457aa 100%)");
        var info = new Severity("Info · 信息", "", Material2OutlinedAL.INFO,
            "ladder(-color-bg-overlay, #b7b7b7 0%, #b7b7b7 45%, #606060 55%, #606060 100%)");
        var tone = new ComboBox<Severity>();
        tone.getItems().setAll(
            primary,
            new Severity("Success · 成功", Styles.SUCCESS, Material2OutlinedAL.CHECK_CIRCLE_OUTLINE, "-color-success-fg"),
            new Severity("Warning · 警告", Styles.WARNING, Material2OutlinedAL.ERROR_OUTLINE, "-color-warning-fg"),
            info,
            new Severity("Error · 错误", Styles.DANGER, Material2OutlinedAL.CANCEL, "-color-danger-fg"));
        tone.setValue(primary);
        tone.setId("atlanta-message-tone");
        tone.setAccessibleText("AtlantaFX 消息类型");

        var host = new GridPane();
        host.setHgap(8);
        host.setVgap(8);
        var manual = new CheckBox("手动关闭");
        manual.setId("atlanta-message-manual");
        var clear = new Button("关闭所有 AtlantaFX 消息");
        clear.setId("atlanta-message-clear");
        var active = new EnumMap<Pos, Popup>(Pos.class);

        // 每个方位都有独立生命周期，并锚定当前窗口而非整块显示器。
        java.util.function.BiConsumer<Pos, String> show = (position, caption) -> {
            var scene = host.getScene();
            if (scene == null || scene.getWindow() == null || !scene.getWindow().isShowing()) return;
            var owner = scene.getWindow();
            var severity = tone.getValue();
            if (severity == null) return;
            var previous = active.remove(position);
            if (previous != null) previous.hide();

            var glyph = new FontIcon(severity.icon());
            glyph.setAccessibleText(severity.name());
            glyph.setStyle("-fx-icon-color: " + severity.fill() + "; -fx-icon-size: 20px;");
            var card = new Message(caption + " · " + severity.name(),
                "这条消息由 AtlantaFX Message 显示。", glyph);
            card.setId("atlanta-nine-message");
            card.setAccessibleText(caption + " " + severity.name());
            card.setMinWidth(0);
            if (!severity.style().isEmpty()) card.getStyleClass().add(severity.style());

            var popup = new Popup();
            popup.getContent().add(card);
            popup.setAutoFix(false);
            popup.setAutoHide(false);
            popup.setHideOnEscape(true);
            card.setOnClose(_ -> popup.hide());
            var timeout = new PauseTransition(Duration.seconds(2.8));
            timeout.setOnFinished(_ -> popup.hide());

            InvalidationListener place = _ -> {
                var window = scene.getRoot().localToScreen(scene.getRoot().getLayoutBounds());
                if (window == null || !popup.isShowing()) return;
                double w = Math.max(90, Math.min(272, window.getWidth() - 28));
                if (card.getPrefWidth() != w) card.setPrefWidth(w);
                double width = popup.getWidth();
                double height = popup.getHeight();
                double hgap = Math.min(14, Math.max(0, (window.getWidth() - width) / 2));
                double vgap = Math.min(14, Math.max(0, (window.getHeight() - height) / 2));
                popup.setX(switch (position.getHpos()) {
                    case LEFT -> window.getMinX() + hgap;
                    case CENTER -> window.getCenterX() - width / 2;
                    case RIGHT -> window.getMaxX() - width - hgap;
                });
                popup.setY(switch (position.getVpos()) {
                    case TOP -> window.getMinY() + vgap;
                    case CENTER, BASELINE -> window.getCenterY() - height / 2;
                    case BOTTOM -> window.getMaxY() - height - vgap;
                });
            };
            InvalidationListener updateTheme = _ -> {
                var popupScene = popup.getScene();
                if (popupScene == null) return;
                popupScene.setUserAgentStylesheet(scene.getUserAgentStylesheet());
                popupScene.getStylesheets().setAll(scene.getStylesheets());
            };
            var geometry = List.of(scene.widthProperty(), scene.heightProperty(), owner.xProperty(),
                owner.yProperty(), popup.widthProperty(), popup.heightProperty());
            InvalidationListener detach = _ -> popup.hide();
            popup.setOnHidden(_ -> {
                timeout.stop();
                geometry.forEach(property -> property.removeListener(place));
                scene.userAgentStylesheetProperty().removeListener(updateTheme);
                scene.getStylesheets().removeListener(updateTheme);
                host.sceneProperty().removeListener(detach);
                active.remove(position, popup);
            });
            card.setPrefWidth(Math.max(90, Math.min(272, scene.getWidth() - 28)));
            popup.show(owner);
            updateTheme.invalidated(scene.userAgentStylesheetProperty());
            card.applyCss();
            card.autosize();
            card.layout();
            active.put(position, popup);
            geometry.forEach(property -> property.addListener(place));
            scene.userAgentStylesheetProperty().addListener(updateTheme);
            scene.getStylesheets().addListener(updateTheme);
            host.sceneProperty().addListener(detach);
            place.invalidated(scene.widthProperty());
            if (!manual.isSelected()) timeout.playFromStart();
        };

        var positions = List.of(Pos.TOP_LEFT, Pos.TOP_CENTER, Pos.TOP_RIGHT,
            Pos.CENTER_LEFT, Pos.CENTER, Pos.CENTER_RIGHT, Pos.BOTTOM_LEFT, Pos.BOTTOM_CENTER, Pos.BOTTOM_RIGHT);
        var names = List.of("左上", "上方居中", "右上", "左侧居中", "正中央", "右侧居中", "左下", "下方居中", "右下");
        for (int index = 0; index < positions.size(); index++) {
            var position = positions.get(index);
            String caption = names.get(index);
            var command = new Button(caption);
            command.setMaxWidth(Double.MAX_VALUE);
            command.setId("atlanta-message-" + position.name().toLowerCase(java.util.Locale.ROOT).replace('_', '-'));
            command.setOnAction(_ -> show.accept(position, caption));
            host.add(command, index % 3, index / 3);
        }
        clear.setOnAction(_ -> List.copyOf(active.values()).forEach(Popup::hide));
        return new VBox(10, new FlowPane(8, 8, new Label("消息类型"), tone, manual, clear), host);
    }
    //snippet_1:end
}
