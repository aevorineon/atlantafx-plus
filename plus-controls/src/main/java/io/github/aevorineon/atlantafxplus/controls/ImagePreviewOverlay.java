package io.github.aevorineon.atlantafxplus.controls;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
/** 预览遮罩与图像在同一宿主里各自拥有图层。 */
final class ImagePreviewOverlay extends StackPane {
    private final Pane host;
    private final Node previousFocus;
    private final java.util.Map<Node,Boolean> background = new java.util.IdentityHashMap<>();
    ImagePreviewOverlay(Pane host) {
        this.host = host;
        previousFocus = host.getScene().getFocusOwner();
        getStyleClass().add("ap-image-overlay");
        setId("ap-image-overlay");
        setPickOnBounds(true);
        getStylesheets().add(Border.stylesheet());
        addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) { close(); event.consume(); }
            else if (event.getCode() == KeyCode.TAB) {
                var buttons = lookupAll(".button").stream().filter(Button.class::isInstance).map(Button.class::cast)
                    .filter(b -> !b.isDisabled() && b.isVisible())
                    .sorted(java.util.Comparator.comparingInt(ImagePreviewOverlay::focusOrder)).toList();
                if (buttons.isEmpty()) return;
                int index = getScene() == null ? -1 : buttons.indexOf(getScene().getFocusOwner());
                int step = event.isShiftDown() ? -1 : 1;
                buttons.get(index < 0 ? (step < 0 ? buttons.size() - 1 : 0) : Math.floorMod(index + step, buttons.size())).requestFocus();
                event.consume();
            }
        });
        sceneProperty().addListener((p, oldScene, newScene) -> {
            if (newScene == null && oldScene != null) {
                background.forEach((child, disabled) -> {
                    if (!child.disableProperty().isBound()) child.setDisable(disabled);
                });
                background.clear();
                if (previousFocus != null && previousFocus.getScene() == oldScene) previousFocus.requestFocus();
            }
        });
    }
    void open(ImageViewPane viewer) {
        getChildren().setAll(viewer);
        if (host instanceof AnchorPane) {
            AnchorPane.setTopAnchor(this,0d); AnchorPane.setRightAnchor(this,0d);
            AnchorPane.setBottomAnchor(this,0d); AnchorPane.setLeftAnchor(this,0d);
        }
        for (Node child : java.util.List.copyOf(host.getChildren())) {
            if (!child.disableProperty().isBound()) {
                background.put(child,child.isDisable());
                child.setDisable(true);
            }
        }
        host.getChildren().add(this);
        viewer.requestFocus();
    }
    void close() { if (getParent() == host) host.getChildren().remove(this); }
    static void place(Node child, Pos position, Insets margin) { StackPane.setAlignment(child,position); StackPane.setMargin(child,margin); }
    private static int focusOrder(Button button) { Object rank=button.getProperties().get("ap-media-focus-order"); return rank instanceof Integer i ? i : 100; }
}
