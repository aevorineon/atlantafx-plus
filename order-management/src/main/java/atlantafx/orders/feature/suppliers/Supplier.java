/* SPDX-License-Identifier: MIT */
package atlantafx.orders.feature.suppliers;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

/** 供应商档案。ID 稳定且不参与编辑，编码在数据集内保持唯一。 */
public record Supplier(UUID id, String code, String name, String contact, String phone,
                       int leadDays, Status status, String note) {
    public enum Status {
        ACTIVE("合作中"), PAUSED("已停用");

        private final String label;

        Status(String label) {
            this.label = label;
        }

        @Override public String toString() {
            return label;
        }
    }

    /** 表单输入；由服务在进入文件仓库前统一清理并验证。 */
    public record Draft(String code, String name, String contact, String phone, int leadDays, String note) {
        static Draft of(Supplier supplier) {
            return new Draft(supplier.code(), supplier.name(), supplier.contact(), supplier.phone(),
                supplier.leadDays(), supplier.note());
        }

        Supplier build(UUID id, Status status) {
            return new Supplier(id, code, name, contact, phone, leadDays, status, note);
        }
    }

    public Supplier {
        Objects.requireNonNull(id, "供应商标识不能为空");
        code = normalizeCode(code);
        name = string(name, 80, "供应商名称");
        if (name.isEmpty()) throw new IllegalArgumentException("请输入供应商名称。");
        contact = string(contact, 40, "联系人");
        phone = normalizePhone(phone);
        if (leadDays < 0 || leadDays > 365) throw new IllegalArgumentException("交货周期须在 0 至 365 天内。");
        Objects.requireNonNull(status, "状态不能为空");
        note = string(note, 200, "备注");
    }

    static String normalizeCode(String code) {
        var normalized = string(code, 20, "供应商编码").toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z0-9][A-Z0-9_-]{1,19}")) {
            throw new IllegalArgumentException("编码须为 2 至 20 位英文字母、数字、下划线或短横线，且以字母或数字开头。");
        }
        return normalized;
    }

    static String normalizePhone(String phone) {
        var normalized = string(phone, 30, "联系电话");
        if (!normalized.isEmpty() && (!normalized.matches("[0-9+() .\\-]+")
            || normalized.chars().filter(c -> c >= '0' && c <= '9').count() < 5)) {
            throw new IllegalArgumentException("联系电话至少包含五位数字，仅支持数字、空格以及 +()-.");
        }
        return normalized;
    }

    static String string(String input, int max, String label) {
        var normalized = input == null ? "" : input.strip();
        if (normalized.length() > max) throw new IllegalArgumentException(label + "最多 " + max + " 个字符。");
        return normalized;
    }

    boolean matches(String term) {
        return code.toLowerCase(Locale.ROOT).contains(term) || name.toLowerCase(Locale.ROOT).contains(term)
            || contact.toLowerCase(Locale.ROOT).contains(term);
    }
}
