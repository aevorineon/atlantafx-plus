/*
 * SPDX-License-Identifier: MIT
 *
 * Copyright (c) 2013, 2019, Oracle and/or its affiliates. All rights reserved.
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 * This code is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License version 2 only, as
 * published by the Free Software Foundation.  Oracle designates this
 * particular file as subject to the "Classpath" exception as provided
 * by Oracle in the LICENSE file that accompanied this code.
 *
 * This code is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or
 * FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License
 * version 2 for more details (a copy is included in the LICENSE file that
 * accompanied this code).
 *
 * You should have received a copy of the GNU General Public License version
 * 2 along with this work; if not, write to the Free Software Foundation,
 * Inc., 51 Franklin St, Fifth Floor, Boston, MA 02110-1301 USA.
 *
 * Please contact Oracle, 500 Oracle Parkway, Redwood Shores, CA 94065 USA
 * or visit www.oracle.com if you need additional information or have any
 * questions.
 */

package atlantafx.base.controls;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.chrono.Chronology;
import java.time.chrono.IsoChronology;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.value.WritableValue;
import javafx.css.CssMetaData;
import javafx.css.Styleable;
import javafx.css.StyleableBooleanProperty;
import javafx.css.StyleableProperty;
import javafx.css.converter.BooleanConverter;
import javafx.scene.Node;
import javafx.scene.control.Cell;
import javafx.scene.control.Control;
import javafx.scene.control.DateCell;
import javafx.scene.control.Skin;
import javafx.util.Callback;
import org.jspecify.annotations.Nullable;

/**
 * Calendar 控件允许用户选择日期。日历可依据
 * ISO-8601 标准纪年，也可依据以下包中定义的其他纪年类：
 * <code>java.time.chrono</code> package.
 *
 * <ul>
 * <li>{@link #valueProperty() value} 属性表示当前选择的
 * {@link LocalDate}. The 默认值 is null.</li>
 * <li>{@link #chronologyProperty() chronology} 属性指定日历系统，用于
 * 解析、显示和选择日期。</li>
 * <li>但 {@link #valueProperty() value} 属性始终使用 ISO 日历系统，
 * 采用其他纪年的应用可使用下述转换方法
 * 调用 {@link java.time.chrono.Chronology} API 获取或设置相应的
 * {@link java.time.chrono.ChronoLocalDate} value.</li>
 * </ul>
 */
public class Calendar extends Control {

    protected @Nullable LocalDate lastValidDate = null;
    protected Chronology lastValidChronology = IsoChronology.INSTANCE;

    /**
     * Creates a default Calendar instance with a <code>null</code>
     * 设置日期值。
     */
    public Calendar() {
        this(null);
    }

