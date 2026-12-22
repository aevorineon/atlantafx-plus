/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxplus.samples;

import java.util.Objects;
import java.util.function.Supplier;
import javafx.scene.Node;

/** 一个可独立运行的示例，以及定位其真实 Java 源码的标记。 */
public record PlusExample(String id, String title, String summary, Supplier<Node> preview,
                          Class<?> sourceClass, int snippetId) {
    public PlusExample {
        if (!Objects.requireNonNull(id, "id").matches("[a-z0-9]+(?:-[a-z0-9]+)*")) {
            throw new IllegalArgumentException("示例 ID 应为连字符分隔的小写标识：" + id);
        }
        if (Objects.requireNonNull(title, "title").isBlank() || snippetId < 1) {
            throw new IllegalArgumentException("示例标题不能为空，源码编号必须大于零。");
        }
        Objects.requireNonNull(summary, "summary");
        Objects.requireNonNull(preview, "preview");
        Objects.requireNonNull(sourceClass, "sourceClass");
    }
}
