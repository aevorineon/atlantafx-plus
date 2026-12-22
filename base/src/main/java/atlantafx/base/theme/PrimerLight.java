/* SPDX-License-Identifier: MIT */

package atlantafx.base.theme;

/**
 * 基于 <a href="https://primer.style/"> GitHub Primer </a> 彩色调色板的主题.
 */
public final class PrimerLight implements Theme {

    public PrimerLight() {
        // 默认构造方法
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return "Primer Light";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getUserAgentStylesheet() {
        return "/atlantafx/base/theme/primer-light.css";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getUserAgentStylesheetBSS() {
        return "/atlantafx/base/theme/primer-light.bss";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isDarkMode() {
        return false;
    }
}
