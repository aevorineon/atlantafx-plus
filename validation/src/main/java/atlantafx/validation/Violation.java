/* SPDX-License-Identifier: MIT */

package atlantafx.validation;

import org.jspecify.annotations.Nullable;

/**
 * 代表单一验证约束违反,由代码识别
 * 和可选的人类可读信息。
 *
 * @param code    违反守则
 * @param message 违反信息,或{@code null}如果未提供
 */
public record Violation(int code, @Nullable String message) { }
