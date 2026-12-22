/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.access;

/** 受保护的应用入口拒绝了操作，允许界面按约定统一显示提示。 */
public final class AccessDeniedException extends SecurityException {
    private final Capability capability;

    public AccessDeniedException(Capability capability) {
        super("当前身份没有操作权限: " + capability.id());
        this.capability = capability;
    }

    public Capability capability() {
        return capability;
    }
}
