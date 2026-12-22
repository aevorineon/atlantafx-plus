/* SPDX-License-Identifier: MIT */
package atlantafx.orders.scaffold.ui;

import java.util.Objects;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;

/** 内部线程与宿主检查。工具不存储全局活动窗口。 */
final class FxScope {
    private FxScope() { }

    static void requireThread() {
        if (!Platform.isFxApplicationThread()) {
            throw new IllegalStateException("请在 JavaFX 应用线程上调用脚手架 UI 工具。");
        }
    }

    static Scene requireAttached(Node host) {
        requireThread();
        return Objects.requireNonNull(Objects.requireNonNull(host, "host").getScene(),
            "请使用已挂载到 Scene 的宿主。");
    }

    static void onFx(Runnable work) {
        if (Platform.isFxApplicationThread()) work.run();
        else Platform.runLater(work);
    }
}
