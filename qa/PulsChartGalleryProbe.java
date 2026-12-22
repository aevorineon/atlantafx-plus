/* SPDX-License-Identifier: MIT */
import atlantafx.sampler.Launcher;
import atlantafx.sampler.event.DefaultEventBus;
import atlantafx.sampler.event.NavEvent;
import atlantafx.sampler.page.Snippet;
import atlantafx.sampler.page.puls.PulsChartPage;
import atlantafx.sampler.theme.ThemeManager;
import io.github.aevorineon.atlantafxpuls.controls.PulsChart;
import io.github.aevorineon.atlantafxpuls.controls.PulsContributionHeatmap;
import io.github.aevorineon.atlantafxpuls.controls.PulsGauge;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import javax.imageio.ImageIO;
import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.stage.Stage;
import javafx.util.Duration;

/** 真实 Sampler 路线、逐组滚动、窄宽截图、原始数据和 Java 示例。 */
public final class PulsChartGalleryProbe extends Application {
    private Stage stage;
    private Parent page;
    private ScrollPane scroll;
    private List<Node> tiles;
    private boolean passed;
    private long start;
    private final HashSet<PulsChart.Kind> kinds = new HashSet<>();
    private int viewportCount;

    @Override public void start(Stage appStage) {
        stage = appStage;
        new Launcher().start(stage);
        later(600, () -> {
            start = System.nanoTime();
            DefaultEventBus.getInstance().publish(new NavEvent(PulsChartPage.class));
            later(360, this::checkRoute);
        });
    }

    private void checkRoute() {
        var root = stage.getScene().getRoot();
        page = (Parent) root.lookup("#puls-chart-gallery");
        need(page != null && page.isVisible(), "图表页面未进入正式路由");
        scroll = (ScrollPane) page.lookup("#puls-chart-gallery-scroll");
        need(scroll != null && page.lookup(".combo-box") == null, "不能用下拉选择图表");
        tiles = page.lookupAll(".puls-analysis-gallery-tile").stream().sorted(Comparator
            .comparingDouble((Node node) -> node.localToScene(node.getLayoutBounds()).getMinY())
            .thenComparingDouble(node -> node.localToScene(node.getLayoutBounds()).getMinX())).toList();
        need(tiles.size() == 61, "59 图表景例，以及自定义仪表盘和日历：" + tiles.size());
        var active = page.lookupAll(".puls-analysis-chart").size();
        need(active < tiles.size() / 2.0, "首屏不应该初始化所有图形：" + active);
        for (int n = 1; n <= 3; n++) need(page.lookup("#puls-stat-example-" + n) != null, "统计卡 " + n);
        for (int n = 1; n <= 7; n++) need(!new Snippet(PulsChartPage.class, n).getSourceCode().isBlank(), "缺少可复制源码 " + n);
        need(new Snippet(PulsChartPage.class, 3).getSourceCode().contains("setSegmentPaintResolver"), "分段配置源码");
        need(new Snippet(PulsChartPage.class, 7).getSourceCode().contains("withColumnFill"), "统一视觉配置源码");
        System.out.printf("GALLERY FIRST VIEW active=%d slots=%d routeWaitMs=%d%n",
            active, tiles.size(), (System.nanoTime() - start) / 1000000);
        snapshot("charts-gallery-light.png");
        visit(0);
    }

