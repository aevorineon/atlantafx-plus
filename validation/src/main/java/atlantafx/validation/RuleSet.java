/* SPDX-License-Identifier: MIT */

package atlantafx.validation;

import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ObservableValue;
import javafx.util.Subscription;
import org.jspecify.annotations.Nullable;

import java.lang.System.Logger.Level;
import java.util.*;
import java.util.function.Consumer;

/**
 * 代表可作为一个组进行验证的验证规则集合.
 */
public final class RuleSet implements RuleCallback<RuleSet, Failure.Composite> {

    private static final System.Logger LOG = System.getLogger(RuleSet.class.getName());
    private static @Nullable Boolean SUPPRESS_INIT_CHECK = null;

    private final String name;
    final List<Validator<?>> rules;
    private Cascade cascade = Cascade.CONTINUE;
    final Rule.Callbacks<Failure.Composite> callbacks = new Rule.Callbacks<>();

    private Subscription ruleSubscriptions = Subscription.EMPTY;
    private final ReadOnlyObjectWrapper<Result> resultProperty;
    private @Nullable Map<String, @Nullable Object> attributes = null;

    /**
     * 从给定的验证规则中构造一个以 {@link RuleSet}为名的。
     *
     * @param name  规则集的可选名称
     * @param rules 包含在集中的验证符
     */
    private RuleSet(@Nullable String name, Validator<?>... rules) {
        if (Rule.hasDuplicates(rules)) {
            throw new IllegalArgumentException("Duplicate rules are not allowed.");
        }

        if (name == null || name.isEmpty()) {
            if (rules.length > 0) {
                var first = rules[0].asRule().name();
                int extra = rules.length - 1;
                name = extra > 0
                    ? String.format("RuleSet[%s +%d]", first, extra)
                    : String.format("RuleSet[%s]", first);
            } else {
                name = "RuleSet@" + Integer.toHexString(System.identityHashCode(this));
            }
        }
        this.name = name;

        this.rules = new ArrayList<>(Arrays.asList(rules));

        this.resultProperty = new ReadOnlyObjectWrapper<>(
            new Result.Initial(Descriptor.of(name, attributes), true)
        );
    }

    /**
     * 从给定的验证规则创建新的 {@link RuleSet}。
     *
     * @param rules 包含在集中的验证符
     */
    public static RuleSet of(Validator<?>... rules) {
        return new RuleSet(null, rules);
    }

    /**
     * 从给定的验证规则中创建一个新的命名为 {@link RuleSet}。
     *
     * @param name  规则集的可选名称
     * @param rules 包含在集中的验证符
     */
    public static RuleSet of(@Nullable String name, Validator<?>... rules) {
        return new RuleSet(name, rules);
    }

    /**
     * 规则集的名称。
     *
     * <p>如果在施工过程中未指定名称,则自动
     * 生成的名称返回。
     */
    public String name() {
        return name;
    }

    /**
     * 配置此集, 以在任何个人时立即更新其结果
     * 规则在它内部改变它的验证结果。
     *
     * <p> 这种方法执行下列动作:
     * <ul>
     * <li> 使本集中的所有规则都具有反应性({@link Rule#immediate()}). </li>
     * <li> 加入所有审定结果的更改。 </li>
     * <li>Revalidates all rules in this set and updates the set's own validation result accordingly.</li>
     * </ul>
     */
    public RuleSet immediate() {
        initCheck("immediate");

        for (var rule : rules) {
            if (rule instanceof Rule<?> r) {
                r.immediate();
            }
        }

        if (result().initial()) {
            initRuleSetSubscription();
            revalidate();
        }

        return this;
    }

    /**
     * 设置此集规则的级联行为。
     * 默认状态为{@link Cascade#CONTINUE}.
     *
     * @param cascade 级联行为
     */
    public RuleSet cascade(@Nullable Cascade cascade) {
        initCheck("cascade");

        this.cascade = Objects.requireNonNullElse(cascade, Cascade.CONTINUE);
        return this;
    }

