/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.mvvm;

/** 表示读请求的一次完整状态；错误文本须已通过业务安全转换才交给视图。 */
public record UiState<T>(Phase phase, T data, String detail) {
    public enum Phase { IDLE, LOADING, CONTENT, EMPTY, ERROR }

    public UiState {
        java.util.Objects.requireNonNull(phase);
        detail = detail == null ? "" : detail;
    }

    public static <T> UiState<T> idle() { return new UiState<>(Phase.IDLE, null, ""); }
    public static <T> UiState<T> loading() { return new UiState<>(Phase.LOADING, null, ""); }
    public static <T> UiState<T> success(T data, boolean empty) {
        return new UiState<>(empty ? Phase.EMPTY : Phase.CONTENT, java.util.Objects.requireNonNull(data), "");
    }
    public static <T> UiState<T> error(String detail) { return new UiState<>(Phase.ERROR, null, detail); }
}
