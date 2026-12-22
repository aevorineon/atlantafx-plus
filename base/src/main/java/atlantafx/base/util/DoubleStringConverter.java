/* SPDX-License-Identifier: MIT */

package atlantafx.base.util;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;
import org.jspecify.annotations.Nullable;

import java.text.DecimalFormat;

import static javafx.scene.control.SpinnerValueFactory.DoubleSpinnerValueFactory;

/**
 * Converts text edited by users into {@link Double} values and vice versa.
 *
 * <p>Formats numbers with up to two decimal places, omitting the decimal point
 * and fractional zero if the value is a whole number (for example, {@code 5}
 * or {@code 3.14}).
 *
 * <p>You can configure this converter to monitor text input fields in real time.
 * It can reject invalid characters during typing, restrict committed values
 * to a specific numeric range, or reset the field when parsing fails.
 *
 * <p><b>Restricting input in a TextField with a range</b>
 * <pre>{@code
 * // rejects invalid letters during typing and
 * // clamps the entered value to [0.0, 1.0] when the user presses ENTER
 * var opacityField = new TextField("1.0");
 * var converter = new DoubleStringConverter(opacityField, 0.0, 1.0);
 *
 * // bind text field changes directly to a model property
 * var formatter = new TextFormatter<Double>(converter, 1.0);
 * opacityField.setTextFormatter(formatter);
 * }</pre>
 *
 * <p><b>Configuring a Spinner component</b>
 * <pre>{@code
 * var factory = new SpinnerValueFactory.DoubleSpinnerValueFactory(0.0, 100.0, 50.0, 0.5);
 *
 * var percentSpinner = new Spinner<Double>(factory);
 * percentSpinner.setEditable(true);
 *
 * // automatically wires converter to spinner editor
 * DoubleStringConverter.createFor(percentSpinner);
 * }</pre>
 */
public class DoubleStringConverter extends StringConverter<Double> {

    private final DecimalFormat decimalFormat = new DecimalFormat("0.##");
    private @Nullable Runnable resetHandler;

    /**
     * 创建 {@code DoubleStringConverter}不重设动作。
     *
     * <p> 忽略 {@link NumberFormatException}直到您设置了重置回调
     * using {@link #onReset(Runnable)}.
     */
    public DoubleStringConverter() {
        // 默认构造方法
    }

    /**
     * 创建 {@code DoubleStringConverter} ,并重设编辑器回调.
     *
     * @param resetHandler 当输入解析失败时运行的动作;
     *                     通过 {@code null} 清除任何已存在的动作
     */
    public DoubleStringConverter(Runnable resetHandler) {
        this.resetHandler = resetHandler;
    }

    /**
     * 创建一个 {@code DoubleStringConverter} 来监视文本框。
     *
     * <p>Filters out invalid characters while the user types. When the user commits
     * the text, this converter restricts the value to the range between {@code min}
     * and {@code max} (inclusive). If the committed text is invalid, it resets
     * 在有效区域内,文本框的值最接近于零。
     *
     * @param input 提供用户输入的文本框
     * @param min   允许的最低值
     * @param max   最高允许值(包括)
     */
    public DoubleStringConverter(TextField input, double min, double max) {
        double resetValue = Math.min(Math.max(0, min), max);
        resetHandler = () -> input.setText(decimalFormat.format(resetValue));

        input.textProperty().addListener((_, old, val) -> {
            if (val == null || val.isEmpty()) {
                return;
            }

            // 负值允许的减值
            if (min < 0 && val.endsWith("-")) {
                if (val.length() > 1) {
                    Platform.runLater(() -> input.setText("-"));
                }
                return;
            }

            // 如果新值无法解析, 则返回到旧值
            try {
                Double.parseDouble(val);
            } catch (NumberFormatException e) {
                Platform.runLater(() -> input.setText(old));
            }
        });

        // 验证承诺的投入并限制在法律范围
        EventHandler<ActionEvent> oldHandler = input.getOnAction();
        input.setOnAction(t -> {
            double value = fromString(input.getText());

            double restricted = Math.min(Math.max(value, min), max);
            if (value != restricted) {
                input.setText(decimalFormat.format(restricted));
            }

            if (oldHandler != null) {
                oldHandler.handle(t);
            }
        });
    }

    /**
     * 为指定的旋转器创建 {@code DoubleStringConverter}.
     *
     * @param spinner 目标自旋组件
     * @return 为自旋器配置了新转换器
     */
    public static DoubleStringConverter createFor(Spinner<Double> spinner) {
        DoubleSpinnerValueFactory factory = (DoubleSpinnerValueFactory) spinner.getValueFactory();
        DoubleStringConverter converter = new DoubleStringConverter(
            spinner.getEditor(), factory.getMin(), factory.getMax()
        );
        factory.setConverter(converter);

        return converter;
    }

    /**
     * 设置输入解析失败时要运行的动作.
     *
     * <p> 设置自定义处理器替换任何自动重置行为
     * 为文本框或自旋器配置。
     *
     * @param handler the action to execute on {@link NumberFormatException}
     */
    public void onReset(Runnable handler) {
        this.resetHandler = handler;
    }

    /**
     * 将文本字符串转换为双值。
     *
     * <p> 返回 {@code 0.0},如果输入字符串是
     * {@code null},为空,或包含无效的数字格式.
     *
     * @param s 要转换的字符串
     * @return 如果转换失败,则解析出双值,或 {@code 0.0}
     */
    @Override
    public Double fromString(@Nullable String s) {
        if (s == null || s.isEmpty()) {
            if (resetHandler != null) {
                resetHandler.run();
            }
            return 0.0;
        }

        try {
            return Double.valueOf(s);
        } catch (NumberFormatException e) {
            if (resetHandler != null) {
                resetHandler.run();
            }
            return 0.0;
        }
    }

    /**
     * 将双值转换为文本表达式。
     *
     * <p> 格式数字可达小数点后两个位数,省去后缀为"零".
     * Returns {@code "0"} if the value is {@code null}.
     *
     * @param value 转换的双值
     * @return 格式化的字符串
     */
    @Override
    public String toString(@Nullable Double value) {
        if (value == null) {
            return "0";
        }
        return decimalFormat.format(value);
    }
}
