/* SPDX-License-Identifier: MIT */

package atlantafx.base.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import javafx.application.Platform;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import org.jspecify.annotations.Nullable;

/**
 * A {@code TextFormatter} that can restrict the user input by applying a position-based mask.
 * It works for the editing cases when the input string has a fixed length and each character
 * can be restricted based on its position.<br/><br/>
 *
 * <p><h3>Input Mask</h3>
 * You can specify an input mask either as a string of the predefined characters or as a list of
 * {@link MaskChar}, including your own implementation if you're not satisfied with the default
 * {@link SimpleMaskChar}, e.g. if you want to override the placeholder character.
 * The pre-defined mask characters are:
 * <ul>
 * <li><b>A</b> - ASCII alphabetic character: <code>[a-zA-Z]</code>.</li>
 * <li><b>N</b> - ASCII alphanumeric character: <code>[a-zA-Z0-9]</code>.</li>
 * <li><b>X</b> - any character except spaces.</li>
 * <li><b>H</b> - hexadecimal character: <code>[a-fA-F0-9]</code>.</li>
 * <li><b>D</b> - any digit except zero: <code>[1-9]</code>.</li>
 * <li><b>9</b> - any digit required: <code>[0-9]</code>.</li>
 * <li><b>8..1</b> - any digit from 0 to that number, respectively.</li>
 * <li><b>0</b> - zero only.</li>
 * </ul>
 *
 * <p><h3>行为</h3>
 * Any {@code TextField} with {@code MaskTextFormatter} applied shows a placeholder
 * mask by default. This is basically the input mask with all mask characters replaced
 * with the {@link MaskChar#getPlaceholder()} character.
 *
 * <p>The behavior changes if you set the {@link TextField#promptTextProperty()}.
 * In that case placeholder mask is only displayed when {@code TextField} gets focus and
 * will be hidden after focus lost. So, the placeholder mask is always displayed when focus
 * is set to the {@code TextField}.
 *
 * <p>You can replace the placeholder mask with any sensible default simply by changing initial
 * {@code TextField} text to any string that is valid against the input mask.<br/><br/>
 *
 * <p>The caret will be positioned before the first not fixed character (see {@link MaskChar#isFixed()})
 * starting from the beginning of the input mask.<br/><br/>
 *
 * <p><h3>校验</h3>
 * Validation is out of the {@code MaskTextFormatter} scope. E.g. if one can use {@code "29:59"}
 * to restrict time picker input then {@code "27:30"} would be a valid input, but obviously an
 * invalid time. Moreover, remember that partial input like this {@code "22:_9"} is also possible.
 * Input mask is supposed to assist and guide user input, but can barely cancel the validation
 * completely.
 */
public class MaskTextFormatter extends TextFormatter<String> {

    protected final MaskTextFilter filter;

    protected MaskTextFormatter(MaskTextFilter filter) {
        super(filter);
        this.filter = filter;
    }

    //*************************************************************************
    // 工厂方法 //
    //*************************************************************************

    /**
     * 创建新文本框,并带有提供的字符串输入掩码.
     */
    public static TextField createTextField(String mask) {
        return createTextField(fromString(mask));
    }

    /**
     * 创建新的文本框,并使用所提供的输入掩码.
     */
    public static TextField createTextField(List<MaskChar> mask) {
        final var field = new TextField();
        create(field, mask);
        return field;
    }

    /**
     * 创建新遮罩文本格式, 并使用提供的字符串输入遮罩.
     * 适用于指定的文本框。
     */
    public static MaskTextFormatter create(TextField field, String mask) {
        return create(field, fromString(mask));
    }

    /**
     * 创建新的遮盖文本格式, 并附带所提供的输入遮盖, 以及
     * 适用于指定的文本框.
     */
    public static MaskTextFormatter create(TextField field, List<MaskChar> mask) {
        Objects.requireNonNull(field, "Text field can't be null");

        if (mask.isEmpty()) {
            throw new IllegalArgumentException("Input mask can't be null or empty.");
        }

        final var placeholder = createPlaceholderMask(mask);
        final var filter = new MaskTextFilter(mask);

        field.focusedProperty().addListener((_, _, val) -> {
            var text = field.getText();
            var prompt = field.getPromptText();

            if (val) {
                // 当控件被聚焦且没有文本时, 总是向用户显示输入掩码
                if (text == null || text.isBlank()) {
                    filter.doInternalChange(() -> field.setText(placeholder));

                    final int caretPos = IntStream.range(0, mask.size())
                        .filter(i -> !mask.get(i).isFixed())
                        .findFirst()
                        .orElse(0);

                    Platform.runLater(() -> {
                        field.deselect();
                        field.positionCaret(caretPos);
                    });
                }
            } else {
                // 删除输入掩码,但仅当设置了控制提示文本时
                if (prompt != null && !prompt.isBlank() && Objects.equals(placeholder, text)) {
                    filter.doInternalChange(() -> field.setText(""));
                }
            }
        });

        field.promptTextProperty().addListener((_, _, val) -> {
            if (val == null || val.isBlank()) {
                filter.doInternalChange(() -> field.setText(placeholder));
            } else {
                filter.doInternalChange(() -> field.setText(""));
            }
        });

        var formatter = new MaskTextFormatter(filter);
        field.setTextFormatter(formatter);

        // 默认文本,在/如果设置了即时文本,则会在后更改
        filter.doInternalChange(() -> field.setText(placeholder));

        return formatter;
    }

