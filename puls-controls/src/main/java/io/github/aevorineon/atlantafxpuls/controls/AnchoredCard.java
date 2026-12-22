/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;
import javafx.animation.AnimationTimer;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.input.*;
import javafx.scene.layout.Region;
import javafx.stage.*;
final class AnchoredCard {
 BubblePlacement placement=BubblePlacement.AUTO;
 double preferredWidth = 340;
 java.util.function.DoubleSupplier minimumBodyWidth = () -> 0;
 boolean showArrow = true, closeOnEscape = true;
 private final PointerCard frame; private final Popup popup=new Popup(); private Node anchor; private boolean restore, centered;
 private final AnimationTimer timer=new AnimationTimer(){@Override public void handle(long now){place();}};
 AnchoredCard(Region root,boolean autoHide,Runnable hidden){this.frame=new PointerCard(root);frame.getStylesheets().add(Border.stylesheet());popup.getContent().add(frame);popup.setAutoHide(autoHide);popup.setConsumeAutoHidingEvents(false);popup.setAutoFix(false);popup.setHideOnEscape(false);root.addEventFilter(KeyEvent.KEY_PRESSED,e->{if(e.getCode()==KeyCode.ESCAPE){if(closeOnEscape)hide(true);e.consume();}});popup.setOnHidden(e->{timer.stop();var p=anchor;anchor=null;boolean focus=restore;restore=false;if(focus&&p!=null&&p.getScene()!=null)p.requestFocus();hidden.run();});}
 boolean isShowing(){return popup.isShowing();}
 boolean show(Node target,Node focus) { return show(target, focus, false); }
 boolean showCentered(Node host,Node focus) { return show(host, focus, true); }
 private boolean show(Node target, Node focus, boolean center) {
     if (isShowing() || !available(target)) return false;
     anchor = target;
     centered = center;
     frame.setPointerVisible(!center && showArrow);
     PulsPopupTheme.follow(popup, target.getScene());
     var b = target.localToScreen(target.getBoundsInLocal());
     popup.show(target, b.getMinX(), b.getMaxY() + 8);
     place();
     timer.start();
     focus.requestFocus();
     return true;
 }
 void hide(boolean focus){if(!isShowing())return;restore=focus;popup.hide();}
 private static boolean available(Node n){if(n==null||n.getScene()==null||n.getScene().getWindow()==null||!n.getScene().getWindow().isShowing())return false;for(Node p=n;p!=null;p=p.getParent())if(!p.isVisible())return false;return n.localToScreen(n.getBoundsInLocal())!=null;}
    private void place() {
        if (anchor == null || !popup.isShowing()) {
            return;
        }
        if (!available(anchor)) {
            hide(false);
            return;
        }
        var bounds = anchor.localToScreen(anchor.getBoundsInLocal());
        var screens = Screen.getScreensForRectangle(bounds.getMinX(), bounds.getMinY(),
            bounds.getWidth(), bounds.getHeight());
        var screen = (screens.isEmpty() ? Screen.getPrimary() : screens.getFirst()).getVisualBounds();
        double inset = 8;
        double gap = 3;
        double maxWidth = centered ? Math.min(screen.getWidth(), bounds.getWidth()) : screen.getWidth();
        frame.applyCss();
        // 横向指针占用自身的宽度，不能从已经实测所需的按钮内容宽度里扣除。
        double arrowReserve = !centered && showArrow ? PointerCard.TIP_HEIGHT : 0;
        double width = Math.max(1, Math.min(Math.ceil(Math.max(preferredWidth,
            minimumBodyWidth.getAsDouble() + arrowReserve)), maxWidth - 2 * inset));

        if (centered) {
            double height = Math.min(frame.heightFor(Side.TOP, width),
                Math.max(1, Math.min(screen.getHeight(), bounds.getHeight()) - 2 * inset));
            constrainFrame(width, height);
            double left = screen.getMinX() + inset, top = screen.getMinY() + inset;
            popup.setX(Math.clamp(bounds.getMinX() + (bounds.getWidth() - width) / 2,
                left, Math.max(left, screen.getMaxX() - width - inset)));
            popup.setY(Math.clamp(bounds.getMinY() + (bounds.getHeight() - height) / 2,
                top, Math.max(top, screen.getMaxY() - height - inset)));
            return;
        }
        Side side = placement.side;
        Side opposite = switch (side) {
            case TOP -> Side.BOTTOM;
            case BOTTOM -> Side.TOP;
            case LEFT -> Side.RIGHT;
            case RIGHT -> Side.LEFT;
        };
        double verticalHeight = Math.min(frame.heightFor(Side.TOP, width), Math.max(1, screen.getHeight() - 2 * inset));
        double horizontalHeight = Math.min(frame.heightFor(Side.LEFT, width), Math.max(1, screen.getHeight() - 2 * inset));
        double needed = side.isHorizontal() ? verticalHeight : width;
        double primarySpace = availableSpace(side, bounds, screen) - inset;
        double oppositeSpace = availableSpace(opposite, bounds, screen) - inset;
        if (primarySpace < needed + gap) {
            if (oppositeSpace >= needed + gap) {
                side = opposite;
            } else {
                Side first = side.isHorizontal() ? Side.LEFT : Side.BOTTOM;
                Side second = side.isHorizontal() ? Side.RIGHT : Side.TOP;
                double firstSpace = availableSpace(first, bounds, screen) - inset;
                double secondSpace = availableSpace(second, bounds, screen) - inset;
                double alternateNeed = first.isHorizontal() ? verticalHeight : width;
                if (Math.max(firstSpace, secondSpace) >= alternateNeed + gap) {
                    side = firstSpace >= secondSpace ? first : second;
                } else if (oppositeSpace > primarySpace) {
                    side = opposite;
                }
            }
        }
        double height = side.isHorizontal() ? verticalHeight : horizontalHeight;
        double ratio = placement.alignment;
        double x = switch (side) {
            case TOP, BOTTOM -> bounds.getMinX() + (bounds.getWidth() - width) * ratio;
            case LEFT -> bounds.getMinX() - width - gap;
            case RIGHT -> bounds.getMaxX() + gap;
        };
        double y = switch (side) {
            case TOP -> bounds.getMinY() - height - gap;
            case BOTTOM -> bounds.getMaxY() + gap;
            case LEFT, RIGHT -> bounds.getMinY() + (bounds.getHeight() - height) * ratio;
        };
        x = Math.clamp(x, screen.getMinX() + inset, Math.max(screen.getMinX() + inset, screen.getMaxX() - width - inset));
        y = Math.clamp(y, screen.getMinY() + inset, Math.max(screen.getMinY() + inset, screen.getMaxY() - height - inset));
        double tip = side.isHorizontal()
            ? bounds.getMinX() + bounds.getWidth() / 2 - x
            : bounds.getMinY() + bounds.getHeight() / 2 - y;
        frame.orient(side, tip);
        constrainFrame(width, height);
        popup.setX(x);
        popup.setY(y);
    }

    private void constrainFrame(double width, double height) {
        // 固定本轮的实际外框，避免 Popup 的布局脉冲改用 PointerCard 的自然尺寸。
        if (frame.getPrefWidth() != width || frame.getPrefHeight() != height) {
            frame.setMinSize(width, height);
            frame.setPrefSize(width, height);
            frame.setMaxSize(width, height);
        }
        if (frame.getWidth() != width || frame.getHeight() != height) frame.resize(width, height);
        frame.layout();
    }

    private static double availableSpace(Side side, Bounds bounds, Rectangle2D screen) {
        return switch (side) {
            case TOP -> bounds.getMinY() - screen.getMinY();
            case BOTTOM -> screen.getMaxY() - bounds.getMaxY();
            case LEFT -> bounds.getMinX() - screen.getMinX();
            case RIGHT -> screen.getMaxX() - bounds.getMaxX();
        };
    }
}
