package io.github.aevorineon.atlantafxpuls.controls;

import javafx.beans.InvalidationListener;
import javafx.event.EventHandler;
import javafx.event.ActionEvent;
import javafx.beans.WeakInvalidationListener;
import javafx.beans.property.*;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.geometry.Rectangle2D;
import javafx.css.PseudoClass;
import java.util.Objects;

/** 可显示图片、文字或占位节点的头像；图像失败时自动回退。 */
public final class Avatar extends StackPane {
    public enum Shape { CIRCLE, SQUARE }
    /** 对应图像容器的五种适配规则。 */
    public enum Fit { FILL, CONTAIN, COVER, NONE, SCALE_DOWN }
    private static final PseudoClass SQUARE = PseudoClass.getPseudoClass("square");
    private final Label label = new Label();
    private final StackPane fallback = new StackPane(label);
    private final ImageView photo = new ImageView();
    private final StackPane photoSlot = new StackPane(photo);
    private final ObjectProperty<Fit> imageFit = new SimpleObjectProperty<>(this,"imageFit",Fit.COVER);
    private final ObjectProperty<EventHandler<ActionEvent>> onImageError = new SimpleObjectProperty<>(this,"onImageError");
    private Image lastFailed;
    private final StringProperty initials = new SimpleStringProperty(this, "initials", "");
    private final ObjectProperty<Node> placeholder = new SimpleObjectProperty<>(this, "placeholder");
    private final ObjectProperty<Image> image = new SimpleObjectProperty<>(this, "image");
    private final ObjectProperty<Shape> shape = new SimpleObjectProperty<>(this, "avatarShape", Shape.CIRCLE);
    private final DoubleProperty avatarSize = new SimpleDoubleProperty(this, "avatarSize", 40);
    private final ReadOnlyBooleanWrapper imageReady = new ReadOnlyBooleanWrapper(this, "imageReady");
    private final InvalidationListener photoState = ignored -> refresh();
    private final WeakInvalidationListener imageListener = new WeakInvalidationListener(photoState);
    public Avatar() { this("", 40); }
    public Avatar(String initials) { this(initials, 40); }
    public Avatar(String initials, double size) {
        getStyleClass().add("puls-avatar");
        setAlignment(Pos.CENTER);
        label.getStyleClass().add("puls-avatar-initials");
        label.textProperty().bind(this.initials);
        photo.imageProperty().bind(image);
        photoSlot.getStyleClass().add("puls-avatar-photo");
        photoSlot.visibleProperty().bind(imageReady);
        fallback.visibleProperty().bind(imageReady.not());
        getChildren().addAll(fallback, photoSlot);
        image.addListener((obs, old, next) -> {
            if (old != null) { old.errorProperty().removeListener(imageListener); old.progressProperty().removeListener(imageListener); }
            if (next != null) { next.errorProperty().addListener(imageListener); next.progressProperty().addListener(imageListener); }
            lastFailed=null;
            refresh();
        });
        shape.addListener(photoState);
        imageFit.addListener(photoState);
        avatarSize.addListener(photoState);
        placeholder.addListener((obs, old, next) -> fallback.getChildren().setAll(next == null ? label : next));
        this.initials.addListener((obs, old, next) -> setAccessibleText(next));
        setInitials(initials);
        setAvatarSize(size);
        refresh();
    }
    private void refresh() {
        double size = getAvatarSize();
        if (!Double.isFinite(size) || size < 12) size = 40;
        boolean square = getAvatarShape() == Shape.SQUARE;
        pseudoClassStateChanged(SQUARE, square);
        setMinSize(size, size); setPrefSize(size, size); setMaxSize(size, size);
        photoSlot.setMinSize(size,size); photoSlot.setPrefSize(size,size); photoSlot.setMaxSize(size,size);
        photoSlot.setClip(square ? new Rectangle(size, size) : new Circle(size / 2, size / 2, size / 2));
        var source = getImage();
        if (source != null && !source.isError() && (source.getProgress() == 1 || source instanceof WritableImage)
                && source.getWidth() > 0 && source.getHeight() > 0) {
            double w=source.getWidth(), h=source.getHeight(), side=Math.min(w,h);
            Fit fit = Objects.requireNonNullElse(getImageFit(),Fit.COVER);
            photo.setViewport(fit==Fit.COVER ? new Rectangle2D((w-side)/2,(h-side)/2,side,side) : null);
            photo.setPreserveRatio(fit!=Fit.FILL && fit!=Fit.COVER);
            double box = switch(fit) {
                case NONE -> 0;
                case SCALE_DOWN -> Math.min(size,Math.max(w,h));
                default -> size;
            };
            photo.setFitWidth(box); photo.setFitHeight(box);
            imageReady.set(true);
        } else {
            photo.setViewport(null);
            imageReady.set(false);
            if (source!=null && source.isError() && source!=lastFailed) {
                lastFailed=source;
                var handler=getOnImageError();
                if (handler!=null) handler.handle(new ActionEvent(this,this));
            }
        }
    }
    public Fit getImageFit() { return imageFit.get(); }
    public void setImageFit(Fit value) { imageFit.set(Objects.requireNonNull(value)); }
    public ObjectProperty<Fit> imageFitProperty() { return imageFit; }
    public EventHandler<ActionEvent> getOnImageError() { return onImageError.get(); }
    public void setOnImageError(EventHandler<ActionEvent> value) { onImageError.set(value); }
    public ObjectProperty<EventHandler<ActionEvent>> onImageErrorProperty() { return onImageError; }
    public final StringProperty initialsProperty() { return initials; }
    public final String getInitials() { return initials.get(); }
    public final void setInitials(String text) { initials.set(Objects.requireNonNullElse(text,"")); }
    public final ObjectProperty<Node> placeholderProperty() { return placeholder; }
    public final Node getPlaceholder() { return placeholder.get(); }
    public final void setPlaceholder(Node value) { placeholder.set(value); }
    public final ObjectProperty<Image> imageProperty() { return image; }
    public final Image getImage() { return image.get(); }
    public final void setImage(Image value) { image.set(value); }
    public final ObjectProperty<Shape> avatarShapeProperty() { return shape; }
    public final Shape getAvatarShape() { return shape.get(); }
    public final void setAvatarShape(Shape value) { shape.set(Objects.requireNonNull(value)); }
    public final DoubleProperty avatarSizeProperty() { return avatarSize; }
    public final double getAvatarSize() { return avatarSize.get(); }
    public final void setAvatarSize(double pixels) {
        if (!Double.isFinite(pixels) || pixels < 12) throw new IllegalArgumentException("size must be finite and at least 12 px");
        avatarSize.set(pixels);
    }
    public final boolean isImageReady() { return imageReady.get(); }
    public final ReadOnlyBooleanProperty imageReadyProperty() { return imageReady.getReadOnlyProperty(); }
}
