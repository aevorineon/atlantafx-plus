/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.access;

import java.util.Objects;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;

/**
 * 每个工作台独立的身份状态。路由和按钮可订阅变化；应用用例必须在执行前再次检查。
 * 接入真实系统时，应由身份适配器在 JavaFX 应用线程安装已验证的声明，服务端仍须独立授权。
 * 此类不校验凭据，不跨进程同步，也不保护可由用户直接读取的本地数据。
 */
public final class AccessSession {
    private volatile AccessPrincipal snapshot;
    private final ReadOnlyObjectWrapper<AccessPrincipal> principal = new ReadOnlyObjectWrapper<>(this, "principal");

    /** 新工作区默认未登录，所有权限均拒绝。 */
    public AccessSession() {}

    public AccessSession(AccessPrincipal principal) {
        install(principal);
    }

    /** 未建立会话时返回 null。 */
    public AccessPrincipal principal() {
        return snapshot;
    }

    public ReadOnlyObjectProperty<AccessPrincipal> principalProperty() {
        return principal.getReadOnlyProperty();
    }

    /** 仅由组装层在 JavaFX 应用线程调用；不是登录验证接口。 */
    public void install(AccessPrincipal next) {
        update(Objects.requireNonNull(next, "身份不能为空"));
    }

    public void clear() {
        update(null);
    }

    private void update(AccessPrincipal next) {
        snapshot = next;
        principal.set(next);
        // JavaFX 属性惰性恢复。即使观察者只读线程安全快照，下一次变更也须继续通知。
        principal.get();
    }

    public boolean allows(Capability capability) {
        Objects.requireNonNull(capability, "权限不能为空");
        // 读取不可变快照，后台导出等可在写入前再次校验。
        AccessPrincipal current = snapshot;
        return current != null && current.allows(capability);
    }

    public void require(Capability capability) {
        if (!allows(capability)) throw new AccessDeniedException(capability);
    }

    /** 用于菜单和按钮的可见性或可用性，不替代调用入口处的 require。 */
    public BooleanBinding allowedBinding(Capability capability) {
        Objects.requireNonNull(capability, "权限不能为空");
        var source = principalProperty();
        return Bindings.createBooleanBinding(() -> {
            var current = source.get();
            return current != null && current.allows(capability);
        }, source);
    }
}
