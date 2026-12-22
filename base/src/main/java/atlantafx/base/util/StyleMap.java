/* SPDX-License-Identifier: MIT */

package atlantafx.base.util;

import javafx.beans.binding.Binding;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.scene.Node;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.TreeMap;

/**
 * A helper class for managing inline CSS styles on JavaFX {@link Node} instances.
 *
 * <p>An instance of {@code StyleMap} is attached to a target {@link Node}'s property map via
 * {@link Node#getProperties()}, ensuring that both share the same lifecycle. Repeated calls to
 * {@link #on(Node)} return the same instance for a given node.
 *
 * <p>Calling {@link #bind()} connects the internal style map to the node's {@link Node#styleProperty()}.
 * Once bound, any subsequent mutation (such as {@link #set(String, String)}) automatically triggers an
 * update to the node's style. Without binding, changes take effect only after an explicit call to
 * {@link #apply()}.
 *
 * <h2>Example Usage</h2>
 * <pre>{@code
 * // explicit
 * StyleMap.on(myButton)
 *         .set("-fx-background-color", "darkblue")
 *         .set("-fx-text-fill", "white")
 *         .apply();
 *
 * // bound
 * StyleMap.on(myButton)
 *         .bind()
 *         .set("-fx-font-size", "14px");
 * }</pre>
 */
public class StyleMap {

    protected static final String PROPERTY_KEY = StyleMap.class.getName() + ".instance";

    protected final Node node;
    protected final Map<String, String> attributes = new TreeMap<>();
    protected final BooleanProperty invalidationProperty = new SimpleBooleanProperty(false);
    protected @Nullable Binding<String> styleBinding;

    /**
     * Constructs a {@code StyleMap} associated with the specified {@link Node}.
     *
     * @param node 目标节点
     */
    protected StyleMap(Node node) {
        this.node = node;
    }

    /**
     * Obtains the {@code StyleMap} associated with the specified {@link Node}.
     *
     * <p>If a {@code StyleMap} already exists in the node's property map, that instance is returned.
     * 否则,将创建一个新的{@code StyleMap},储存在{@link Node#getProperties()}中,然后返回。
     *
     * @param node 用于获取或附加一个 {@code StyleMap} 的目标节点
     * @return 给定的节点所附的 {@code StyleMap} 实例
     */
    public static StyleMap on(Node node) {
        Object existing = node.getProperties().get(PROPERTY_KEY);
        if (existing instanceof StyleMap map) {
            return map;
        }

        var map = new StyleMap(node);
        node.getProperties().put(PROPERTY_KEY, map);
        return map;
    }

    /**
     * 返回指定的 CSS 属性的值.
     *
     * @param key CSS 属性密钥
     */
    public @Nullable String get(String key) {
        return attributes.get(key);
    }

    /**
     * 设置或去除 CSS 属性.
     *
     * 如果<p>{@code value}是{@code null},则去除相当于{@code key}的财产。
     * 如果{@code StyleMap}通过 {@link #bind()} 绑定,则变化立即生效。
     *
     * @param key   CSS 属性密钥
     * @param value 的 CSS 属性值,或 {@code null}删除密钥
     */
    public StyleMap set(String key, @Nullable String value) {
        if (value == null) {
            attributes.remove(key);
        } else {
            attributes.put(key, value);
        }
        fireChanged();
        return this;
    }

    /**
     * 将指定地图上的所有密钥值对设定为此 {@code StyleMap}。
     *
     * <p>If any value in the map is {@code null}, the corresponding property key is removed.
     * 更改是一起应用的,{@link #fireChanged()}只被触发一次.
     *
     * @param styles 要设置的 CSS 属性地图
     */
    public StyleMap set(Map<String, @Nullable String> styles) {
        if (styles.isEmpty()) {
            return this;
        }

        boolean modified = false;
        for (var entry : styles.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();

            if (value == null) {
                if (attributes.remove(key) != null) {
                    modified = true;
                }
            } else {
                String previous = attributes.put(key, value);
                if (!value.equals(previous)) {
                    modified = true;
                }
            }
        }

        if (modified) {
            fireChanged();
        }

        return this;
    }

    /**
     * 删除给定密钥指定的多 CSS 属性。
     *
     * <p>变化被一起应用,{@link #fireChanged()}只被触发一次.
     *
     * @param keys 要删除的 CSS 属性
     */
    public StyleMap remove(Iterable<String> keys) {
        boolean modified = false;
        for (String key : keys) {
            if (attributes.remove(key) != null) {
                modified = true;
            }
        }

        if (modified) {
            fireChanged();
        }
        return this;
    }

    /**
     * 删除给定密钥指定的多 CSS 属性。
     *
     * <p>变化被一起应用,{@link #fireChanged()}只被触发一次.
     *
     * @param keys 要删除的 CSS 属性
     */
    public StyleMap remove(String... keys) {
        return remove(java.util.Arrays.asList(keys));
    }

    /**
     * 删除 CSS 属性.
     *
     * @param key CSS要去除的属性
     */
    public StyleMap remove(String key) {
        if (attributes.containsKey(key)) {
            attributes.remove(key);
            fireChanged();
        }
        return this;
    }

    /**
     * 清除所有 CSS 属性.
     */
    public StyleMap clear() {
        attributes.clear();
        fireChanged();
        return this;
    }

    /**
     * Returns an unmodifiable copy of the CSS attributes contained in this {@code StyleMap}.
     */
    public Map<String, String> attributes() {
        return Map.copyOf(attributes);
    }

    /**
     * 将 {@code StyleMap} 格式化为有效的 CSS 样式字符串.
     *
     * @return 格式化 CSS 样式字符串
     */
    @Override
    public String toString() {
        if (attributes.isEmpty()) {
            return "";
        }
        var sb = new StringBuilder(attributes.size() * 32);
        for (var entry : attributes.entrySet()) {
            sb.append(entry.getKey())
                .append(':')
                .append(entry.getValue())
                .append(';');
        }
        return sb.toString();
    }

    /**
     * Applies the accumulated CSS styles to the target node via {@link Node#setStyle(String)}.
     *
     * <p>This method has no effect if the {@code StyleMap} is currently bound via {@link #bind()}.
     */
    public void apply() {
        if (!isBound()) {
            node.setStyle(toString());
        }
    }

    /**
     * 将 {@code StyleMap} 绑入目标节点的 {@link Node#styleProperty()}.
     *
     * <p> 约束后,通过{@link #set(String, String)}、{@link #remove(String)}作出的任何修改,
     * 或 {@link #clear()} 即刻更新节点的内线样式.
     */
    public StyleMap bind() {
        if (!isBound()) {
            styleBinding = Bindings.createStringBinding(this::toString, invalidationProperty);
            node.styleProperty().bind(styleBinding);
        }
        return this;
    }

    /**
     * 将目标节点的{@code StyleMap}从 {@link Node#styleProperty()} 中取消.
     * 如果它以前是约束的。
     */
    public void unbind() {
        if (isBound()) {
            node.styleProperty().unbind();
            if (styleBinding != null) {
                styleBinding.dispose();
                styleBinding = null;
            }
        }
    }

    /**
     * 检查此 {@code StyleMap}当前是否与节点的样式属性相绑定.
     */
    public boolean isBound() {
        return styleBinding != null && node.styleProperty().isBound();
    }

    /**
     * 触发状态更改事件以取消样式绑定并更新目标
     * 节点的风格.
     */
    public void fireChanged() {
        invalidationProperty.set(!invalidationProperty.get());
    }
}