    private void visit(int index) {
        if (index >= tiles.size()) {
            need(kinds.size() == 27, "应渲染 27 类：实际 " + kinds);
            need(viewportCount == 61, "全部 61 卡经过实际视口；实际 " + viewportCount);
            checkNarrowDark();
            return;
        }
        var tile = tiles.get(index);
        bring(tile);
        later(25, () -> {
            // 挂载经由 runLater，JavaFX 下一次脉冲才会分配新子节点尺寸。
            var root = stage.getScene().getRoot();
            root.applyCss();
            root.layout();
            var rendered = page.lookup("#" + tile.getId().replace("analysis-tile-", "analysis-chart-"));
            need(rendered != null, "滚动时未初始化 " + tile.getId());
            var width = rendered.getLayoutBounds().getWidth();
            need(width >= 190 && rendered.getLayoutBounds().getHeight() >= 160,
                "实窗图表布局尺寸 " + tile.getId() + ": " + rendered.getLayoutBounds());
            if (rendered instanceof PulsChart chart) {
                need(!chart.getSeries().isEmpty() && chart.getSeries().stream().noneMatch(series -> series.data().isEmpty()),
                    "模板无数据：" + chart.getTitle());
                kinds.add(chart.getKind());
                if (tile.getId().equals("analysis-tile-line-1")) snapshot("charts-gallery-line-light.png");
                if (tile.getId().equals("analysis-tile-line-2")) need(chart.getSeries().size() == 2, "参照折线");
                if (tile.getId().equals("analysis-tile-line-3")) need(chart.isStepped(), "阶梯折线");
                need(chart.lookup(".puls-chart-plot") != null, "原生渲染区");
            } else {
                need(rendered instanceof PulsGauge || tile.getId().equals("analysis-tile-calendar"),
                    "非法预览容器：" + tile.getId());
                if (tile.getId().equals("analysis-tile-calendar"))
                    need(rendered instanceof Parent parent &&
                        parent.lookupAll(".puls-contrib-heatmap").stream().anyMatch(PulsContributionHeatmap.class::isInstance),
                        "原生日历");
            }
            viewportCount++;
            visit(index + 1);
        });
    }

    private void checkNarrowDark() {
        var manager = ThemeManager.getInstance();
        var dark = manager.getRepository().getAll().stream().filter(theme -> theme.isDarkMode()).findFirst().orElseThrow();
        manager.setTheme(dark);
        stage.setMinWidth(890);
        stage.setWidth(945);
        later(150, () -> {
            var tile = page.lookup("#analysis-tile-line-1");
            bring(tile);
            later(130, () -> {
                var chart = page.lookup("#analysis-chart-line-1");
                need(stage.getWidth() < 1000 && chart.getLayoutBounds().getWidth() >= 210, "暗色窄窗图表尺寸");
                snapshot("charts-gallery-dark-narrow.png");
                var expand = (Button)page.lookup("#puls-chart-api-expand");
                need(expand != null, "缺少完整 API 按钮");
                bring(expand);
                expand.fire();
                page.applyCss();
                page.layout();
                need(page.lookup("#puls-api-reference") != null, "未展示反射 API");
                passed = true;
                System.out.println("PULS CHART GALLERY PASS: 61 scrolled charts/cards, 27 kinds, original data, lazy first viewport, light/dark/narrow, all seven real source snippets and reflected API");
                Platform.exit();
            });
        });
    }

    private void bring(Node node) {
        var root = stage.getScene().getRoot();
        root.applyCss();
        root.layout();
        var content = scroll.getContent();
        var target = content.sceneToLocal(node.localToScene(node.getLayoutBounds())).getMinY();
        var travel = content.getLayoutBounds().getHeight() - scroll.getViewportBounds().getHeight();
        scroll.setVvalue(travel > 0 ? Math.clamp((target - 22) / travel, 0, 1) : 0);
    }

    private void snapshot(String name) {
        var folder = System.getProperty("puls.chartGalleryScreens");
        if (folder == null) return;
        try {
            var path = Files.createDirectories(Path.of(folder)).resolve(name);
            var fx = stage.getScene().snapshot(null);
            var image = new BufferedImage((int)fx.getWidth(), (int)fx.getHeight(), BufferedImage.TYPE_INT_RGB);
            var reader = fx.getPixelReader();
            for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++)
                image.setRGB(x, y, reader.getArgb(x, y));
            ImageIO.write(image, "png", path.toFile());
        } catch (java.io.IOException ex) {
            throw new AssertionError("不能保存合成截图", ex);
        }
    }

    private static void later(double ms, Runnable action) {
        var pause = new PauseTransition(Duration.millis(ms));
        pause.setOnFinished(_ -> {
            try { action.run(); } catch (Throwable failure) { failure.printStackTrace(); Platform.exit(); }
        });
        pause.play();
    }

    private static void need(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }

    @Override public void stop() { if (!passed) System.exit(1); }
    public static void main(String[] args) { launch(args); }
}

