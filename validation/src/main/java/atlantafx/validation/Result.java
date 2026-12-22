/* SPDX-License-Identifier: MIT */

package atlantafx.validation;

/**
 * 系审定结果。
 *
 * <p>结果可以是: {@link Success}, {@link Failure},或: {@link Abort}
 * 如果在评价期间发生了例外。
 */
public sealed interface Result permits
    Result.Success, Failure, Result.Abort, Result.Initial {

    /**
     * 返回显示产生此结果的规则或规则集的描述符。
     *
     * @return 结果描述符
     */
    Descriptor descriptor();

    /**
     * 从下方描述符返回规则或规则的名称。
     *
     * @return 规则或规则设置名称
     */
    default String name() {
        return descriptor().name();
    }

    /**
     * 返回验证是否成功。
     *
     * @return {@code true}如果审定通过,{@code false}否则
     */
    boolean valid();

    /**
     * 返回验证是否失败而不中止。
     *
     * @return {@code true}如果验证通常失败, 则{@code false}如果成功或中止
     */
    default boolean invalid() {
        return !aborted() && !valid();
    }

    /**
     * 返回验证结果是否为初始结果。
     *
     * @return {@code true}如果进行了审定,{@code false}否则
     */
    default boolean initial() {
        return this instanceof Initial;
    }

    /**
     * 返回验证是否因例外而中止。
     *
     * @return {@code true}如果验证被中止,{@code false}否则
     */
    default boolean aborted() {
        return this instanceof Abort;
    }

    //*************************************************************************

    /**
     * 代表初始验证状态。
     *
     * @param descriptor 描述符,表示产生这一结果的规则或规则集
     * @param valid      初步审定结果
     */
    record Initial(Descriptor descriptor, boolean valid) implements Result { }

    /**
     * 代表验证成功。
     *
     * @param descriptor 描述符,表示产生这一结果的规则或规则集
     */
    record Success(Descriptor descriptor) implements Result {

        /** 以空名而无属性为成功结果. */
        public static final Success EMPTY = new Success(Descriptor.EMPTY);

        @Override
        public boolean valid() {
            return true;
        }
    }

    /**
     * 代表一个已中止的验证结果,当例外时生成
     * 在规则评价中抛出,而不是正常的成败。
     *
     * @param descriptor 说明说明产生这一结果的规则或规则集;
     *                   当例外发生在属于{@code RuleSet}项规则的一部分,
     *                   此识别附件规则集, 而不是单个规则
     * @param ruleName   例外发生的具体规则的名称
     * @param exception  导致验证中止的例外
     */
    record Abort(Descriptor descriptor,
                 Exception exception,
                 String ruleName) implements Result {

        @Override
        public boolean valid() {
            return false;
        }
    }
}
