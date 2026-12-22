/* SPDX-License-Identifier: MIT */

package atlantafx.sampler.event;

public final class ThemeEvent extends Event {

    public enum EventType {
        // 主题既可以改变,也可以改变基字体大小和颜色
        THEME_CHANGE,
        // 字体大小或只更改家族
        FONT_CHANGE,
        // 颜色只改变
        COLOR_CHANGE,
        // 添加或删除的新主题
        THEME_ADD,
        THEME_REMOVE
    }

    private final EventType eventType;

    public ThemeEvent(EventType eventType) {
        this.eventType = eventType;
    }

    public EventType getEventType() {
        return eventType;
    }

    @Override
    public String toString() {
        return "ThemeEvent{"
            + "eventType=" + eventType
            + "} " + super.toString();
    }
}
