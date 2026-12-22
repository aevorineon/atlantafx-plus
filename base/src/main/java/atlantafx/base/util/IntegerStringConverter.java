/* SPDX-License-Identifier: MIT */

package atlantafx.base.util;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;
import org.jspecify.annotations.Nullable;

import static javafx.scene.control.SpinnerValueFactory.IntegerSpinnerValueFactory;

/**
 * Converts text edited by users into {@link Integer} values and vice versa.
 *
 * <p>Formats integer values as plain numeric strings without decimal places
 * (for example, {@code 5} or {@code -42}).
 *
 * <p>You can configure this converter to monitor text input fields in real time.
 * It can reject non-digit characters during typing, restrict committed values
 * to a specific integer range, or reset the field when parsing fails.
 *
 * <p><b>Restricting input in a TextField with a range</b>
 * <pre>{@code
 * // rejects invalid non-digit characters during typing and
 * // clamps the entered value to [1, 100] when the user presses ENTER
 * var countField = new TextField("10");
 * var converter = new IntegerStringConverter(countField, 1, 100);
 *
 * // bind text field changes directly to a model property
 * var formatter = new TextFormatter<Integer>(converter, 10);
 * countField.setTextFormatter(formatter);
 * }</pre>
 *
 * <p><b>Configuring a Spinner component</b>
 * <pre>{@code
 * var factory = new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 100, 50, 1);
 *
 * Spinner<Integer> quantitySpinner = new Spinner<>(factory);
 * quantitySpinner.setEditable(true);
 *
 * // automatically wires converter to spinner editor
 * IntegerStringConverter.createFor(quantitySpinner);
 * }</pre>
 */
public class IntegerStringConverter extends StringConverter<Integer> {

    private @Nullable Runnable resetHandler;

    /**
     * 创建 {@code IntegerStringConverter}不重设动作。
     *
     * <p> 忽略 {@link NumberFormatException}直到您设置了重置回调
     * using {@link #onReset(Runnable)}.
     */
    public IntegerStringConverter() {
        // 默认构造方法
    }

    /**
     * 创建 {@code IntegerStringConverter} ,并重设编辑器回调.
     *
     * @param resetHandler 当输入解析失败时运行的动作;
     *                     通过 {@code null} 清除任何已存在的动作
     */
    public IntegerStringConverter(Runnable resetHandler) {
        this.resetHandler = resetHandler;
    }

    /**
     * 创建一个 {@code IntegerStringConverter} 来监视文本框。
     *
     * <p>在用户键入时将非整数字符排出。当用户执行时
     * the text, this converter restricts the value to the range between {@code min}
     * and {@code max} (inclusive). If the committed text is invalid, it resets
     * 在有效区域内,文本框的值最接近于零。
     *
     * @param input 提供用户输入的文本框
     * @param min   允许的最低值
     * @param max   最高允许值(包括)
     */
    public IntegerStringConverter(TextField input, int min, int max) {
        int resetValue = Math.min(Math.max(0, min), max);
        resetHandler = () -> input.setText(Integer.toString(resetValue));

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
                Integer.parseInt(val);
            } catch (NumberFormatException e) {
                Platform.runLater(() -> input.setText(old));
            }
        });

        // 验证承诺的投入并限制在法律范围
        EventHandler<ActionEvent> oldHandler = input.getOnAction();
        input.setOnAction(t -> {
            int value = fromString(input.getText());

            int restricted = Math.min(Math.max(value, min), max);
            if (value != restricted) {
                input.setText(Integer.toString(restricted));
            }

            if (oldHandler != null) {
                oldHandler.handle(t);
            }
        });
    }

    /**
     * 为指定的旋转器创建 {@code IntegerStringConverter}.
     *
     * @param spinner 目标自旋组件
     * @return 为自旋器配置了新转换器
     */
    public static IntegerStringConverter createFor(Spinner<Integer> spinner) {
        IntegerSpinnerValueFactory factory = (IntegerSpinnerValueFactory) spinner.getValueFactory();
        IntegerStringConverter converter = new IntegerStringConverter(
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
     * 将文本字符串转换为整数。
     *
     * <p> 返回 {@code 0},如果输入字符串是
     * {@code null},为空,或包含无效的数字格式.
     *
     * @param s 要转换的字符串
     * @return 解析的整数值,或如果转换失败的 {@code 0}
     */
    @Override
    public Integer fromString(@Nullable String s) {
        if (s == null || s.isEmpty()) {
            if (resetHandler != null) {
                resetHandler.run();
            }
            return 0;
        }

        try {
            return Integer.valueOf(s);
        } catch (NumberFormatException e) {
            if (resetHandler != null) {
                resetHandler.run();
            }
            return 0;
        }
    }

    /**
     * 将整数转换为文本表达式。
     *
     * <p>Returns {@code "0"} if the value is {@code null}.
     *
     * @param value 要转换的整数值
     * @return 格式化的字符串
     */
    @Override
    public String toString(@Nullable Integer value) {
        if (value == null) {
            return "0";
        }
        return Integer.toString(value);
    }
}