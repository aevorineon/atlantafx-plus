/* SPDX-License-Identifier: MIT */

package atlantafx.base.theme;

/**
 * 基于 <a href="https://draculatheme.com"> Dracula </a> 彩色调色板的主题.
 */
public class Dracula implements Theme {

    public Dracula() {
        // 默认构造方法
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getName() {
        return "Dracula";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getUserAgentStylesheet() {
        return "/atlantafx/base/theme/dracula.css";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getUserAgentStylesheetBSS() {
        return "/atlantafx/base/theme/dracula.bss";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isDarkMode() {
        return true;
    }
}