    /**
     * 返回本集内规则的级联行为。
     */
    public Cascade cascade() {
        return cascade;
    }

    /**
     * 返回本集中不可更改的验证规则列表。
     */
    public List<Validator<?>> rules() {
        return List.copyOf(rules);
    }

    /**
     * 返回此集中针对给定属性执行验证的规则。
     *
     * @param <T>      由属性所包裹的值类型
     * @param property 查找属性实例
     */
    @SuppressWarnings("unchecked")
    public @Nullable <T> Rule<T> get(ObservableValue<T> property) {
        return (Rule<T>) rules.stream()
            .filter(r -> r.asRule().sourceProperty() == property)
            .findFirst()
            .orElse(null);
    }

    /**
     * 返回与给定的字段名称相联的此集规则。
     *
     * @param name 已验证字段的名称
     */
    public @Nullable Rule<?> get(String name) {
        //noinspection ConstantValue
        if (name == null) {
            return null;
        }
        return (Rule<?>) rules.stream()
            .filter(r -> Objects.equals(r.asRule().name(), name))
            .findFirst()
            .orElse(null);
    }

    //region CALLBACKS
    //*************************************************************************

    @Override
    public RuleSet onSuccess(@Nullable Consumer<Result.Success> handler) {
        initCheck("onSuccess");
        callbacks.success = handler;
        return this;
    }

    @Override
    public RuleSet onFailure(@Nullable Consumer<Failure.Composite> handler) {
        initCheck("onFailure");
        callbacks.failure = handler;
        return this;
    }

    @Override
    public RuleSet onException(Consumer<Result.Abort> handler) {
        initCheck("onException");
        callbacks.exception = handler;
        return this;
    }

    @Override
    public RuleSet doFinally(Consumer<Descriptor> handler) {
        initCheck("doFinally");
        callbacks.finale = handler;
        return this;
    }
    //endregion

    //region VALIDATOR
    //*************************************************************************

    /**
     * 返回可观察到的验证结果。
     */
    public ReadOnlyObjectWrapper<Result> resultProperty() {
        return resultProperty;
    }

    /**
     * 返回验证结果。
     */
    public Result result() {
        return resultProperty.get();
    }

    /**
     * 当验证时创建可观测布尔绑定值为 {@code true}
     * 结果有效。
     */
    public ObservableValue<Boolean> observeValid() {
        return Bindings.createBooleanBinding(() -> result().valid(), resultProperty());
    }

    /**
     * 当验证时创建可观测布尔绑定值为 {@code true}
     * 结果无效。
     */
    public ObservableValue<Boolean> observeInvalid() {
        return Bindings.createBooleanBinding(() -> result().invalid(), resultProperty());
    }

    /**
     * Revalidates all rules in the set.
     */
    public Result revalidate() {
        try {
            // 布尔站 = false;
            for (var rule : rules) {
                try {
                    // 如果(rule.result (). 初始() {
                    //     rule.revalidate();
                    // {\fn方正黑体简体\fs18\b1\bord1\shad1\3cH2F2F2F}(停止)其他情况
                    //     var结果=rule.revalidate ();
                    //     if (result.invalid() && cascade == Cascade.STOP) {
                    //         stop = true;
                    //     }
                    // }

                    // deliberately not revalidate rules in initial state (even once) at Cascade.STOP
                    var result = rule.revalidate();
                    if (result.invalid() && cascade == Cascade.STOP) {
                        break;
                    }
                } catch (Exception e) {
                    var abortResult = new Result.Abort(
                        Descriptor.of(name, attributes), e, rule.asRule().name()
                    );
                    resultProperty.set(abortResult);

                    if (callbacks.exception != null) {
                        callbacks.exception.accept(abortResult);
                        return abortResult;
                    } else {
                        throw e;
                    }
                }
            }
            return updateResult();
        } finally {
            if (callbacks.finale != null) {
                callbacks.finale.accept(Descriptor.of(name, attributes));
            }
        }
    }

