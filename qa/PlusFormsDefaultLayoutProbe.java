/* SPDX-License-Identifier: MIT */
import atlantafx.sampler.Launcher;
import atlantafx.sampler.event.DefaultEventBus;
import atlantafx.sampler.event.NavEvent;
import atlantafx.sampler.page.ExampleBox;
import atlantafx.sampler.page.Snippet;
import atlantafx.sampler.page.components.AccordionPage;
import atlantafx.sampler.page.plus.PlusComponentPage;
import atlantafx.sampler.page.plus.PlusPages;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.geometry.Point2D;
import javafx.scene.AccessibleRole;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.robot.Robot;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Stage;
import javafx.util.Duration;

/** 使用正式 Launcher 默认尺寸逐页检查真实布局和屏幕像素，不替换容器、样式或强制布局。 */
public final class PlusFormsDefaultLayoutProbe extends Application {
    private static final List<String> ROUTES = List.of("form","input-number","input-tag","input-otp","upload","accordion");
    private final List<String> results = new ArrayList<>();
    private Stage stage;
    private Robot robot;
    private int route, part, previewPixels, sourcePixels, pixelSamples;
    private boolean allPixels;
    private boolean passed;
    private ScrollPane viewport;
    private List<ExampleBox> boxes;
    private List<String> examples;
    private List<String> expectedSources;
    private Node preview;
    private double previewHeight;

    @Override public void start(Stage stage) throws Exception {
        this.stage = stage;
        allPixels = getParameters().getRaw().contains("--all-pixels");
        new Launcher().start(stage);
        Thread.currentThread().setUncaughtExceptionHandler((thread, error) -> fail(error));
        robot = new Robot();
        later(390, this::openRoute);
    }

    private void openRoute() {
        if (route == ROUTES.size()) {
            require(results.size() == 53, "应验证 50 个 Plus 示例及 3 个原版示例，实际 " + results.size());
            System.out.printf("PASS 默认 Launcher %.0f×%.0f: Plus 50 示例及原 Accordion 3 示例均成功；真实截图样本 %d 项，预览像素 %d，源码像素 %d%n",
                stage.getScene().getWidth(), stage.getScene().getHeight(), pixelSamples, previewPixels, sourcePixels);
            passed = true;
            stage.close();
            Platform.exit();
            return;
        }
        String id = ROUTES.get(route);
        DefaultEventBus.getInstance().publish(new NavEvent(id.equals("accordion")
            ? AccordionPage.class : PlusPages.require(id).pageClass()));
        later(230, this::setupRoute);
    }

    private void setupRoute() {
        String id = ROUTES.get(route);
        var root = stage.getScene().getRoot();
        if (id.equals("accordion")) {
            var byType = descendants(root, AccordionPage.class);
            require(byType.size() == 1, "原版 Accordion 未打开");
            viewport = descendants(byType.getFirst(), ScrollPane.class).getFirst();
            boxes = descendants(viewport.getContent(), ExampleBox.class);
            examples = List.of("usage","dense","alternative-icon");
            expectedSources = List.of(1,2,3).stream().map(id1 -> new Snippet(AccordionPage.class, id1).getSourceCode()).toList();
        } else {
            var page = (PlusComponentPage) root.lookup("#plus-page-" + id);
            require(page != null, "导航未打开 " + id);
            viewport = (ScrollPane) page.lookup("#plus-viewport-" + id);
            examples = page.examples().stream().map(ex -> ex.id()).toList();
            expectedSources = page.examples().stream().map(ex -> new Snippet(ex.sourceClass(),ex.snippetId()).getSourceCode()).toList();
            boxes = examples.stream().map(ex -> (ExampleBox) page.lookup("#plus-example-" + ex)).toList();
        }
        require(boxes.size() == examples.size(), "示例数不匹配 " + id);
        part = 0;
        openPreview();
    }

    private void openPreview() {
        if (part == boxes.size()) { route++; openRoute(); return; }
        var box = boxes.get(part);
        scrollTo(box);
        later(70, () -> {
            scrollTo(box);
            later(65, this::collectPreview);
        });
    }

    private void collectPreview() {
        var box = boxes.get(part);
        preview = route == ROUTES.size() - 1 ? previewChild(box) : box.lookup("#plus-preview-" + examples.get(part));
        require(preview instanceof Parent p && !p.getChildrenUnmodifiable().isEmpty(), current() + " 预览仍未装载");
        previewHeight = preview.getLayoutBounds().getHeight();
        require(previewHeight >= 17, current() + " 预览高度不足: " + previewHeight);
        if (allPixels || part == 0) previewPixels += visibleInk(preview, false);
        toggle(box, route == ROUTES.size() - 1 ? "Code" : "Java 源码");
        later(65, () -> {
            scrollTo(box);
            later(65, this::collectSource);
        });
    }

