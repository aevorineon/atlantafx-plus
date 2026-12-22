/* SPDX-License-Identifier: MIT */

package atlantafx.sampler.page.components;

import atlantafx.base.controls.ToggleSwitch;
import atlantafx.base.theme.Theme;
import atlantafx.base.util.BBCodeParser;
import atlantafx.sampler.event.DefaultEventBus;
import atlantafx.sampler.event.ThemeEvent;
import atlantafx.sampler.page.AbstractPage;
import atlantafx.sampler.theme.HighlightJSTheme;
import atlantafx.sampler.theme.ThemeManager;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.web.HTMLEditor;

import java.net.URI;
import java.util.Objects;

public final class HtmlEditorPage extends AbstractPage {

    private static final PseudoClass USE_LOCAL_URL = PseudoClass.getPseudoClass("use-local-url");

    public static final String NAME = "HTMLEditor";

    @Override
    public String getName() {
        return NAME;
    }

    @Override
    public URI getJavadocUri() {
        return URI.create("https://openjfx.io/javadoc/20/javafx.web/javafx/scene/web/HTMLEditor.html");
    }

    private HTMLEditor editor = createHtmlEditor();

    public HtmlEditorPage() {
        super();

        addPageHeader();
        addFormattedText("""
            A control that allows for users to edit text, and apply styling to this text. \
            The underlying data model is HTML, although this is not shown visually to the end-user."""
        );
        addNode(editorSample());

        // 更新应用主题更改上的编辑器颜色
        DefaultEventBus.getInstance().subscribe(ThemeEvent.class, _ -> {
            editor.setHtmlText(generateContent());
            editor.requestFocus();
        });

        editor.requestFocus();
    }

    private VBox editorSample() {
        var description = BBCodeParser.createFormattedText("""
            Since AtlantaFX themes are also distributed as CSS files, they can't contain any images. \
            Unfortunately, reusing Modena resources in theme also isn't possible, because the they \
            are located in [font=monospace]'com/sun/javafx/*'[/font] package, which isn't opened in \
            OpenJFX [font=monospace]'module-info'[/font]. But you can still copy Modena images and \
            overwrite [i]HMTLEditor[/i] CSS in your app."""
        );

        var fixToggle = new ToggleSwitch("Apply Fix");

        var content = new VBox(20, editor, description, fixToggle);
        content.setAlignment(Pos.TOP_CENTER);
        VBox.setVgrow(content, Priority.ALWAYS);

        fixToggle.selectedProperty().addListener((_, _, val) -> {
            // 工具栏图标不能在不创建新编辑器实例 #javafx-bug 的情况下被修改回来
            try {
                editor = createHtmlEditor();
                editor.pseudoClassStateChanged(USE_LOCAL_URL, val);
                content.getChildren().set(0, editor);
                editor.requestFocus();
            } catch (Exception ignored) {
                // hush internal HTML editor errors, because everything
                // 我们在这里确实是一个丑陋的黑客 围绕遗产控制反正
            }
        });

        return content;
    }

    private HTMLEditor createHtmlEditor() {
        var editor = new HTMLEditor();
        editor.setPrefHeight(400);
        editor.setHtmlText(generateContent());
        VBox.setVgrow(editor, Priority.ALWAYS);
        return editor;
    }

    private String generateContent() {
        var tm = ThemeManager.getInstance();
        Theme samplerTheme = tm.getTheme();
        HighlightJSTheme hlTheme = tm.getMatchingSourceCodeHighlightTheme(
            Objects.requireNonNull(samplerTheme)
        );
        var text = String.join("<br/><br/>", generate(
            () -> String.join(" ", FAKER.lorem().paragraphs(5)), 5)
        );

        return "<!DOCTYPE html>"
            + "<html>"
            + "<body style=\""
            + "background-color:" + hlTheme.getBackground() + ";"
            + "color:" + hlTheme.getForeground() + ";"
            + "font-family:" + tm.getFontFamily() + ";"
            + "font-size:" + tm.getFontSize() + "px;"
            + "\">"
            + text
            + "</body>"
            + "</html>";
    }
}