    /**
     * 创建日历实例并设置 {@link #valueProperty() value}
     * 以指定日期为准.
     *
     * @param localDate 日历中要设定的日期为当前选定的日期。
     */
    public Calendar(@Nullable LocalDate localDate) {
        valueProperty().addListener(_ -> {
            LocalDate date = getValue();
            Chronology chrono = getChronology();

            if (isValidDate(chrono, date)) {
                lastValidDate = date;
            } else {
                System.err.println("[ERROR] Restoring value to " + (lastValidDate == null ? "null" : lastValidDate));
                setValue(lastValidDate);
            }
        });

        chronologyProperty().addListener(_ -> {
            LocalDate date = getValue();
            Chronology chrono = getChronology();

            if (isValidDate(chrono, date)) {
                lastValidChronology = chrono;
            } else {
                System.err.println("[ERROR] Restoring value to " + lastValidChronology);
                setChronology(lastValidChronology);
            }
        });

        setValue(localDate);
        getStyleClass().add(DEFAULT_STYLE_CLASS);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    protected Skin<?> createDefaultSkin() {
        return new CalendarSkin(this);
    }

    //*************************************************************************
    // 属性                                                            //
    //*************************************************************************

    /**
     * 表示当前选定的 {@link LocalDate}。默认值为 null。
     */
    public ObjectProperty<@Nullable LocalDate> valueProperty() {
        return value;
    }

    private final ObjectProperty<@Nullable LocalDate> value = new SimpleObjectProperty<>(this, "value");

    public final @Nullable LocalDate getValue() {
        return valueProperty().get();
    }

    public final void setValue(@Nullable LocalDate value) {
        valueProperty().set(value);
    }

    /**
     * 可以提供定制的电池厂,用于定制单个日间电池
     * 关于电池厂的更多信息,请参见{@link DateCell}和{@link Cell}.
     */
    private @Nullable ObjectProperty<@Nullable Callback<Calendar, DateCell>> dayCellFactory;

    public final void setDayCellFactory(@Nullable Callback<Calendar, DateCell> value) {
        dayCellFactoryProperty().set(value);
    }

    public final @Nullable Callback<Calendar, DateCell> getDayCellFactory() {
        return (dayCellFactory != null) ? dayCellFactory.get() : null;
    }

    public final ObjectProperty<@Nullable Callback<Calendar, DateCell>> dayCellFactoryProperty() {
        if (dayCellFactory == null) {
            dayCellFactory = new SimpleObjectProperty<>(this, "dayCellFactory");
        }
        return dayCellFactory;
    }

    /**
     * Calendar 控件用来解析、显示和选择日期的
     * 日历系统。
     *
     * <p>默认通常为 {@link IsoChronology}，除非
     * 在 {@link Locale} 中通过区域设置的日历扩展明确指定。
     *
     * <p>Setting the value to <code>null</code> will restore the default chronology.
     *
     * @return 表示当前所用 Chronology 的属性
     */
    public ObjectProperty<@Nullable Chronology> chronologyProperty() {
        return chronology;
    }

    private final ObjectProperty<@Nullable Chronology> chronology
        = new SimpleObjectProperty<>(this, "chronology", null);

    @SuppressWarnings("CatchAndPrintStackTrace")
    public final Chronology getChronology() {
        Chronology chrono = chronology.get();
        if (chrono == null) {
            try {
                chrono = Chronology.ofLocale(Locale.getDefault(Locale.Category.FORMAT));
            } catch (Exception e) {
                e.printStackTrace();
            }
            if (chrono == null) {
                chrono = IsoChronology.INSTANCE;
            }
        }
        return chrono;
    }

    public final void setChronology(Chronology value) {
        chronology.setValue(value);
    }

    /**
     * 日历是否显示显示周数的列.
     *
     * <p> 默认值在一个资源捆绑中指定,并取决于该资源捆绑国
     * 当前的地盘。
     *
     * @return “ true ”如果弹出应显示显示周数的一栏
     */
    public final BooleanProperty showWeekNumbersProperty() {
        if (showWeekNumbers == null) {
            showWeekNumbers = new StyleableBooleanProperty(false) {
                @Override
                public CssMetaData<Calendar, Boolean> getCssMetaData() {
                    return StyleableProperties.SHOW_WEEK_NUMBERS;
                }

                @Override
                public Object getBean() {
                    return Calendar.this;
                }

                @Override
                public String getName() {
                    return "showWeekNumbers";
                }
            };
        }
        return showWeekNumbers;
    }

    private @Nullable BooleanProperty showWeekNumbers;

    public final void setShowWeekNumbers(boolean value) {
        showWeekNumbersProperty().setValue(value);
    }

    public final boolean isShowWeekNumbers() {
        return showWeekNumbersProperty().getValue();
    }

    /**
     * 代表将放在日历上方的自定义节点.
     */
    public ObjectProperty<@Nullable Node> topNodeProperty() {
        return topNode;
    }

    private final ObjectProperty<@Nullable Node> topNode
        = new SimpleObjectProperty<>(this, "topNode", null);

    public final void setTopNode(@Nullable Node value) {
        topNode.setValue(value);
    }

    public final @Nullable Node getTopNode() {
        return topNode.getValue();
    }

    /**
     * 代表自定义节点, 将放置在日单元格网格下方的日历底部.
     */
    public ObjectProperty<@Nullable Node> bottomNodeProperty() {
        return bottomNode;
    }

    private final ObjectProperty<@Nullable Node> bottomNode
        = new SimpleObjectProperty<>(this, "bottomNode", null);

    public final void setBottomNode(@Nullable Node value) {
        bottomNode.setValue(value);
    }

    public final @Nullable Node getBottomNode() {
        return bottomNode.getValue();
    }

    //*************************************************************************
    // 样式表处理 //
    //*************************************************************************

    private static final String DEFAULT_STYLE_CLASS = "calendar";

    private static class StyleableProperties {

        private static final List<CssMetaData<? extends Styleable, ?>> STYLEABLES;

        private static final CssMetaData<Calendar, Boolean> SHOW_WEEK_NUMBERS =
            new CssMetaData<>("-fx-show-week-numbers", BooleanConverter.getInstance(), false) {
                @Override
                public boolean isSettable(Calendar n) {
                    return n.showWeekNumbers == null || !n.showWeekNumbers.isBound();
                }

                @Override
                @SuppressWarnings("RedundantCast")
                public StyleableProperty<Boolean> getStyleableProperty(Calendar n) {
                    return (StyleableProperty<Boolean>) (WritableValue<Boolean>) n.showWeekNumbersProperty();
                }
            };

        static {
            final List<CssMetaData<? extends Styleable, ?>> styleables = new ArrayList<>(Control.getClassCssMetaData());
            Collections.addAll(styleables, SHOW_WEEK_NUMBERS);
            STYLEABLES = Collections.unmodifiableList(styleables);
        }
    }

    /**
     * 返回与此类相关的 CssMetaData,其中可能包括
     * 父类的 CssMetaData。
     */
    public static List<CssMetaData<? extends Styleable, ?>> getClassCssMetaData() {
        return StyleableProperties.STYLEABLES;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<CssMetaData<? extends Styleable, ?>> getControlCssMetaData() {
        return getClassCssMetaData();
    }

    @SuppressWarnings("CatchAndPrintStackTrace")
    static boolean isValidDate(Chronology chrono, @Nullable LocalDate date, int offset, ChronoUnit unit) {
        if (date != null) {
            try {
                return isValidDate(chrono, date.plus(offset, unit));
            } catch (DateTimeException e) {
                e.printStackTrace();
            }
        }
        return false;
    }

    @SuppressWarnings("ReturnValueIgnored")
    static boolean isValidDate(Chronology chrono, @Nullable LocalDate date) {
        try {
            if (date != null) {
                chrono.date(date);
            }
            return true;
        } catch (DateTimeException e) {
            e.printStackTrace();
            return false;
        }
    }
}
