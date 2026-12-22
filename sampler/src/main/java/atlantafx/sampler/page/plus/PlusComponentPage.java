/* SPDX-License-Identifier: MIT */
package atlantafx.sampler.page.plus;

import atlantafx.sampler.page.ExampleBox;
import atlantafx.sampler.page.OutlinePage;
import atlantafx.sampler.page.PlusApiReference;
import atlantafx.sampler.page.Snippet;
import io.github.aevorineon.atlantafxplus.controls.PlusStyles;
import io.github.aevorineon.atlantafxplus.samples.PlusExample;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import org.jspecify.annotations.Nullable;

/** 使用原采样器的正文、示例容器和随滚动定位的右侧目录。 */
public abstract class PlusComponentPage extends OutlinePage {
    private final PlusPages.Entry entry;
    private final List<PlusExample> examples;
    private final List<Preview> previews = new ArrayList<>();
    private boolean viewportCheckPending;

    protected PlusComponentPage(String id) {
        entry = PlusPages.require(id);
        examples = List.copyOf(entry.category().examples().apply(id));
        if (examples.isEmpty()) {
            throw new IllegalStateException("缺少控件示例：" + id);
        }

        setId("plus-page-" + id);
        enableResponsiveContent();
        scrollPane.setId("plus-viewport-" + id);
        addPageHeader();
        addFormattedText(entry.summary());
        var ids = new HashSet<String>();
        var titles = new HashSet<String>();
        for (PlusExample example : examples) {
            if (!ids.add(example.id()) || !titles.add(example.title())) {
                throw new IllegalStateException("同一页面内的示例 ID 及标题必须唯一：" + example.id());
            }
            var preview = new Preview(example);
            previews.add(preview);
            var description = new Label(example.summary());
            description.setWrapText(true);
            var box = new ExampleBox(preview, new Snippet(example.sourceClass(), example.snippetId()), description,
                "预览", "Java 源码", "复制 Java 源码");
            box.setId("plus-example-" + example.id());
            addSection(example.title(), box);
        }

        addSection("API", PlusApiReference.create(id));

        scrollPane.vvalueProperty().addListener(_ -> scheduleViewportCheck());
        scrollPane.viewportBoundsProperty().addListener(_ -> scheduleViewportCheck());
        userContent.heightProperty().addListener(_ -> scheduleViewportCheck());
        sceneProperty().addListener((_, old, scene) -> {
            if (scene != null) {
                PlusStyles.install(scene);
                scheduleViewportCheck();
            }
        });
    }

    @Override protected Consumer<Heading> createOutlineHandler() {
        var original = super.createOutlineHandler();
        return heading -> {
            if (!"API".equals(heading.title())) {
                original.accept(heading);
                return;
            }
            // API 表格可能很长，目录应将表头定位到视口起点，而不是表格中部。
            var content = scrollPane.getContent();
            var top = content.sceneToLocal(heading.anchor().localToScene(heading.anchor().getBoundsInLocal())).getMinY();
            double distance = content.getLayoutBounds().getHeight() - scrollPane.getViewportBounds().getHeight();
            double ratio = distance > 0 ? Math.clamp((top - 12) / distance, 0, 1) : 0;
            scrollPane.setVvalue(scrollPane.getVmin() + ratio * (scrollPane.getVmax() - scrollPane.getVmin()));
        };
    }

    @Override public String getName() { return entry.label(); }

    @Override public @Nullable URI getJavadocUri() { return null; }

    @Override public Class<?> getSourceClass() { return examples.getFirst().sourceClass(); }

    public List<PlusExample> examples() { return examples; }

    @Override protected void onRendered() { scheduleViewportCheck(); }

    private void scheduleViewportCheck() {
        if (viewportCheckPending || getScene() == null) {
            return;
        }
        viewportCheckPending = true;
        Platform.runLater(() -> {
            viewportCheckPending = false;
            if (getScene() == null) {
                return;
            }
            Node viewport = scrollPane.lookup(".viewport");
            if (viewport == null) {
                viewport = scrollPane;
            }
            Bounds visible = viewport.localToScene(viewport.getLayoutBounds());
            if (visible.getHeight() <= 0 || visible.getWidth() <= 0) {
                return;
            }
            for (Preview preview : previews) {
                if (!preview.mounted && preview.getScene() == getScene()
                    && visible.intersects(preview.localToScene(preview.getLayoutBounds()))) {
                    preview.mount();
                }
            }
        });
    }

    private final class Preview extends StackPane {
        private final PlusExample example;
        private boolean mounted;

        private Preview(PlusExample example) {
            this.example = example;
            setAlignment(Pos.TOP_LEFT);
            setMinWidth(0);
            setMinHeight(USE_PREF_SIZE);
            setId("plus-preview-" + example.id());
            sceneProperty().addListener(_ -> scheduleViewportCheck());
        }

        private void mount() {
            mounted = true;
            Node node = Objects.requireNonNull(example.preview().get(), "示例预览不可为空：" + example.id());
            getChildren().setAll(node);
            requestLayout();
        }

        @Override protected double computePrefHeight(double width) {
            // 加载后的原生控件可能报告零最小高度，但必须保留其实际首选高度。
            double height = super.computePrefHeight(width);
            return Math.max(108, Double.isFinite(height) ? height : 0);
        }
    }
}
