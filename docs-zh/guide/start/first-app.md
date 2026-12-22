# 写第一个 JavaFX 窗口

目标：一个窗口同时显示 JavaFX 原生按钮、AtlantaFX 开关和 PLUS 统计卡，点按按钮时只更新内存数值。先按[接入独立 Maven 工程](dependencies.md)准备 `pom.xml`。

## 1. 声明模块

在 `src/main/java/module-info.java` 写入：

```java
module demo.atlantafx {
    requires javafx.controls;
    requires atlantafx.base;
    requires io.github.aevorineon.atlantafxplus.controls;

    exports demo.atlantafx to javafx.graphics;
}
```

## 2. 编写入口类

将代码保存到 `src/main/java/demo/atlantafx/HelloAtlanta.java`：

```java
package demo.atlantafx;

import atlantafx.base.controls.ToggleSwitch;
import atlantafx.base.theme.PrimerLight;
import atlantafx.base.theme.ThemeManager;
import io.github.aevorineon.atlantafxplus.controls.PlusStatisticCard;
import io.github.aevorineon.atlantafxplus.controls.PlusStyles;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class HelloAtlanta extends Application {
    @Override
    public void start(Stage stage) {
        ThemeManager.instance().setTheme(new PrimerLight());

        var counter = new PlusStatisticCard("已处理订单", 0);
        counter.setUnit("单");
        var preview = new ToggleSwitch("显示统计");
        preview.setSelected(true);
        counter.visibleProperty().bind(preview.selectedProperty());
        counter.managedProperty().bind(counter.visibleProperty());

        var increment = new Button("完成一单");
        increment.setOnAction(event -> counter.setValue(counter.getValue() + 1));
        var root = new VBox(12, preview, counter, increment);
        root.setPadding(new Insets(24));
        var scene = new Scene(root, 440, 260);
        PlusStyles.install(scene);
        stage.setTitle("我的 AtlantaFX PLUS 应用");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
```

## 3. 运行并观察

在本练习的目录运行 `mvn compile javafx:run`。点击「完成一单」，统计应递增；关闭「显示统计」会隐藏统计卡并释放原布局空间。重新启动归零是预期行为。

`Application.start` 与按钮处理器都在 JavaFX 应用线程运行。改成读取数据库或网络数据时，把跨 I/O 的任务放到后台，在 JavaFX 线程更新节点，而不是在点击事件中阻塞窗口。