    //*************************************************************************
    // Helpers                                                               //
    //*************************************************************************

    protected static String createPlaceholderMask(String inputMask) {
        return createPlaceholderMask(fromString(inputMask));
    }

    protected static String createPlaceholderMask(List<MaskChar> mask) {
        return mask.stream()
            .map(mc -> Character.toString(mc.getPlaceholder()))
            .collect(Collectors.joining());
    }

    protected static List<MaskChar> fromString(String inputMask) {
        if (inputMask.trim().isEmpty()) {
            throw new IllegalArgumentException("Input mask can't be null or empty.");
        }

        var mask = new ArrayList<MaskChar>(inputMask.trim().length());

        for (int i = 0; i < inputMask.length(); i++) {
            char curChar = inputMask.charAt(i);
            SimpleMaskChar maskChar = switch (curChar) {
                case MaskChar.INPUT_MASK_LETTER -> new SimpleMaskChar(Character::isLetter);
                case MaskChar.INPUT_MASK_DIGIT_OR_LETTER -> new SimpleMaskChar(Character::isLetterOrDigit);
                case MaskChar.INPUT_MASK_ANY_NON_SPACE -> new SimpleMaskChar(ch -> !Character.isSpaceChar(ch));
                case MaskChar.INPUT_MASK_HEX -> new SimpleMaskChar(ch ->
                    (ch >= 'A' && ch <= 'F') || (ch >= 'a' && ch <= 'f') || Character.isDigit(ch)
                );
                case MaskChar.INPUT_MASK_DIGIT_NON_ZERO -> new SimpleMaskChar(ch -> Character.isDigit(ch) && ch != '0');
                case MaskChar.INPUT_MASK_DIGIT -> new SimpleMaskChar(Character::isDigit);
                case MaskChar.INPUT_MASK_DIGIT_0_TO_8 -> new SimpleMaskChar(ch -> ch >= '0' && ch <= '8');
                case MaskChar.INPUT_MASK_DIGIT_0_TO_7 -> new SimpleMaskChar(ch -> ch >= '0' && ch <= '7');
                case MaskChar.INPUT_MASK_DIGIT_0_TO_6 -> new SimpleMaskChar(ch -> ch >= '0' && ch <= '6');
                case MaskChar.INPUT_MASK_DIGIT_0_TO_5 -> new SimpleMaskChar(ch -> ch >= '0' && ch <= '5');
                case MaskChar.INPUT_MASK_DIGIT_0_TO_4 -> new SimpleMaskChar(ch -> ch >= '0' && ch <= '4');
                case MaskChar.INPUT_MASK_DIGIT_0_TO_3 -> new SimpleMaskChar(ch -> ch >= '0' && ch <= '3');
                case MaskChar.INPUT_MASK_DIGIT_0_TO_2 -> new SimpleMaskChar(ch -> ch >= '0' && ch <= '2');
                case MaskChar.INPUT_MASK_DIGIT_0_TO_1 -> new SimpleMaskChar(ch -> ch >= '0' && ch <= '1');
                case MaskChar.INPUT_MASK_DIGIT_ZERO -> new SimpleMaskChar(ch -> ch == '0');
                default -> SimpleMaskChar.fixed(curChar);

            };

            mask.add(maskChar);
        }

        return Collections.unmodifiableList(mask);
    }

    //*************************************************************************
    // 过滤执行 //
    //*************************************************************************

    protected static class MaskTextFilter implements UnaryOperator<Change> {

        protected final List<MaskChar> mask;
        protected boolean ignoreFilter;

        public MaskTextFilter(List<MaskChar> mask) {
            this.mask = Objects.requireNonNull(mask);
        }

        public boolean isInternalChange() {
            return ignoreFilter;
        }

        public void doInternalChange(Runnable r) {
            try {
                this.ignoreFilter = true;
                r.run();
            } finally {
                this.ignoreFilter = false;
            }
        }

        @Override
        public @Nullable Change apply(Change change) {
            if (!change.isContentChange() || isInternalChange()) {
                return change;
            }

            return correctContentChange(change);
        }

