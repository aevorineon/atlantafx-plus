/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Rectangle;

/**
 * 从 Admin 移植的图像渲染画布；公开模型和操作由预览组件负责。
 */
final class AdminImageViewerCanvas extends StackPane {
    private final ImageView image = new ImageView();
    // 使用平面翻转规避负方向光照、反射及三维渲染管线差异。
    private final Group mirror = new Group(image);
    private final Group rotation = new Group(mirror);
    private final Group picture = new Group(rotation);
    private final Node placeholder;

    private Image value;
    private double relativeZoom = 1;
    private boolean fitted = true;
    private int degrees;
    private boolean horizontal, vertical;
    private double x, y;
    private double placedX, placedY;
    private final ReadOnlyDoubleWrapper scale=new ReadOnlyDoubleWrapper(this,"displayedScale");

    AdminImageViewerCanvas(Node placeholder) {
        this.placeholder = placeholder;
        getStyleClass().add("ep-admin-image-viewer-canvas");
        setId("ep-admin-image-canvas");
        var clip = new Rectangle();
        clip.widthProperty().bind(widthProperty());
        clip.heightProperty().bind(heightProperty());
        setClip(clip);
        image.setId("ep-gallery-picture");
        image.setSmooth(true);
        image.setPreserveRatio(true);
        picture.setManaged(false);
        picture.setMouseTransparent(true);
        setAlignment(Pos.CENTER);
        setMinSize(24, 24);
        getChildren().addAll(picture, placeholder);
    }

    void setFrame(Image value, boolean fitted, double relativeZoom, int degrees,
                  boolean horizontal, boolean vertical, double x, double y) {
        if (this.value != value) {
            this.value = value;
            image.setImage(value);
            boolean available = value != null;
            picture.setVisible(available);
            placeholder.setVisible(!available);
            placeholder.setManaged(!available);
            setDragging(false);
        }
        this.fitted = fitted;
        this.relativeZoom = relativeZoom;
        this.degrees = degrees;
        this.horizontal = horizontal;
        this.vertical = vertical;
        this.x = x;
        this.y = y;
        layoutFrame();
    }

    void clearImage() {
        value = null;
        image.setImage(null);
        picture.setVisible(false);
        placeholder.setVisible(true);
        placeholder.setManaged(true);
        placedX=placedY=0;
        scale.set(0);
    }

    double displayedScale() { return scale.get(); }
    ReadOnlyDoubleProperty displayedScaleProperty() { return scale.getReadOnlyProperty(); }
    double displayedPanX() { return placedX; }
    double displayedPanY() { return placedY; }

    void setDragging(boolean dragging) {
        setCursor(value == null ? Cursor.DEFAULT : dragging ? Cursor.CLOSED_HAND : Cursor.OPEN_HAND);
    }

    @Override protected void layoutChildren() {
        super.layoutChildren();
        layoutFrame();
    }

    private void layoutFrame() {
        if (value == null || getWidth() <= 0 || getHeight() <= 0) {
            placedX=placedY=0;
            scale.set(0);
            return;
        }
        rotation.setRotate(degrees);
        mirror.setScaleX(horizontal ? -1 : 1);
        mirror.setScaleY(vertical ? -1 : 1);
        boolean swapped = Math.round(rotation.getRotate() / 90) % 2 != 0;
        double w = swapped ? value.getHeight() : value.getWidth();
        double h = swapped ? value.getWidth() : value.getHeight();
        // 图库的 BorderPane 已经为标题和工具栏留出空间。
        double imageArea = getHeight();
        double fit = Math.min(1, Math.min(Math.max(1, getWidth() - 32) / w, Math.max(1, imageArea - 20) / h));
        double resized=(fitted ? fit : 1) * relativeZoom;
        scale.set(resized);
        image.setFitWidth(value.getWidth() * resized);
        image.setFitHeight(value.getHeight() * resized);
        var box = picture.getLayoutBounds();
        picture.relocate((getWidth() - box.getWidth()) / 2, (imageArea - box.getHeight()) / 2);
        double maxX = Math.max(0, (box.getWidth() - getWidth()) / 2);
        double maxY = Math.max(0, (box.getHeight() - imageArea) / 2);
        placedX = Math.clamp(x, -maxX, maxX);
        placedY = Math.clamp(y, -maxY, maxY);
        picture.setTranslateX(placedX);
        picture.setTranslateY(placedY);
    }
}
