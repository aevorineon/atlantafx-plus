/* SPDX-License-Identifier: MIT */

package atlantafx.validation.actions;

import javafx.beans.property.StringProperty;
import javafx.scene.control.Label;
import javafx.scene.text.Text;
import atlantafx.validation.Descriptor;
import atlantafx.validation.Failure;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * 管理属性或带文本节点的文本内容的动作。
 *
 * <p>此动作将目标字符串属性设定为从 a 中提取出的格式化信件
 * {@link Failure}当审定失败,并在清除后恢复为{@code null}。
 *
 * @param extractor  从 {@link Failure} 提取文本消息的函数
 * @param properties 要管理的字符串属性
 */
public record TextAction(Function<Failure, String> extractor, List<StringProperty> properties) implements Action {

    public TextAction {
        Objects.requireNonNull(extractor, "extractor must not be null");
        properties = List.copyOf(properties);
    }

    /**
     * 构造用于指定字符串属性的 {@code TextAction}
     * {@link Failure#message()}作为默认文本提取器.
     *
     * @param properties 要管理的字符串属性
     */
    public TextAction(List<StringProperty> properties) {
        this(Failure::message, properties);
    }

    /**
     * 构造用于指定字符串属性的 {@code TextAction}
     * {@link Failure#message()}作为默认文本提取器.
     *
     * @param properties 要管理的字符串属性
     */
    public TextAction(StringProperty... properties) {
        this(Failure::message, List.of(properties));
    }

    /**
     * 为指定的字符串属性构造 {@code TextAction} ,并带有自定义信件提取器。
     *
     * @param extractor  从 {@link Failure} 提取文本消息的函数
     * @param properties 要管理的字符串属性
     */
    public TextAction(Function<Failure, String> extractor, StringProperty... properties) {
        this(extractor, List.of(properties));
    }

    /**
     * Constructs a {@code TextAction} targeting the {@link Label#textProperty()} of the given labels
     * 使用 {@link Failure#message()}作为默认文本提取器。
     *
     * @param nodes 要管理的目标标签
     */
    public TextAction(Label... nodes) {
        this(Failure::message, Arrays.stream(nodes).map(Label::textProperty).toList());
    }

    /**
     * Constructs a {@code TextAction} targeting the {@link Label#textProperty()} of the given labels
     * 带有自定义信件提取器。
     *
     * @param extractor 从 {@link Failure} 提取文本消息的函数
     * @param nodes     要管理的目标标签
     */
    public TextAction(Function<Failure, String> extractor, Label... nodes) {
        this(extractor, Arrays.stream(nodes).map(Label::textProperty).toList());
    }

    /**
     * Constructs a {@code TextAction} targeting the {@link Text#textProperty()} of the given text nodes
     * 使用 {@link Failure#message()}作为默认文本提取器。
     *
     * @param nodes 用于管理的目标文本节点
     */
    public TextAction(Text... nodes) {
        this(Failure::message, Arrays.stream(nodes).map(Text::textProperty).toList());
    }

    /**
     * Constructs a {@code TextAction} targeting the {@link Text#textProperty()} of the given text nodes
     * 带有自定义信件提取器。
     *
     * @param extractor 从 {@link Failure} 提取文本消息的函数
     * @param nodes     用于管理的目标文本节点
     */
    public TextAction(Function<Failure, String> extractor, Text... nodes) {
        this(extractor, Arrays.stream(nodes).map(Text::textProperty).toList());
    }

    @Override
    public void apply(Failure failure) {
        String text = extractor.apply(failure);
        for (var property : properties) {
            property.set(text);
        }
    }

    @Override
    public void clear(Descriptor descriptor) {
        for (var property : properties) {
            property.set(null);
        }
    }
}