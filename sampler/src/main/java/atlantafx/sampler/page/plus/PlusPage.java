/* SPDX-License-Identifier: MIT */
package atlantafx.sampler.page.plus;

import atlantafx.sampler.event.DefaultEventBus;
import atlantafx.sampler.event.NavEvent;
import atlantafx.sampler.page.OutlinePage;
import java.net.URI;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.jspecify.annotations.Nullable;

/** Plus 扩展索引；每项链接进入自己的采样页面，而不是切换共享容器。 */
public final class PlusPage extends OutlinePage {
    public static final String NAME = "控件总览";

    public PlusPage() {
        setId("plus-overview");
        enableResponsiveContent();
        addPageHeader();
        addFormattedText("Plus 扩展采用原采样器的独立导航、原生示例容器和右侧目录。"
            + "从左栏选择一个控件，或在此处打开控件页面，查看对应的实时预览及 Java 源码。");
        for (PlusPages.Category category : PlusPages.Category.values()) {
            var entries = new VBox(8);
            for (PlusPages.Entry entry : PlusPages.entries()) {
                if (entry.category() == category) {
                    var link = new Hyperlink(entry.label() + " · " + entry.id());
                    link.setOnAction(_ -> DefaultEventBus.getInstance().publish(new NavEvent(entry.pageClass())));
                    var description = new Label(entry.summary());
                    description.setWrapText(true);
                    entries.getChildren().add(new VBox(2, link, description));
                }
            }
            addSection(category.label(), entries);
        }
    }

    @Override public String getName() { return NAME; }
    @Override public @Nullable URI getJavadocUri() { return null; }
}
