/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import javafx.geometry.Side;
import javafx.scene.layout.Region;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Polygon;

/** 指针填充色与卡片一致，仅描绘外露的两条边。 */
final class PointerCard extends Region {
    static final double TIP_HEIGHT = 8;
    private final Region body;
    private final Polygon fill = new Polygon();
    private final Path edge = new Path();
    private Side side = Side.BOTTOM;
    private boolean pointerVisible = true;
    private double tipOffset;

    PointerCard(Region body) {
        this.body = body;
        fill.getStyleClass().add("ap-pointer-fill");
        edge.getStyleClass().add("ap-pointer-edge");
        fill.setMouseTransparent(true);
        edge.setMouseTransparent(true);
        fill.setManaged(false);
        edge.setManaged(false);
        getStyleClass().add("ap-pointer-card");
        getChildren().addAll(body, fill, edge);
    }

    void orient(Side newSide, double offset) {
        if (side != newSide || Math.abs(tipOffset - offset) >= .2) {
            side = newSide;
            tipOffset = offset;
            requestLayout();
        }
    }

    void setPointerVisible(boolean value) {
        if (pointerVisible == value) return;
        pointerVisible = value;
        fill.setVisible(value);
        edge.setVisible(value);
        requestLayout();
    }

    double heightFor(Side position, double width) {
        if (!pointerVisible) return body.prefHeight(width);
        return body.prefHeight(position.isVertical() ? Math.max(0, width - TIP_HEIGHT) : width)
            + (position.isHorizontal() ? TIP_HEIGHT : 0);
    }

    @Override protected double computePrefHeight(double width) {
        if (!pointerVisible) return body.prefHeight(width);
        return width < 0 ? body.prefHeight(-1) + (side.isHorizontal() ? TIP_HEIGHT : 0)
            : heightFor(side, width);
    }

    @Override protected double computePrefWidth(double height) {
        if (!pointerVisible) return body.prefWidth(height);
        return body.prefWidth(height < 0 ? -1 : Math.max(0, height - (side.isHorizontal() ? TIP_HEIGHT : 0)))
            + (side.isVertical() ? TIP_HEIGHT : 0);
    }

    @Override protected void layoutChildren() {
        double width = getWidth();
        double height = getHeight();
        if (!pointerVisible) {
            body.resizeRelocate(0, 0, width, height);
            return;
        }
        boolean alongX = side.isHorizontal();
        double tip = Math.clamp(tipOffset, 17, Math.max(17, (alongX ? width : height) - 17));
        double base;
        double apex;
        if (alongX) {
            double bodyHeight = Math.max(0, height - TIP_HEIGHT);
            body.resizeRelocate(0, side == Side.TOP ? 0 : TIP_HEIGHT, width, bodyHeight);
            base = side == Side.TOP ? bodyHeight - 1 : TIP_HEIGHT + 1;
            apex = side == Side.TOP ? height - .7 : .7;
            triangle(tip - 8, base, tip, apex, tip + 8, base);
        } else {
            double bodyWidth = Math.max(0, width - TIP_HEIGHT);
            body.resizeRelocate(side == Side.LEFT ? 0 : TIP_HEIGHT, 0, bodyWidth, height);
            base = side == Side.LEFT ? bodyWidth - 1 : TIP_HEIGHT + 1;
            apex = side == Side.LEFT ? width - .7 : .7;
            triangle(base, tip - 8, apex, tip, base, tip + 8);
        }
    }

    private void triangle(double x1, double y1, double x2, double y2, double x3, double y3) {
        fill.getPoints().setAll(x1, y1, x2, y2, x3, y3);
        edge.getElements().setAll(new MoveTo(x1, y1), new LineTo(x2, y2), new LineTo(x3, y3));
    }
}
