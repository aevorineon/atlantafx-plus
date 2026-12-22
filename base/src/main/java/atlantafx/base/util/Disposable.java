package atlantafx.base.util;

/**
 * 拥有必须明确释放的资源的组成部分.
 */
public interface Disposable {

    /**
     * 释放本构成部分持有的任何资源。
     *
     * <p>在使用这种方法之后,应考虑该组件
     * 无法使用; 与它的进一步互动导致未定义的行为.
     */
    void dispose();
}
