/* SPDX-License-Identifier: MIT */

package atlantafx.base.theme;

/**
 * 基于 <a href="https://primer.style/"> GitHub Primer </a> 彩色调色板的主题.
 */
public final class PrimerDark implements Theme {

    public PrimerDark() {
        // 默认构造方法
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return "Primer Dark";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getUserAgentStylesheet() {
        return "/atlantafx/base/theme/primer-dark.css";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getUserAgentStylesheetBSS() {
        return "/atlantafx/base/theme/primer-dark.bss";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isDarkMode() {
        return true;
    }
}
