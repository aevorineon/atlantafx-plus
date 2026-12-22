package io.github.aevorineon.atlantafxpuls.controls;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.*;
import javafx.beans.value.ChangeListener;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/** 距离绝对截止时间的倒计时；离开窗口后暂停刷新，不改变截止时间。 */
public final class Countdown extends VBox {
    private static final Pattern TOKEN=Pattern.compile("\\[([^]]*)]|DD|HH|mm|ss|SSS");
    private final Clock clock;
    private final Label title=new Label(), digits=new Label();
    private final ObjectProperty<Instant> deadline=new SimpleObjectProperty<>(this,"deadline");
    private final StringProperty format=new SimpleStringProperty(this,"format","HH:mm:ss");
    private final ReadOnlyBooleanWrapper finished=new ReadOnlyBooleanWrapper(this,"finished");
    private final ReadOnlyObjectWrapper<Duration> remaining=new ReadOnlyObjectWrapper<>(this,"remaining",Duration.ZERO);
    private final Timeline timer=new Timeline(new KeyFrame(javafx.util.Duration.millis(50),e->tick()));
    private Window window;
    private Runnable onFinished;
    private Consumer<Duration> onChange;
    private final ChangeListener<Boolean> showingChanged=(o,old,newValue)->sync();
    private final ChangeListener<Window> windowChanged=(o,old,newValue)->watch(newValue);

    public Countdown() { this("",Clock.systemUTC()); }
    public Countdown(String title) { this(title,Clock.systemUTC()); }
    public Countdown(String caption,Clock clock) {
        super(4);
        this.clock=Objects.requireNonNull(clock);
        title.setText(caption);
        title.getStyleClass().add("puls-statistic-title");
        digits.getStyleClass().add("puls-statistic-value");
        getStyleClass().addAll("puls-statistic","puls-countdown");
        getChildren().setAll(title,digits);
        timer.setCycleCount(Timeline.INDEFINITE);
        deadline.addListener((obs,old,value)->{
            finished.set(false);
            sync();
        });
        format.addListener(ignored->tick());
        visibleProperty().addListener(ignored->sync());
        sceneProperty().addListener((o,old,value)->{
            if(old!=null) old.windowProperty().removeListener(windowChanged);
            if(value!=null) value.windowProperty().addListener(windowChanged);
            watch(value==null?null:value.getWindow());
        });
        tick();
    }
    public StringProperty titleProperty() { return title.textProperty(); }
    public String getTitle() { return title.getText(); }
    public void setTitle(String value) { title.setText(value); }
    public ObjectProperty<Instant> deadlineProperty() { return deadline; }
    public Instant getDeadline() { return deadline.get(); }
    public void setDeadline(Instant value) { deadline.set(value); }
    public StringProperty formatProperty() { return format; }
    public String getFormat() { return format.get(); }
    /** 支持 DD、HH、mm、ss、SSS；方括号包住的内容原样显示。 */
    public void setFormat(String value) { format.set(Objects.requireNonNull(value)); }
    public ReadOnlyBooleanProperty finishedProperty() { return finished.getReadOnlyProperty(); }
    public boolean isFinished() { return finished.get(); }
    public ReadOnlyObjectProperty<Duration> remainingProperty() { return remaining.getReadOnlyProperty(); }
    public Duration getRemaining() { return remaining.get(); }
    public String getDisplayText() { return digits.getText(); }
    public void setOnFinished(Runnable callback) { onFinished=callback; }
    public void setOnChange(Consumer<Duration> callback) { onChange=callback; }

    private void watch(Window next) {
        if(window!=null) window.showingProperty().removeListener(showingChanged);
        window=next;
        if(window!=null) window.showingProperty().addListener(showingChanged);
        sync();
    }
    private void sync() {
        timer.stop();
        tick();
        if(getDeadline()!=null&&!isFinished()&&isVisible()&&window!=null&&window.isShowing()) timer.play();
    }
    private void tick() {
        Instant end=getDeadline();
        if (end==null) {
            remaining.set(Duration.ZERO);
            digits.setText("—");
            return;
        }
        var next=Duration.between(clock.instant(),end);
        if (next.isNegative()) next=Duration.ZERO;
        boolean changed=!next.equals(remaining.get());
        remaining.set(next);
        String pattern=Objects.requireNonNullElse(getFormat(),"HH:mm:ss");
        var match=TOKEN.matcher(pattern);
        long secs=next.getSeconds();
        if (!pattern.contains("SSS")&&next.getNano()>0) secs++;
        final long seconds=secs;
        final long millis=next.getNano()/1_000_000;
        boolean hasDays=pattern.contains("DD");
        digits.setText(match.replaceAll(m -> {
            if(m.group(1)!=null) return java.util.regex.Matcher.quoteReplacement(m.group(1));
            return switch(m.group()) {
                case "DD" -> String.format(Locale.ROOT,"%02d",seconds/86400);
                case "HH" -> String.format(Locale.ROOT,"%02d",hasDays?seconds/3600%24:seconds/3600);
                case "mm" -> String.format(Locale.ROOT,"%02d",seconds/60%60);
                case "ss" -> String.format(Locale.ROOT,"%02d",seconds%60);
                default -> String.format(Locale.ROOT,"%03d",millis);
            };
        }));
        if (changed&&onChange!=null) onChange.accept(next);
        if (next.isZero()&&!isFinished()) {
            timer.stop(); finished.set(true);
            if (onFinished!=null) onFinished.run();
        }
    }
}
