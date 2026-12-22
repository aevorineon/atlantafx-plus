/* SPDX-License-Identifier: MIT */

package atlantafx.base.theme;

import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * 定义动态主题选项.
 *
 * @param <T> 选项的值类型
 */
public interface ThemeOption<T> {

    /**
     * 返回此选项的唯一密钥.
     */
    Key<T> key();

    /**
     * 返回此选项的默认值.
     */
    @Nullable T defaultValue();

    /**
     * 应用此选项更改到一个场景.
     */
    void apply(ThemeManager.Change<T> change);

    /**
     * 创建主题选项实例.
     *
     * @param key          选项键
     * @param defaultValue 选项的默认值
     * @param handler      应用选项的动作
     * @param <T>          值类型
     */
    static <T> ThemeOption<T> of(Key<T> key, @Nullable T defaultValue, Consumer<ThemeManager.Change<T>> handler) {

        return new ThemeOption<>() {
            @Override
            public Key<T> key() {
                return key;
            }

            @Override
            public @Nullable T defaultValue() {
                return defaultValue;
            }

            @Override
            public void apply(ThemeManager.Change<T> change) {
                handler.accept(change);
            }
        };
    }

    /**
     * 表示用于识别主题选项的已键.
     *
     * @param id   唯一字符串标识符
     * @param type 选项值的类类型
     * @param <T>  值类型
     */
    record Key<T>(String id, Class<T> type) {

        @Override
        public String toString() {
            return "Key[" + id + ": " + type.getSimpleName() + "]";
        }
    }
}