        /**
         * 如果内容变化与口罩相符,则更正并返回.
         * 否则,返回 null 以放弃更改。
         */
        protected @Nullable Change correctContentChange(Change change) {
            String newText = null;

            if (change.isReplaced()) {
                newText = correctReplacedText(change);
            } else if (change.isAdded()) {
                newText = correctAddedText(change);
            } else if (change.isDeleted()) {
                newText = correctDeletedText(change);
            }

            if (newText != null) {
                int start = change.getRangeStart();
                change.setRange(start, Math.min(start + newText.length(), change.getControlText().length()));
                change.setText(newText);
            }

            // 仅根据内容变化调整 caret pos, 因为它允许
            // 选择并复制文字的任意部分,包括固定字符
            adjustCaretPosition(change);

            return newText != null ? change : null;
        }

        /**
         * 校正已替换的文本。对于任何已替换的字符,它检查是否匹配
         * 同一位置的口罩字符,并应用{@link MaskChar#transform(char)}。
         * if true. If not, returns null, thus signifying that added text is not valid.
         */
        protected @Nullable String correctReplacedText(Change change) {
            final int start = change.getRangeStart();
            final int end = change.getRangeEnd();
            final var changedText = change.getText();
            final var newText = new StringBuilder(end - start);

            // 将新文本替换为按照掩码转换的文本
            // 如果新文本与口罩不符, 则退出
            for (int i = start; i - start < changedText.length() && i < end && i < mask.size(); i++) {
                final char ch = changedText.charAt(i - start);
                if (mask.get(i).isAllowed(ch)) {
                    newText.append(mask.get(i).transform(ch));
                } else {
                    return null; // 将所有已替换的文本标为无效
                }
            }

            // 替换基本上是“ 移动 + 添加 ” , 处理当前的情况
            // removed text length is greater than added text length, e.g. select 'abc' and type 'd',
            // 在这种情况下,案文(bc)的其余部分应以占位符取代。
            for (int i = start + changedText.length(); i < end && i < mask.size(); i++) {
                newText.append(mask.get(i).getPlaceholder());
            }

            return newText.toString();
        }

        /**
         * 校正添加的文本。对于任何输入字符,它都会检查是否匹配
         * 同一位置的口罩字符,并应用{@link MaskChar#transform(char)}。
         * if true. If not, returns null, thus signifying that added text is not valid.
         */
        protected @Nullable String correctAddedText(Change change) {
            final int start = change.getRangeStart();
            final var changedText = change.getText();
            final var newText = new StringBuilder(changedText.length());

            for (int i = start; i - start < changedText.length() && i < mask.size(); i++) {
                final char ch = changedText.charAt(i - start);

                if (mask.get(i).isAllowed(ch)) {
                    newText.append(mask.get(i).transform(ch));
                } else {
                    return null; // 将所有添加的文本标为无效
                }
            }

            return newText.toString();
        }

        /**
         * 更正已删除的文字。基本上,将所有已删除的字符替换为
         * placeholders and returns the resulting text which is always not null.
         */
        protected String correctDeletedText(Change change) {
            int start = change.getRangeStart();
            final int end = change.getRangeEnd();
            final var newText = new StringBuilder(end - start);

            // 用占位符替换已删除的文字
            for (int i = start; i < end; i++) {
                newText.append(mask.get(i).getPlaceholder());
            }

            // 处理按下后空格删除修正字符(分隔符)时的情况,
            // 在这种情况下,如果有的话,应删除分隔符面前的字符。
            for (int i = start; i > 0 && mask.get(i).isFixed(); i--, start--) {
                newText.insert(0, mask.get(i - 1).getPlaceholder());
            }

            change.setRange(start, end);

            return newText.toString();
        }

        protected void adjustCaretPosition(Change change) {
            final int oldPos = change.getControlCaretPosition();
            int newPos = Math.min(change.getCaretPosition(), mask.size());

            if (oldPos != newPos) {
                // 不能被放在固定角色面前,
                // 它跳过它到上一个字符或下个字符
                final int sign = newPos > oldPos ? 1 : -1;
                while (newPos > 0 && newPos < mask.size() && mask.get(newPos).isFixed()) {
                    newPos += sign;
                }

                // 防止护身符在固定前缀之前移动,
                while (newPos < mask.size() && mask.get(newPos).isFixed()) {
                    newPos++;
                }
            }

            // 确保小心位置不会超过控制文本长度
            newPos = Math.min(newPos, change.getControlNewText().length());

            if (change.getAnchor() == change.getCaretPosition()) {
                change.setAnchor(newPos);
            }

            change.setCaretPosition(newPos);
        }
    }
}
