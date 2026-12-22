package io.github.aevorineon.atlantafxplus.controls;

import javafx.beans.property.*;
import javafx.collections.*;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import java.util.ArrayList;

/** 有序头像叠放，支持显示上限和剩余人数提示。 */
public final class AvatarGroup extends HBox {
    private final ObservableList<Avatar> avatars=FXCollections.observableArrayList();
    private final IntegerProperty max=new SimpleIntegerProperty(this,"max",Integer.MAX_VALUE);
    private final DoubleProperty overlap=new SimpleDoubleProperty(this,"overlap",8);
    private final Avatar overflow=new Avatar("+0",40);
    private final Tooltip details=new Tooltip();

    public AvatarGroup() {
        getStyleClass().add("plus-avatar-group");
        overflow.getStyleClass().add("plus-avatar-overflow");
        Tooltip.install(overflow,details);
        setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        avatars.addListener((ListChangeListener<Avatar>) c->refresh());
        max.addListener(observed->refresh());
        overlap.addListener(observed->setSpacing(-Math.max(0,Double.isFinite(getOverlap())?getOverlap():0)));
        setSpacing(-8);
    }

    public ObservableList<Avatar> getAvatars() { return avatars; }
    public int getMax() { return max.get(); }
    public void setMax(int value) {
        if (value<1) throw new IllegalArgumentException("显示上限必须为正整数");
        max.set(value);
    }
    public IntegerProperty maxProperty() { return max; }
    public double getOverlap() { return overlap.get(); }
    public void setOverlap(double value) {
        if (!Double.isFinite(value)||value<0) throw new IllegalArgumentException("叠放距离不能小于零");
        overlap.set(value);
    }
    public DoubleProperty overlapProperty() { return overlap; }
    private void refresh() {
        var distinct=new ArrayList<>(new java.util.LinkedHashSet<>(avatars));
        distinct.removeIf(java.util.Objects::isNull);
        int shown=Math.min(distinct.size(),Math.max(1,getMax()));
        getChildren().setAll(distinct.subList(0,shown));
        if (shown<distinct.size()) {
            overflow.setAvatarSize(distinct.get(shown-1).getAvatarSize());
            overflow.setAvatarShape(distinct.get(shown-1).getAvatarShape());
            overflow.setInitials("+"+(distinct.size()-shown));
            details.setText(distinct.subList(shown,distinct.size()).stream().map(Avatar::getInitials)
                .filter(java.util.Objects::nonNull).collect(java.util.stream.Collectors.joining("、")));
            getChildren().add(overflow);
        }
    }
}
