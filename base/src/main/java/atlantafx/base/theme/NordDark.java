/* SPDX-License-Identifier: MIT */

package atlantafx.base.theme;

/**
 * 以<a href="https://primer.style/">北 </a>色调为主题.
 */
public final class NordDark implements Theme {

    public NordDark() {
        // 默认构造方法
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return "Nord Dark";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getUserAgentStylesheet() {
        return "/atlantafx/base/theme/nord-dark.css";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getUserAgentStylesheetBSS() {
        return "/atlantafx/base/theme/nord-dark.bss";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isDarkMode() {
        return true;
    }
}
