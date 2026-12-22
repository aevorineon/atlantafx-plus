/* SPDX-License-Identifier: MIT */

package atlantafx.sampler.event;

import java.util.function.Consumer;

public interface EventBus {

    /**
     * 订阅事件类型。
     *
     * @param eventType  事件类型,可以是所有要订阅的事件的超级类.
     * @param subscriber 用户将消耗事件。
     * @param <T>        活动类型类。
     */
    <T extends Event> void subscribe(Class<? extends T> eventType, Consumer<T> subscriber);

    /**
     * 取消所有事件类型的订阅。
     *
     * @param subscriber 正在取消订阅的订阅者。
     */
    <T extends Event> void unsubscribe(Consumer<T> subscriber);

    /**
     * 从事件类型取消订阅。
     *
     * @param eventType  事件类型,可以是一个超类,包含所有要取消订阅的事件。
     * @param subscriber 正在取消订阅的订阅者。
     * @param <T>        活动类型类。
     */
    <T extends Event> void unsubscribe(Class<? extends T> eventType, Consumer<T> subscriber);

    /**
     * Publish an event to all subscribers.
     *
     * <p>The event type is the class of <code>event</code>. The event is published to all consumers which subscribed to
     * this event type or any super class.
     *
     * @param event the event.
     */
    <T extends Event> void publish(T event);

}