/* SPDX-License-Identifier: MIT */

package atlantafx.validation;

/**
 * 表示在验证过程中发生的例外。
 */
public class ValidationException extends RuntimeException {

    public ValidationException() {
    }

    public ValidationException(String message) {
        super(message);
    }

    public ValidationException(String message, Throwable cause) {
        super(message, cause);
    }

    public ValidationException(Throwable cause) {
        super(cause);
    }
}
