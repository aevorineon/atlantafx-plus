/* SPDX-License-Identifier: MIT */

package atlantafx.base.theme;

import org.jspecify.annotations.Nullable;

import java.net.URLStreamHandler;
import java.net.spi.URLStreamHandlerProvider;

/**
 * A{@link URLStreamHandlerProvider} 登记服务实施情况
 * {@link StylesheetURLHandler}用于自定义{@value StylesheetURLHandler#SCHEME}协议.
 */
public final class StylesheetURLHandlerProvider extends URLStreamHandlerProvider {

    @Override
    public @Nullable URLStreamHandler createURLStreamHandler(String protocol) {
        if (StylesheetURLHandler.SCHEME.equalsIgnoreCase(protocol)) {
            return new StylesheetURLHandler();
        }
        return null;
    }
}