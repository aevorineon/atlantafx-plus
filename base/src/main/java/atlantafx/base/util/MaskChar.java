/* SPDX-License-Identifier: MIT */

package atlantafx.base.util;

/**
 * Provides basic API for defining an input mask.
 */
public interface MaskChar {

    char UNDERSCORE = '_';

    char INPUT_MASK_LETTER = 'A';
    char INPUT_MASK_DIGIT_OR_LETTER = 'N';
    char INPUT_MASK_ANY_NON_SPACE = 'X';
    char INPUT_MASK_HEX = 'H';
    char INPUT_MASK_DIGIT_NON_ZERO = 'D';
    char INPUT_MASK_DIGIT = '9';
    char INPUT_MASK_DIGIT_0_TO_8 = '8';
    char INPUT_MASK_DIGIT_0_TO_7 = '7';
    char INPUT_MASK_DIGIT_0_TO_6 = '6';
    char INPUT_MASK_DIGIT_0_TO_5 = '5';
    char INPUT_MASK_DIGIT_0_TO_4 = '4';
    char INPUT_MASK_DIGIT_0_TO_3 = '3';
    char INPUT_MASK_DIGIT_0_TO_2 = '2';
    char INPUT_MASK_DIGIT_0_TO_1 = '1';
    char INPUT_MASK_DIGIT_ZERO = '0';

    /**
     * 如果允许字符,则返回"true",否则返回"false".
     */
    boolean isAllowed(char ch);

    /**
     * 在设置前转换用户输入字符.
     */
    char transform(char ch);

    /**
     * 返回口罩字符的占位符.
     */
    char getPlaceholder();

    /**
     * 返回字符是固定的(前缀、后缀还是分隔符).
     */
    boolean isFixed();
}
