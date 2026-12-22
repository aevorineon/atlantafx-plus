/* SPDX-License-Identifier: MIT */

package atlantafx.base.util;

import java.util.function.UnaryOperator;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.TextFormatter;
import javafx.util.StringConverter;
import org.jspecify.annotations.Nullable;

/**
 * {@link PasswordField} 类的替代品.
 * 或基于布尔属性的解密文本框内容。
 */
public class PasswordTextFormatter extends TextFormatter<String> {

    public static final char BULLET = '✱'; // U+2731,重星号

    protected PasswordTextFormatter(StringConverter<String> valueConverter,
                                    UnaryOperator<Change> filter,
                                    TextField field,
                                    char bullet) {
        //noinspection DataFlowIssue (TextFormatter accepts null as default value)
        super(valueConverter, null, filter);

        NullSafety.assertNonNull(valueConverter, "StringConverter");
        NullSafety.assertNonNull(filter, "UnaryOperator");
        NullSafety.assertNonNull(field, "TextField");

        PasswordFilter passwordFilter = (PasswordFilter) getFilter();
        passwordFilter.setBullet(bullet);
        passwordFilter.setInitialText(field.getText());

        revealPasswordProperty().addListener((_, _, val) -> {
            if (val == null) {
                return;
            }

            // 强制文本框更新,因为转换器默认只用于焦点事件.
            // 另外,首先重设护身符,因为否则它的位置将是不正确的,因为
            // #javafx-bug (https://bugs.openjdk.org/browse/JDK-8248914).
            field.positionCaret(0);
            field.commitValue();
        });

        // 现场显示时强制文本框更新
        Platform.runLater(field::commitValue);
    }

    /**
     * 总是返回未显示的密码文本, 不论是否
     * {@link #revealPasswordProperty} 状态.
     */
    public ReadOnlyStringProperty passwordProperty() {
        return ((PasswordFilter) getFilter()).password.getReadOnlyProperty();
    }

    /**
     * See {@link #passwordProperty()}.
     */
    public String getPassword() {
        return passwordProperty().get();
    }

    /**
     * Specifies whether the unmasked password text is revealed or not.
     */
    public BooleanProperty revealPasswordProperty() {
        return ((PasswordFilter) getFilter()).revealPassword;
    }

    /**
     * See {@link #revealPasswordProperty}.
     */
    public boolean getRevealPassword() {
        return revealPasswordProperty().get();
    }

    /**
     * See {@link #revealPasswordProperty}.
     */
    public void setRevealPassword(boolean reveal) {
        revealPasswordProperty().set(reveal);
    }

    /**
     * 创建新密码文本, 并带有提供的口罩字符.
     * 适用于指定的文本框。
     */
    public static PasswordTextFormatter create(TextField field, char bullet) {
        var filter = new PasswordFilter();
        var converter = new PasswordStringConverter(filter);

        var formatter = new PasswordTextFormatter(converter, filter, field, bullet);
        field.setTextFormatter(formatter);

        return formatter;
    }

    /**
     * 创建一个带有默认口罩字符的新密码文本格式,并
     * 适用于指定的文本框.
     */
    public static PasswordTextFormatter create(TextField textField) {
        return create(textField, BULLET);
    }

    //*************************************************************************

    protected static class PasswordStringConverter extends StringConverter<String> {

        protected final PasswordFilter filter;

        public PasswordStringConverter(PasswordFilter filter) {
            this.filter = filter;
        }

        @Override
        public String toString(String s) {
            return getPassword();
        }

        @Override
        public String fromString(String s) {
            return getPassword();
        }

        protected String getPassword() {
            var password = filter.password.get();
            return filter.revealPassword.get() ? password : filter.maskText(password.length());
        }
    }

    protected static class PasswordFilter implements UnaryOperator<Change> {

        protected final ReadOnlyStringWrapper password = new ReadOnlyStringWrapper("");
        protected final BooleanProperty revealPassword = new SimpleBooleanProperty(false);
        protected final StringBuilder sb = new StringBuilder();
        protected char bullet = PasswordTextFormatter.BULLET;

        @Override
        public TextFormatter.Change apply(TextFormatter.Change change) {
            if (change.isReplaced()) {
                sb.replace(change.getRangeStart(), change.getRangeEnd(), change.getText());
            } else if (change.isDeleted()) {
                sb.delete(change.getRangeStart(), change.getRangeEnd());
            } else if (change.isAdded()) {
                if (change.getRangeStart() == sb.length()) {
                    sb.append(change.getText());
                } else {
                    sb.insert(change.getRangeStart(), change.getText());
                }
            }

            // 遮盖新文本,因此不会出现在用户输入中
            if (change.getText() != null && !change.getText().isEmpty() && !revealPassword.get()) {
                change.setText(maskText(change.getText().length()));
            }

            password.set(sb.toString());

            return change;
        }

        protected void setBullet(char bullet) {
            this.bullet = bullet;
        }

        protected String maskText(int length) {
            return String.valueOf(bullet).repeat(length);
        }

        protected void setInitialText(@Nullable String text) {
            if (text != null && !text.isEmpty()) {
                sb.append(text);
                password.set(sb.toString());
            }
        }
    }
}