    /**
     * 当验证结果改变时, 注册要执行的回调。
     *
     * @param consumer 执行结果变化的动作
     * @return 可用于取消订阅的订阅
     */
    public Subscription subscribe(Consumer<Result> consumer) {
        return resultProperty.subscribe(consumer);
    }
    //endregion

    //region AUXILIARY
    //*************************************************************************

    /**
     * 与此规则集关联自定义密钥值属性。
     *
     * @param key   属性密钥
     * @param value 属性值
     * @see RuleOptionsBuilder#attribute(String, Object)
     */
    public RuleSet attribute(String key, @Nullable Object value) {
        if (attributes == null) {
            attributes = new TreeMap<>();
        }
        attributes.put(key, value);

        return this;
    }

    /**
     * 与此规则一并设置的关联多自定义密钥-值属性。
     *
     * @param attributes 属性图
     * @see RuleOptionsBuilder#attributes(Map) .
     */
    public RuleSet attributes(Map<String, Object> attributes) {
        attributes.forEach(this::attribute);
        return this;
    }

    /**
     * 取消此规则设置, 并取消所有财产倾听者注册。
     *
     * <p> 这种方法是可选的,只有在此规则的寿命设定时才需要
     * 的寿命比有效物体的寿命短。
     */
    public void dispose() {
        ruleSubscriptions.unsubscribe();
        ruleSubscriptions = Subscription.EMPTY;

        for (var rule : rules) {
            if (rule instanceof Rule<?> r) {
                r.dispose();
            }
        }

        rules.clear();
        attributes = null;
        callbacks.dispose();
    }

    private Result updateResult() {
        try {
            var failures = new ArrayList<Failure>();
            Result.Abort ruleAbort = null;

            for (var rule : rules) {
                var ruleResult = rule.resultProperty().get();

                if (ruleResult instanceof Result.Abort r) {
                    ruleAbort = r;
                    break;
                }
                if (ruleResult.invalid() && ruleResult instanceof Failure f) {
                    failures.add(f);
                    if (cascade == Cascade.STOP) {
                        break;
                    }
                }
            }

            if (ruleAbort != null) {
                var abortResult = new Result.Abort(
                    Descriptor.of(name, attributes),
                    ruleAbort.exception(),
                    ruleAbort.ruleName()
                );
                resultProperty.set(abortResult);

                if (callbacks.exception != null) {
                    callbacks.exception.accept(abortResult);
                }
                return abortResult;
            }

            Result result = failures.isEmpty()
                ? new Result.Success(Descriptor.of(name, attributes))
                : new Failure.Composite(Descriptor.of(name, attributes), failures);

            resultProperty.set(result);

            if (result.valid() && callbacks.success != null && result instanceof Result.Success s) {
                callbacks.success.accept(s);
            }
            if (result.invalid() && callbacks.failure != null && result instanceof Failure.Composite f) {
                callbacks.failure.accept(f);
            }

            return result;
        } finally {
            if (callbacks.finale != null) {
                callbacks.finale.accept(Descriptor.of(name, attributes));
            }
        }
    }

    private void initRuleSetSubscription() {
        var subscriptions = new Subscription[rules.size()];
        for (int i = 0; i < rules.size(); i++) {
            subscriptions[i] = rules.get(i).resultProperty().subscribe(this::updateResult); // 懒散的听众
        }
        ruleSubscriptions = () -> {
            for (var subscription : subscriptions) {
                subscription.unsubscribe();
            }
        };
    }

    private void initCheck(String caller) {
        if (SUPPRESS_INIT_CHECK == null) {
            SUPPRESS_INIT_CHECK = Boolean.getBoolean(Validator.SUPPRESS_INIT_CHECK_PROPERTY);
        }
        if (SUPPRESS_INIT_CHECK) {
            return;
        }

        if (!result().initial() && LOG.isLoggable(Level.WARNING)) {
            var message = "%s.%s() | Rule set properties should not be updated after initialization:\n"
                .formatted(name, caller);
            message += String.join("\n\t-> ", Rule.getCallChain(5, 1));
            LOG.log(Level.WARNING, message);
        }
    }
    //endregion
}
