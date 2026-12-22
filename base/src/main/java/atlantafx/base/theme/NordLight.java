/* SPDX-License-Identifier: MIT */

package atlantafx.base.theme;

/**
 * 以<a href="https://www.nordtheme.com/">北 </a>色调为主题.
 */
public final class NordLight implements Theme {

    public NordLight() {
        // 默认构造方法
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return "Nord Light";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getUserAgentStylesheet() {
        return "/atlantafx/base/theme/nord-light.css";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getUserAgentStylesheetBSS() {
        return "/atlantafx/base/theme/nord-light.bss";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isDarkMode() {
        return false;
    }
}