    private void collectSource() {
        var box = boxes.get(part);
        Node source = box.lookup(".snippet");
        if (source == null) source = previewChild(box);
        double height=source.getLayoutBounds().getHeight();
        require(source != preview && height > 36, current() + " 源码高度不足: " + height);
        if (source instanceof ScrollPane codeScroll) {
            var textFlows=descendants(codeScroll.getContent(),TextFlow.class);
            require(textFlows.size()==1 && !expectedSources.get(part).isBlank(), current() + " 缺少真实源文件或文本流");
            String captured=textFlows.getFirst().getChildren().stream().map(Text.class::cast).map(Text::getText)
                .collect(Collectors.joining());
            require(captured.equals(expectedSources.get(part)), current() + " 源码渲染的文字和行分隔符必须与标记内容一致");
        }
        boolean sample = allPixels || part == 0;
        int ink = sample ? visibleInk(source, true) : 0;
        if (sample) pixelSamples++;
        sourcePixels += ink;
        results.add(current());
        System.out.printf("%s 预览 %.0f px，源码 %.0f px%s%n", current(), previewHeight,
            source.getLayoutBounds().getHeight(), sample ? "，实屏源码笔画像素 " + ink : "，文字与源文件一致");
        toggle(box, route == ROUTES.size() - 1 ? "Preview" : "预览");
        later(55, () -> {
            require(preview.getScene() == stage.getScene() && preview.getLayoutBounds().getHeight() >= 17,
                current() + " 返回预览后布局坍塌");
            part++;
            openPreview();
        });
    }

    private int visibleInk(Node node, boolean code) {
        Bounds area = node.localToScreen(node.getLayoutBounds());
        Node clipped = viewport.lookup(".viewport");
        require(area != null && clipped != null, current() + " 屏幕坐标不存在");
        var clip = clipped.localToScreen(clipped.getLayoutBounds());
        double x = Math.ceil(Math.max(area.getMinX(), clip.getMinX()) + (code ? 36 : 1));
        double y = Math.ceil(Math.max(area.getMinY(), clip.getMinY()) + 2);
        double w = Math.floor(Math.min(Math.min(area.getMaxX(), clip.getMaxX()) - x - 10, 360));
        double h = Math.floor(Math.min(Math.min(area.getMaxY(), clip.getMaxY()) - y - 3, code ? 53 : 68));
        require(w > 58 && h > 8, current() + " 实际可见区域不足: " + w + "×" + h);
        WritableImage capture = robot.getScreenCapture(null, x, y, w, h, true);
        int ink = contrastPixels(capture);
        if (ink <= 18 && code) {
            // 最后一节滚动到页末时，狭小截取可能落在源码的空白首行或边距。
            double retryLeft=Math.ceil(Math.max(area.getMinX(),clip.getMinX())+7);
            double retryWidth=Math.floor(Math.min(area.getMaxX(),clip.getMaxX())-retryLeft-9);
            double retryHeight=Math.floor(Math.min(area.getMaxY(),clip.getMaxY())-y-10);
            if (retryWidth>60 && retryHeight>12)
                ink=contrastPixels(robot.getScreenCapture(null,retryLeft,y,retryWidth,retryHeight,true));
        }
        require(ink > 18, current() + " " + (code ? "源码" : "预览") + " 无真实可见笔画/边框，视口=" + clip + " 节点=" + area);
        return ink;
    }

    private static int contrastPixels(WritableImage capture) {
        var px=capture.getPixelReader();
        int w=(int)capture.getWidth(), h=(int)capture.getHeight();
        int[] bins = new int[32];
        for (int py = 0; py < h; py++) for (int x1 = 0; x1 < w; x1++) {
            int argb=px.getArgb(x1,py);
            int luma=(54 * (argb>>16 & 255) + 183 * (argb>>8 & 255) + 19 * (argb & 255)) >> 8;
            bins[luma>>3]++;
        }
        int backdrop=0, ink=0;
        for (int i=1;i<bins.length;i++) if (bins[i] > bins[backdrop]) backdrop=i;
        for (int i=0;i<bins.length;i++) if (Math.abs(i-backdrop) >= 5) ink+=bins[i];
        return ink;
    }

    private Node previewChild(ExampleBox box) {
        var wrapper = (Parent) box.getChildrenUnmodifiable().getLast();
        return wrapper.getChildrenUnmodifiable().getFirst();
    }

    private void toggle(ExampleBox box, String caption) {
        for (var label : descendants(box, javafx.scene.control.Label.class)) {
            if (label.getAccessibleRole() == AccessibleRole.TAB_ITEM && label.getText().equals(caption)) {
                label.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ENTER, false, false, false, false));
                return;
            }
        }
        throw new AssertionError(current() + " 缺少可键盘操作的标签：" + caption);
    }

    private void scrollTo(Node box) {
        var content = viewport.getContent();
        Point2D top = content.sceneToLocal(box.localToScene(0, 0));
        double range = content.getLayoutBounds().getHeight() - viewport.getViewportBounds().getHeight();
        double fraction = range > 0 ? Math.clamp((top.getY() - 24) / range, 0, 1) : 0;
        viewport.setVvalue(viewport.getVmin() + fraction * (viewport.getVmax() - viewport.getVmin()));
    }

    private static <T extends Node> List<T> descendants(Node node, Class<T> type) {
        var result = new ArrayList<T>();
        if (type.isInstance(node)) result.add(type.cast(node));
        if (node instanceof Parent p) for (Node child : p.getChildrenUnmodifiable()) result.addAll(descendants(child, type));
        return result;
    }

    private String current() { return ROUTES.get(route) + "/" + examples.get(part); }
    private void later(double time, Runnable task) {
        var pause = new PauseTransition(Duration.millis(time));
        pause.setOnFinished(event -> { try { task.run(); } catch (Throwable failure) { fail(failure); } });
        pause.play();
    }
    private static void require(boolean ok, String explanation) { if (!ok) throw new AssertionError(explanation); }
    private void fail(Throwable failure) { failure.printStackTrace(); Platform.exit(); }
    @Override public void stop() { if (!passed) System.exit(1); }
    public static void main(String[] args) { launch(args); }
}
