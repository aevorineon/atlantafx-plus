package atlantafx.base.util;

import javafx.beans.InvalidationListener;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.scene.paint.Color;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;

/**
 * 代表一种(可选择的)可观察到的颜色。
 *
 * ]<p> 底色执行既可变又可观测,用于减少
 *。它作为64位的组合整数在内部存储,提供
 * 16 bits for each RGBA color channel, which is more than enough for the majority of operations.
 * 观察是一种选择;不使用它不费一分钱。
 *
 * <p>对于不可变色数据持有者来说,可以选择以下任何一种模型: 1.
 * {@link RGB}, {@link HSB}, {@link HSL}. 相色模型之间的转换需要一定的精度,因为
 * 浮点操作,但除非连续做上百次,否则可忽略不计.
 *
 * <p>这一类(和混凝土模型)还提供各种颜色格式和
 * 转换选项。
 */
public class Colour implements ObservableValue<Colour> {

    protected static final char[] HEX_DIGITS = "0123456789ABCDEF".toCharArray();

    protected static final int PARSE_COMPONENT = 0;
    protected static final int PARSE_PERCENT = 1;
    protected static final int PARSE_ANGLE = 2;
    protected static final int PARSE_ALPHA = 3;

    // 十六位颜色通道的最大值。
    protected static final long MAX_16BIT_L = 65535L;
    protected static final double MAX_16BIT_D = 65535.0;

    // 内部颜色表示( 0xRRRRGGGGGBBBBAAA 格式,每个通道有 16 位)
    protected long rgba;

    // observable
    private @Nullable Colour oldState = null;
    private @Nullable List<InvalidationListener> invalidationListeners = null;
    private @Nullable List<ChangeListener<? super Colour>> changeListeners = null;

    /**
     * 使用已打包的原始值创建颜色.
     *
     * @param rgba 包含 RGBA 通道的64 位整数
     */
    public Colour(long rgba) {
        this.rgba = rgba;
    }

    /**
     * 使用浮动点组件创建颜色.
     *
     * @param red     从 0.0 到 1.0 的红色通道值
     * @param green   从 0.0 到 1.0 的绿色通道值
     * @param blue    从 0.0 到 1.0 的蓝色通道值
     * @param opacity 从 0.0 到 1.0 的不透明度
     */
    public Colour(double red, double green, double blue, double opacity) {
        this.rgba = pack16(red, green, blue, opacity);
    }

    /**
     * 使用整数组件创建颜色.
     *
     * @param red   从 0 到 255 的红色通道值
     * @param green 从 0 到 255 的绿色通道值
     * @param blue  从 0 到 255 的蓝色通道值
     * @param alpha α值从 0到 255
     */
    public Colour(int red, int green, int blue, int alpha) {
        this.rgba = pack16(red, green, blue, alpha);
    }

    @Override
    public boolean equals(Object other) {
        if (other == this) {
            return true;
        }
        if (!(other instanceof Colour c)) {
            return false;
        }
        return this.rgba == c.rgba;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(rgba);
    }

    @Override
    public String toString() {
        return toHex(true);
    }

    /**
     * 创建此颜色的复制本.
     */
    public Colour copy() {
        return new Colour(rgba);
    }

    //region ACCESSORS
    //*************************************************************************

    /**
     * 返回红色频道值.
     *
     * @return 由 0.0 至 1.0 的红色组件
     */
    public double getRed() {
        return ((rgba >>> 48) & 0xFFFFL) / MAX_16BIT_D;
    }

    /**
     * 以整数返回红色通道值.
     *
     * @return 红色组件从 0到 255
     */
    public int getRedInt() {
        return (int) Math.round(((rgba >>> 48) & 0xFFFFL) * 255.0 / MAX_16BIT_D);
    }

    /**
     * 设置红色频道值.
     *
     * @param red 由 0.0 至 1.0 的红色组件
     */
    public void setRed(double red) {
        long next = (rgba & 0x0000FFFFFFFFFFFFL) | (packDouble("Red", red) << 48);
        if (rgba != next) {
            long prev = rgba;
            rgba = next;
            fireValueChanged(prev);
        }
    }

    /**
     * 使用整数设置红色通道值.
     *
     * @param red 红色组件从 0到 255
     */
    public void setRedInt(int red) {
        long next = (rgba & 0x0000FFFFFFFFFFFFL) | (packInt("Red", red) << 48);
        if (rgba != next) {
            long prev = rgba;
            rgba = next;
            fireValueChanged(prev);
        }
    }

    /**
     * 返回绿色通道值.
     *
     * @return 绿色组件从 0.0到 1.0
     */
    public double getGreen() {
        return ((rgba >>> 32) & 0xFFFFL) / MAX_16BIT_D;
    }

    /**
     * 返回一个整数的绿色通道值.
     *
     * @return 绿色组件从 0到 255
     */
    public int getGreenInt() {
        return (int) Math.round(((rgba >>> 32) & 0xFFFFL) * 255.0 / MAX_16BIT_D);
    }

    /**
     * 设置绿色通道值.
     *
     * @param green 绿色组件从 0.0到 1.0
     */
    public void setGreen(double green) {
        long next = (rgba & 0xFFFF0000FFFFFFFFL) | (packDouble("Green", green) << 32);
        if (rgba != next) {
            long prev = rgba;
            rgba = next;
            fireValueChanged(prev);
        }
    }

    /**
     * 使用整数设置绿色通道值.
     *
     * @param green 绿色组件从 0到 255
     */
    public void setGreenInt(int green) {
        long next = (rgba & 0xFFFF0000FFFFFFFFL) | (packInt("Green", green) << 32);
        if (rgba != next) {
            long prev = rgba;
            rgba = next;
            fireValueChanged(prev);
        }
    }

    /**
     * 返回蓝色频道值.
     *
     * @return 蓝色组件从 0.0到 1.0
     */
    public double getBlue() {
        return ((rgba >>> 16) & 0xFFFFL) / MAX_16BIT_D;
    }

    /**
     * 以整数返回蓝色通道值.
     *
     * @return 蓝色组件从 0到 255
     */
    public int getBlueInt() {
        return (int) Math.round(((rgba >>> 16) & 0xFFFFL) * 255.0 / MAX_16BIT_D);
    }

    /**
     * 设置蓝色频道值.
     *
     * @param blue 蓝色组件从 0.0到 1.0
     */
    public void setBlue(double blue) {
        long next = (rgba & 0xFFFFFFFF0000FFFFL) | (packDouble("Blue", blue) << 16);
        if (rgba != next) {
            long prev = rgba;
            rgba = next;
            fireValueChanged(prev);
        }
    }

    /**
     * 使用整数设置蓝色通道值.
     *
     * @param blue 蓝色组件从 0到 255
     */
    public void setBlueInt(int blue) {
        long next = (rgba & 0xFFFFFFFF0000FFFFL) | (packInt("Blue", blue) << 16);
        if (rgba != next) {
            long prev = rgba;
            rgba = next;
            fireValueChanged(prev);
        }
    }

    /**
     * 以整数返回α值.
     *
     * @return α元件从0到255
     */
    public int getAlpha() {
        return (int) Math.round((rgba & 0xFFFFL) * 255.0 / MAX_16BIT_D);
    }

    /**
     * 使用整数设置α值.
     *
     * @param alpha α元件从0到255
     */
    public void setAlpha(int alpha) {
        long next = (rgba & 0xFFFFFFFFFFFF0000L) | packInt("Alpha", alpha);
        if (rgba != next) {
            long prev = rgba;
            rgba = next;
            fireValueChanged(prev);
        }
    }

    /**
     * 返回不透明值.
     *
     * @return 不透明组件从0.0到1.0
     */
    public double getOpacity() {
        return (rgba & 0xFFFFL) / MAX_16BIT_D;
    }

    /**
     * 设置不透明值.
     *
     * @param opacity 不透明组件从0.0到1.0
     */
    public void setOpacity(double opacity) {
        long next = (rgba & 0xFFFFFFFFFFFF0000L) | packDouble("Opacity", opacity);
        if (rgba != next) {
            long prev = rgba;
            rgba = next;
            fireValueChanged(prev);
        }
    }

    /**
     * 使用浮动点值设置颜色组件.
     * 负值保存当前频道状态。
     *
     * @param red   由 0.0到 1.0 的红色组件, 或 负以忽略
     * @param green 由 0.0到 1.0 的绿色组件,或 负以忽略
     * @param blue  由 0.0到 1.0 的蓝色组件,或 负以忽略
     */
    public void setRGB(double red, double green, double blue) {
        long r = (red < 0.0) ? ((rgba >>> 48) & 0xFFFFL) : packDouble("Red", red);
        long g = (green < 0.0) ? ((rgba >>> 32) & 0xFFFFL) : packDouble("Green", green);
        long b = (blue < 0.0) ? ((rgba >>> 16) & 0xFFFFL) : packDouble("Blue", blue);
        long a = rgba & 0xFFFFL;

        long next = pack16(r, g, b, a);
        if (rgba != next) {
            long prev = rgba;
            rgba = next;
            fireValueChanged(prev);
        }
    }

    /**
     * 使用整数设置颜色组件.
     * 负值保存当前频道状态。
     *
     * @param red   红色组件从 0到 255, 或 负以忽略
     * @param green 绿色组件从 0 至 255, 或忽略负数
     * @param blue  蓝色组件从 0到 255, 或负以忽略
     */
    public void setRGB(int red, int green, int blue) {
        long r = (red < 0) ? ((rgba >>> 48) & 0xFFFFL) : packInt("Red", red);
        long g = (green < 0) ? ((rgba >>> 32) & 0xFFFFL) : packInt("Green", green);
        long b = (blue < 0) ? ((rgba >>> 16) & 0xFFFFL) : packInt("Blue", blue);
        long a = rgba & 0xFFFFL;

        long next = pack16(r, g, b, a);
        if (rgba != next) {
            long prev = rgba;
            rgba = next;
            fireValueChanged(prev);
        }
    }

    /**
     * 使用浮动点值设置颜色组件.
     */
    public void setRGB(RGB rgb) {
        long next = pack16(rgb.red(), rgb.green(), rgb.blue(), rgb.opacity());
        if (rgba != next) {
            long prev = rgba;
            rgba = next;
            fireValueChanged(prev);
        }
    }
    //endregion

    //region UTILS

    /**
     * 检查此颜色是否完全不透明.
     *
     * @return {@code true}如果不透明已完全设定,否则{@code false}
     */
    public boolean isOpaque() {
        return (rgba & 0xFFFFL) >= MAX_16BIT_L;
    }

    /**
     * 检查此颜色是否具有任何程度的透明度.
     *
     * @return {@code true}如果不透明程度低于完全不透明,否则{@code false}
     */
    public boolean isTranslucent() {
        return (rgba & 0xFFFFL) < MAX_16BIT_L;
    }

    /**
     * 检查此颜色是否完全透明.
     *
     * @return {@code true}如果不透明为零,否则{@code false}
     */
    public boolean isTransparent() {
        return (rgba & 0xFFFFL) == 0L;
    }

    /**
     * 测量相对颜色的亮度
     * <a href="https://www.w3.org/TR/WCAG20-TECHS/G18.html">W3C</a>.
     *
     * <p>注意:{@link HSB#brightness()}与发光不同.
     *
     * @return 相对亮度值从0.0(最暗黑)到1.0(最浅白)
     */
    public double getLuminance() {
        double r = convertChannelToLinear(getRed());
        double g = convertChannelToLinear(getGreen());
        double b = convertChannelToLinear(getBlue());

        return (0.2126 * r) + (0.7152 * g) + (0.0722 * b);
    }

    /**
     * Calculates the WCAG contrast ratio between this color and another color.
     *
     * @param other 用于比较其他颜色
     * @return [1.0, 21.0] 范围内的对比度
     */
    public double getContrastRatioTo(Colour other) {
        return ContrastLevel.getContrastRatio(this, other);
    }
    //endregion

    //region FACTORIES
    //*************************************************************************

    /** See {@link #of(String, double)}. */
    public static Colour of(String color) {
        return of(color, 1.0);
    }

    /**
     * 通过解析字符串规格来创建颜色。
     * 支持的格式包括x, RGB, 和 HSL 字符串.
     *
     * @param color   颜色的文本表达式
     * @param opacity 不透明缩放因子从0.0到1.0
     * @throws IllegalArgumentException 如果文本格式无效
     */
    public static Colour of(String color, double opacity) {
        if (color.isEmpty()) {
            throw new IllegalArgumentException("Color string cannot be empty.");
        }

        color = color.toLowerCase(Locale.ROOT);

        if (color.startsWith("#")) {
            color = color.substring(1);
        } else if (color.startsWith("0x")) {
            color = color.substring(2);
        } else if (color.startsWith("rgb")) {
            if (color.startsWith("(", 3)) {
                return parseRGB(color, 4, false, opacity);
            } else if (color.startsWith("a(", 3)) {
                return parseRGB(color, 5, true, opacity);
            }
        } else if (color.startsWith("hsl")) {
            if (color.startsWith("(", 3)) {
                return parseHSB(color, 4, false, opacity);
            } else if (color.startsWith("a(", 3)) {
                return parseHSB(color, 5, true, opacity);
            }
        }

        int len = color.length();
        try {
            int r, g, b, a;
            if (len == 3) {
                r = Integer.parseInt(color.substring(0, 1), 16);
                g = Integer.parseInt(color.substring(1, 2), 16);
                b = Integer.parseInt(color.substring(2, 3), 16);
                return Colour.rgb(r / 15.0, g / 15.0, b / 15.0, opacity);
            } else if (len == 4) {
                r = Integer.parseInt(color.substring(0, 1), 16);
                g = Integer.parseInt(color.substring(1, 2), 16);
                b = Integer.parseInt(color.substring(2, 3), 16);
                a = Integer.parseInt(color.substring(3, 4), 16);
                return Colour.rgb(r / 15.0, g / 15.0, b / 15.0, opacity * a / 15.0);
            } else if (len == 6) {
                r = Integer.parseInt(color.substring(0, 2), 16);
                g = Integer.parseInt(color.substring(2, 4), 16);
                b = Integer.parseInt(color.substring(4, 6), 16);
                return Colour.rgb(r, g, b, opacity);
            } else if (len == 8) {
                r = Integer.parseInt(color.substring(0, 2), 16);
                g = Integer.parseInt(color.substring(2, 4), 16);
                b = Integer.parseInt(color.substring(4, 6), 16);
                a = Integer.parseInt(color.substring(6, 8), 16);
                return Colour.rgb(r, g, b, opacity * a / 255.0);
            }
        } catch (NumberFormatException _) {
            // ignored
        }

        throw new IllegalArgumentException("Invalid color specification");
    }

    /** See {@link #of(String, double)}. */
    public static Colour of(String color, int alpha) {
        return of(color, checkInt("Alpha", alpha) / 255.0);
    }

    /** See {@link #rgb(double, double, double, double)}. */
    public static Colour rgb(double red, double green, double blue) {
        return rgb(red, green, blue, 1.0);
    }

    /**
     * 使用 RGB 组件创建颜色.
     *
     * @param red     从 0.0 到 1.0 的红色通道值
     * @param green   从 0.0 到 1.0 的绿色通道值
     * @param blue    从 0.0 到 1.0 的蓝色通道值
     * @param opacity 从 0.0 到 1.0 的不透明度
     */
    public static Colour rgb(double red, double green, double blue, double opacity) {
        return new Colour(red, green, blue, opacity);
    }

    /** See {@link #rgb(int, int, int, int)}. */
    public static Colour rgb(int red, int green, int blue) {
        return rgb(red, green, blue, 1.0);
    }

    /**
     * 使用整数 RGB 组件创建颜色.
     *
     * @param red   从 0 到 255 的红色通道值
     * @param green 从 0 到 255 的绿色通道值
     * @param blue  从 0 到 255 的蓝色通道值
     * @param alpha α值从 0到 255
     */
    public static Colour rgb(int red, int green, int blue, int alpha) {
        return new Colour(red, green, blue, alpha);
    }

    /** See {@link #rgb(double, double, double, double)}. */
    public static Colour rgb(int red, int green, int blue, double opacity) {
        return new Colour(
            checkInt("Red", red) / 255.0,
            checkInt("Green", green) / 255.0,
            checkInt("Blue", blue) / 255.0,
            opacity
        );
    }

    /** See {@link #rgb(double, double, double, double)}. */
    public static Colour rgb(RGB rgb) {
        return new Colour(rgb.red(), rgb.green(), rgb.blue(), rgb.opacity());
    }

    /** See {@link #hsb(double, double, double, double)}. */
    public static Colour hsb(double hue, double saturation, double brightness) {
        return hsb(hue, saturation, brightness, 1.0);
    }

    /**
     * 使用 HSB 值创建颜色.
     *
     * @param hue        角度从 0.0到 360.0
     * @param saturation 从 0.0 到 1.0 的饱和度
     * @param brightness 从 0.0 到 1.0 的亮度
     * @param opacity    从 0.0 到 1.0 的不透明度
     */
    public static Colour hsb(double hue, double saturation, double brightness, double opacity) {
        return new HSB(hue, saturation, brightness, opacity).toColour();
    }

    /** See {@link #hsb(double, double, double, double)}. */
    public static Colour hsb(HSB hsb) {
        return hsb(hsb.hue(), hsb.saturation(), hsb.brightness(), hsb.opacity());
    }

    /** See {@link #hsl(double, double, double, double)}. */
    public static Colour hsl(double hue, double saturation, double lightness) {
        return hsl(hue, saturation, lightness, 1.0);
    }

    /**
     * 使用 HSL 值创建颜色.
     *
     * @param hue        角度从 0.0到 360.0
     * @param saturation 从 0.0 到 1.0 的饱和度
     * @param lightness  从 0.0 到 1.0 的明度
     * @param opacity    从 0.0 到 1.0 的不透明度
     */
    public static Colour hsl(double hue, double saturation, double lightness, double opacity) {
        return new HSL(hue, saturation, lightness, opacity).toColour();
    }

    /** See {@link #hsl(double, double, double, double)}. */
    public static Colour hsl(HSL hsl) {
        return hsl(hsl.hue(), hsl.saturation(), hsl.lightness(), hsl.opacity());
    }

    /**
     * Creates a color instance from a JavaFX {@link Color} object.
     *
     * @param color 原 JavaFX 颜色对象
     */
    public static Colour color(Color color) {
        return new Colour(color.getRed(), color.getGreen(), color.getBlue(), color.getOpacity());
    }
    //endregion

    //region MANIPULATIONS
    //*************************************************************************

    /**
     * 应用缩放因子创建此颜色的修改后的副本.
     *
     * @param hueShift         要添加到当前色调的度
     * @param saturationFactor 当前饱和度的乘数
     * @param brightnessFactor 当前亮度的乘数
     * @param opacityFactor    当前不透明度的乘数
     */
    public Colour derive(double hueShift, double saturationFactor,
                         double brightnessFactor, double opacityFactor) {
        HSB hsb = HSB.fromRGB(getRed(), getGreen(), getBlue());

        double b = hsb.brightness();
        if (b == 0 && brightnessFactor > 1.0) {
            b = 0.05;
        }

        double h = (((hsb.hue() + hueShift) % 360.0) + 360.0) % 360.0;
        double s = Math.clamp(hsb.saturation() * saturationFactor, 0.0, 1.0);
        b = Math.clamp(b * brightnessFactor, 0.0, 1.0);
        double a = Math.clamp(getOpacity() * opacityFactor, 0.0, 1.0);

        h = Math.round(h * 1e4) / 1e4;
        s = Math.round(s * 1e4) / 1e4;
        b = Math.round(b * 1e4) / 1e4;

        return hsb(h, s, b, a);
    }

    /**
     * 创建此颜色的更亮版本.
     *
     * @param factor 亮度缩放值
     */
    public Colour brighter(double factor) {
        checkDouble("Brighter factor", factor);
        return derive(0, 1.0, 1.0 / factor, 1.0);
    }

    /**
     * 创建此颜色的更暗版本.
     *
     * @param factor 黑暗缩放值
     */
    public Colour darker(double factor) {
        checkDouble("Darker factor", factor);
        return derive(0, 1.0, factor, 1.0);
    }

    /**
     * 创建此颜色的更饱和版本.
     *
     * @param factor 饱和缩放值
     */
    public Colour saturate(double factor) {
        checkDouble("Saturate factor", factor);
        return derive(0, 1.0 / factor, 1.0, 1.0);
    }

    /**
     * 创建此颜色的饱和度较低的版本.
     *
     * @param factor 淡去饱和度缩放值
     */
    public Colour desaturate(double factor) {
        checkDouble("Desaturate factor", factor);
        return derive(0, factor, 1.0, 1.0);
    }

    /**
     * 将这个颜色转换为灰度.
     *
     * @return 灰色实例, 保存当前不透明
     */
    public Colour grayscale() {
        double gray = 0.21 * getRed() + 0.71 * getGreen() + 0.07 * getBlue();
        return Colour.rgb(gray, gray, gray, getOpacity());
    }

    /**
     * 倒置为红色,绿色,和蓝色的组件.
     *
     * @return 保存当前不透明度的倒向颜色实例
     */
    public Colour invert() {
        return Colour.rgb(1.0 - getRed(), 1.0 - getGreen(), 1.0 - getBlue(), getOpacity());
    }

    /**
     * 执行此颜色与目标颜色之间的线性插值.
     *
     * @param endValue 目标颜色值
     * @param t        0.0至1.0的进度比率
     */
    public Colour interpolate(Colour endValue, double t) {
        if (t == 0.0 || equals(endValue)) {
            return this;
        }
        if (t == 1.0) {
            return endValue;
        }

        double ir = getRed();
        double ig = getGreen();
        double ib = getBlue();
        double io = getOpacity();

        double r = Math.round((ir + (endValue.getRed() - ir) * t) * 1e10) / 1e10;
        double g = Math.round((ig + (endValue.getGreen() - ig) * t) * 1e10) / 1e10;
        double b = Math.round((ib + (endValue.getBlue() - ib) * t) * 1e10) / 1e10;
        double a = Math.round((io + (endValue.getOpacity() - io) * t) * 1e10) / 1e10;

        return new Colour(Math.clamp(r, 0, 1), Math.clamp(g, 0, 1), Math.clamp(b, 0, 1), Math.clamp(a, 0, 1));
    }

    /**
     * 将这种半透明颜色与坚实的背景颜色相混合。
     *
     * <p> 在执行设计时,有时会想使用更轻的颜色遮光来进行设计.
     * 实现光度的简单方法是增加透明度或减少透明度。
     * 颜色的不透明性( 改变所谓的 alpha 通道)。
     * 背景,颜色将看起来更轻。
     *
     * <p>There are however several issues. Adding an alpha channel means that the rendered color
     * 取决于下面的颜色。您的元素如果被拖出默认值, 可能会看起来很好。
     * 白色背景,但是如果它们最终会变成另一种颜色, 前景会受到影响。 even
     * 如果一个白色的背景被强制,如果你的元素有重叠,你也会遇到一个问题
     * 当使用透明性时:重叠区域将比单个要素更暗.
     *
     * <p>为了去除透明度,我们需要将前地颜色与背景颜色相混合,
     * 使用透明值来确定前地层的加权量。
     *
     * <p><a href="https://filosophy.org/code/online-tool-to-lighten-color-without-alpha-channel/">Source</a>.
     *
     * @param background 下方不透明颜色
     */
    public Colour flatten(Colour background) {
        double opacity = getOpacity();
        if (opacity >= 1.0) {
            return this;
        }

        double r = opacity * getRed() + (1.0 - opacity) * background.getRed();
        double g = opacity * getGreen() + (1.0 - opacity) * background.getGreen();
        double b = opacity * getBlue() + (1.0 - opacity) * background.getBlue();

        return new Colour(Math.clamp(r, 0.0, 1.0), Math.clamp(g, 0.0, 1.0), Math.clamp(b, 0.0, 1.0), 1.0);
    }

    /**
     * 检查是否在指定背景上平整此颜色将产生一个不同的
     * 视觉结果.
     *
     * <p>Returns {@code false} if this color is already fully opaque, or if its RGB components
     * 匹配背景( 意指α 混合将产生完全相同的颜色)。
     *
     * @param background 下方的不透明颜色
     */
    public boolean hasFlattenEffect(Colour background) {
        return !isSameAs(background);
    }

    /**
     * 计算在背景中生成此颜色所需的透明颜色.
     *
     * <p> 与 {@link #flatten(Colour)} 相反。此方法转换目标不透明
     * 颜色与期望的不透明水平相当。
     *
     * @param background 背景颜色参考
     * @param opacity    理想的不透明度目标
     * @return 等效半透明颜色实例
     */
    public Colour translucent(Colour background, double opacity) {
        checkDouble("Opacity", opacity);

        double safeOpacity = Math.max(opacity, 0.00001);

        double r = (getRed() - background.getRed() * (1.0 - safeOpacity)) / safeOpacity;
        double g = (getGreen() - background.getGreen() * (1.0 - safeOpacity)) / safeOpacity;
        double b = (getBlue() - background.getBlue() * (1.0 - safeOpacity)) / safeOpacity;

        return new Colour(Math.clamp(r, 0.0, 1.0), Math.clamp(g, 0.0, 1.0), Math.clamp(b, 0.0, 1.0), opacity);
    }
    //endregion

    //region CONVERTERS
    //*************************************************************************

    /** See {@link #toHex(boolean)}. */
    public String toHex() {
        return toHex(false);
    }

    /**
     * 将这个颜色格式化为十六进制 (web) 字符串.
     *
     * @param forceAlpha {@code true} to append always alpha channel
     * @return 此颜色的六进制表示符
     */
    public String toHex(boolean forceAlpha) {
        return forceAlpha || getOpacity() < 1.0
            ? RGB.toHex(getRed(), getGreen(), getBlue(), getOpacity())
            : RGB.toHex(getRed(), getGreen(), getBlue());
    }

    /** See {@link #toCompactHex(boolean)}. */
    public String toCompactHex() {
        return toCompactHex(false);
    }

    /**
     * 尽可能将这个颜色格式化为十六进制(web)字符串.
     *
     * @param forceAlpha {@code true} 总是附加α通道
     * @return 此颜色的短六进制表示符
     */
    public String toCompactHex(boolean forceAlpha) {
        return forceAlpha || getOpacity() < 1.0
            ? RGB.toCompactHex(getRed(), getGreen(), getBlue(), getOpacity())
            : RGB.toCompactHex(getRed(), getGreen(), getBlue());
    }

    /**
     * Converts this color to an RGB model representation.
     */
    public RGB toRGB() {
        return new RGB(getRed(), getGreen(), getBlue(), getOpacity());
    }

    /**
     * 将这个颜色转换为 HSB 模型代表.
     */
    public HSB toHSB() {
        return HSB.fromRGB(getRed(), getGreen(), getBlue(), getOpacity());
    }

    /**
     * 将这个颜色转换为 HSL 模型代表.
     */
    public HSL toHSL() {
        return HSL.fromRGB(getRed(), getGreen(), getBlue(), getOpacity());
    }

    /**
     * 将此颜色转换为 JavaFX 颜色对象.
     */
    public Color toColor() {
        return Color.color(getRed(), getGreen(), getBlue(), getOpacity());
    }
    //endregion

    //region HELPERS
    //*************************************************************************

    protected static long pack16(double component) {
        return Math.round(component * MAX_16BIT_D);
    }

    protected static long pack16(int component) {
        return Math.round(component * MAX_16BIT_D / 255.0);
    }

    protected static long packDouble(String param, double value) {
        return pack16(checkDouble(param, value));
    }

    protected static long packInt(String param, int value) {
        return pack16(checkInt(param, value));
    }

    protected static long pack16(long r, long g, long b, long a) {
        return ((r & 0xFFFFL) << 48) | ((g & 0xFFFFL) << 32) | ((b & 0xFFFFL) << 16) | (a & 0xFFFFL);
    }

    protected static long pack16(double red, double green, double blue, double opacity) {
        return pack16(
            packDouble("Red", red),
            packDouble("Green", green),
            packDouble("Blue", blue),
            packDouble("Opacity", opacity)
        );
    }

    protected static long pack16(int red, int green, int blue, int alpha) {
        return pack16(
            packInt("Red", red),
            packInt("Green", green),
            packInt("Blue", blue),
            packInt("Alpha", alpha)
        );
    }

    protected static double checkDouble(String param, double value) {
        Colour.checkRange(param, value, 0.0, 1.0);
        return value;
    }

    protected static int checkInt(String param, int value) {
        Colour.checkRange(param, value, 0, 255);
        return value;
    }

    protected static double checkRange(String param, double val, double min, double max) {
        if (val < min || val > max) {
            throw new IllegalArgumentException(
                "%s value (%.1f) must be inclusively in the range %.1f-%.1f".formatted(param, val, min, max)
            );
        }
        return val;
    }

    protected static int checkRange(String param, int val, int min, int max) {
        if (val < min || val > max) {
            throw new IllegalArgumentException(
                "%s value (%d) must be inclusively in the range %d-%d".formatted(param, val, min, max)
            );
        }
        return val;
    }

    protected static Colour parseRGB(String color, int roff, boolean hasAlpha, double a) {
        int rend = color.indexOf(',', roff);
        int gend = rend < 0 ? -1 : color.indexOf(',', rend + 1);
        int bend = gend < 0 ? -1 : color.indexOf(hasAlpha ? ',' : ')', gend + 1);
        int aend = hasAlpha ? (bend < 0 ? -1 : color.indexOf(')', bend + 1)) : bend;

        if (aend < 0) {
            String expectedFormat = hasAlpha ? "rgb(r, g, b, a)" : "rgb(r, g, b)";
            throw new IllegalArgumentException(String.format(
                "Invalid RGB color structure in '%s' starting at offset %d. Expected format: '%s'",
                color, roff, expectedFormat
            ));
        }

        double r = parseComponent(color, roff, rend, PARSE_COMPONENT);
        double g = parseComponent(color, rend + 1, gend, PARSE_COMPONENT);
        double b = parseComponent(color, gend + 1, bend, PARSE_COMPONENT);
        if (hasAlpha) {
            a *= parseComponent(color, bend + 1, aend, PARSE_ALPHA);
        }

        return new Colour(r, g, b, a);
    }

    protected static Colour parseHSB(String color, int hoff, boolean hasAlpha, double a) {
        int hend = color.indexOf(',', hoff);
        int send = hend < 0 ? -1 : color.indexOf(',', hend + 1);
        int bend = send < 0 ? -1 : color.indexOf(hasAlpha ? ',' : ')', send + 1);
        int aend = hasAlpha ? (bend < 0 ? -1 : color.indexOf(')', bend + 1)) : bend;

        if (aend < 0) {
            String expectedFormat = hasAlpha ? "hsb(h, s%%, b%%, a)" : "hsb(h, s%%, b%%)";
            throw new IllegalArgumentException(String.format(
                "Invalid HSB color structure in '%s' starting at offset %d. Expected format: '%s'",
                color, hoff, expectedFormat
            ));
        }

        double h = parseComponent(color, hoff, hend, PARSE_ANGLE);
        double s = parseComponent(color, hend + 1, send, PARSE_PERCENT);
        double b = parseComponent(color, send + 1, bend, PARSE_PERCENT);
        if (hasAlpha) {
            a *= parseComponent(color, bend + 1, aend, PARSE_ALPHA);
        }

        return Colour.hsb(h, s, b, a);
    }

    protected static double parseComponent(String color, int off, int end, int type) {
        String rawComponent = color.substring(off, end).trim();
        String value = rawComponent;

        if (value.endsWith("%")) {
            if (type > PARSE_PERCENT) {
                throw new IllegalArgumentException(String.format(
                    "Unexpected percentage sign '%%' in component '%s'", rawComponent
                ));
            }
            type = PARSE_PERCENT;
            value = value.substring(0, value.length() - 1).trim();
        } else if (type == PARSE_PERCENT) {
            throw new IllegalArgumentException(String.format(
                "Expected percentage value (ending with '%%'), but got '%s'", rawComponent
            ));
        }

        try {
            double c = (type == PARSE_COMPONENT) ? Integer.parseInt(value) : Double.parseDouble(value);
            return switch (type) {
                case PARSE_ALPHA -> Math.clamp(c, 0.0, 1.0);
                case PARSE_PERCENT -> Math.clamp(c / 100.0, 0.0, 1.0);
                case PARSE_COMPONENT -> Math.clamp(c / 255.0, 0.0, 1.0);
                case PARSE_ANGLE -> ((c % 360.0) + 360.0) % 360.0;
                default -> throw new IllegalArgumentException("Unsupported component parse type: " + type);
            };
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(String.format(
                "Failed to parse numeric value from component '%s'", rawComponent
            ), e);
        }
    }

    /**
     * 通过去除γ校正将 sRGB 彩色通道值转换为线性 RGB 空格.
     */
    protected static double convertChannelToLinear(double val) {
        return val <= 0.03928 ? (val / 12.92) : Math.pow((val + 0.055) / 1.055, 2.4);
    }

    protected boolean isSameAs(Colour other) {
        return Math.abs(this.getRed() - other.getRed()) < 0.001
            && Math.abs(this.getGreen() - other.getGreen()) < 0.001
            && Math.abs(this.getBlue() - other.getBlue()) < 0.001;
    }
    //endregion

    //region OBSERVABLE
    @Override
    public Colour getValue() {
        return this;
    }

    @Override
    public void addListener(@Nullable InvalidationListener listener) {
        if (listener == null) {
            return;
        }
        if (invalidationListeners == null) {
            invalidationListeners = new CopyOnWriteArrayList<>();
        }
        invalidationListeners.add(listener);
    }

    @Override
    public void removeListener(@Nullable InvalidationListener listener) {
        if (listener == null || invalidationListeners == null) {
            return;
        }
        invalidationListeners.remove(listener);
    }

    @Override
    public void addListener(@Nullable ChangeListener<? super Colour> listener) {
        if (listener == null) {
            return;
        }
        if (changeListeners == null) {
            changeListeners = new CopyOnWriteArrayList<>();
        }
        changeListeners.add(listener);
    }

    @Override
    public void removeListener(@Nullable ChangeListener<? super Colour> listener) {
        if (listener == null || changeListeners == null) {
            return;
        }
        changeListeners.remove(listener);
    }

    protected void fireValueChanged(long oldValue) {
        if (invalidationListeners != null && !invalidationListeners.isEmpty()) {
            for (InvalidationListener listener : invalidationListeners) {
                listener.invalidated(this);
            }
        }
        if (changeListeners != null && !changeListeners.isEmpty()) {
            if (oldState == null) {
                oldState = new Colour(oldValue);
            } else {
                oldState.rgba = oldValue;
            }
            for (ChangeListener<? super Colour> listener : changeListeners) {
                listener.changed(this, oldState, this);
            }
        }
    }

    // 用于单位测试
    boolean isInvalidationListAllocated() {
        return invalidationListeners != null;
    }

    boolean isChangeListAllocated() {
        return changeListeners != null;
    }

    boolean hasInvalidationListeners() {
        return invalidationListeners != null && !invalidationListeners.isEmpty();
    }

    boolean hasChangeListeners() {
        return changeListeners != null && !changeListeners.isEmpty();
    }
    //endregion

    //region DATA CLASSES

    /**
     * 表示 RGB 颜色空间中的颜色.
     *
     * @param red     从 0.0 到 1.0 的红色通道值
     * @param green   从 0.0 到 1.0 的绿色通道值
     * @param blue    从 0.0 到 1.0 的蓝色通道值
     * @param opacity 从 0.0 到 1.0 的不透明度
     */
    public record RGB(double red, double green, double blue, double opacity) {

        private static final Pattern HEX_PATTERN = Pattern.compile("^#?((\\p{XDigit}{3}){1,2}|(\\p{XDigit}{4}){1,2})$");

        public RGB {
            checkDouble("Red", red);
            checkDouble("Green", green);
            checkDouble("Blue", blue);
            checkDouble("Opacity", opacity);
        }

        /**
         * 创建不透明 RGB 颜色.
         *
         * @param red   从 0.0 到 1.0 的红色通道值
         * @param green 从 0.0 到 1.0 的绿色通道值
         * @param blue  从 0.0 到 1.0 的蓝色通道值
         */
        public RGB(double red, double green, double blue) {
            this(red, green, blue, 1.0);
        }

        /**
         * 以整数返回红色通道值.
         *
         * @return 红色组件从 0到 255
         */
        public int redInt() {
            return toByte(red);
        }

        /**
         * 返回一个整数的绿色通道值.
         *
         * @return 绿色组件从 0到 255
         */
        public int greenInt() {
            return toByte(green);
        }

        /**
         * 以整数返回蓝色通道值.
         *
         * @return 蓝色组件从 0到 255
         */
        public int blueInt() {
            return toByte(blue);
        }

        /**
         * 返回不透明值为整数.
         *
         * @return α元件从0到255
         */
        public int alpha() {
            return toByte(opacity);
        }

        /** See {@link #toInt(boolean)}. */
        public int toInt() {
            return toInt(true);
        }

        /**
         * 将彩色通道打包为32位整数(0xRGGBBAA或0xRGGBFF).
         *
         * @param includeAlpha {@code true} 保持不透明,{@code false} 设置为 0xFF
         */
        public int toInt(boolean includeAlpha) {
            if (includeAlpha) {
                return toInt(redInt(), greenInt(), blueInt(), alpha());
            }
            return toInt(redInt(), greenInt(), blueInt());
        }

        /**
         * Converts this instance to a {@link Colour} object.
         */
        public Colour toColour() {
            return rgb(this);
        }

        @Override
        public String toString() {
            int r = redInt();
            int g = greenInt();
            int b = blueInt();

            if (opacity >= 1.0) {
                return "rgb(" + r + ", " + g + ", " + b + ")";
            }

            double alphaVal = Math.round(opacity * 100.0) / 100.0;
            return "rgba(" + r + ", " + g + ", " + b + ", " + alphaVal + ")";
        }

        /**
         * 验证文本字符串是否匹配 HEX 颜色格式.
         *
         * @param color 以 HEX 颜色表示文字
         * @return {@code true} if format matches #RGB, #RGBA, #RRGGBB, #RRGGBBAA (with optional leading #)
         */
        public static boolean isValidHex(@Nullable String color) {
            return color != null && HEX_PATTERN.matcher(color).matches();
        }

        /**
         * 将浮点 RGB 组件格式化为十六进制字符串 (#RRGGBB).
         *
         * @param red   从 0.0 到 1.0 的红色通道值
         * @param green 从 0.0 到 1.0 的绿色通道值
         * @param blue  从 0.0 到 1.0 的蓝色通道值
         */
        public static String toHex(double red, double green, double blue) {
            return formatHex(toByte(red), toByte(green), toByte(blue), -1, false);
        }

        /**
         * 将浮点 RGBA 组件格式化为十六进制字符串 (#RRGGBBAA).
         *
         * @param red     从 0.0 到 1.0 的红色通道值
         * @param green   从 0.0 到 1.0 的绿色通道值
         * @param blue    从 0.0 到 1.0 的蓝色通道值
         * @param opacity 从 0.0 到 1.0 的不透明度
         */
        public static String toHex(double red, double green, double blue, double opacity) {
            return formatHex(toByte(red), toByte(green), toByte(blue), toByte(opacity), false);
        }

        /**
         * 尽可能将浮点 RGB 组件格式化为十六进制紧凑字符串 (#RGB ).
         *
         * @param red   从 0.0 到 1.0 的红色通道值
         * @param green 从 0.0 到 1.0 的绿色通道值
         * @param blue  从 0.0 到 1.0 的蓝色通道值
         */
        public static String toCompactHex(double red, double green, double blue) {
            return formatHex(toByte(red), toByte(green), toByte(blue), -1, true);
        }

        /**
         * 尽可能将浮点 RGBA 组件格式化为十六进制紧凑字符串 (#RGBA ).
         *
         * @param red     从 0.0 到 1.0 的红色通道值
         * @param green   从 0.0 到 1.0 的绿色通道值
         * @param blue    从 0.0 到 1.0 的蓝色通道值
         * @param opacity 从 0.0 到 1.0 的不透明度
         */
        public static String toCompactHex(double red, double green, double blue, double opacity) {
            return formatHex(toByte(red), toByte(green), toByte(blue), toByte(opacity), true);
        }

        private static String formatHex(int r, int g, int b, int a, boolean compact) {
            boolean hasAlpha = (a >= 0);
            boolean canCompress = compact && isCompressible(r) && isCompressible(g) && isCompressible(b)
                && (!hasAlpha || isCompressible(a));

            if (canCompress) {
                char[] chars = new char[hasAlpha ? 5 : 4];
                chars[0] = '#';
                chars[1] = HEX_DIGITS[r & 0xF];
                chars[2] = HEX_DIGITS[g & 0xF];
                chars[3] = HEX_DIGITS[b & 0xF];
                if (hasAlpha) {
                    chars[4] = HEX_DIGITS[a & 0xF];
                }
                return new String(chars);
            } else {
                char[] chars = new char[hasAlpha ? 9 : 7];
                chars[0] = '#';
                chars[1] = HEX_DIGITS[(r >>> 4) & 0xF];
                chars[2] = HEX_DIGITS[r & 0xF];
                chars[3] = HEX_DIGITS[(g >>> 4) & 0xF];
                chars[4] = HEX_DIGITS[g & 0xF];
                chars[5] = HEX_DIGITS[(b >>> 4) & 0xF];
                chars[6] = HEX_DIGITS[b & 0xF];
                if (hasAlpha) {
                    chars[7] = HEX_DIGITS[(a >>> 4) & 0xF];
                    chars[8] = HEX_DIGITS[a & 0xF];
                }
                return new String(chars);
            }
        }

        /**
         * 如果可能,压缩十六进制颜色字符串为短符号 (#RRGGBB -> #RGB).
         *
         * @param color 以 HEX 颜色表示文字
         * @throws IllegalArgumentException 如果文本格式无效
         */
        public static String compressHex(String color) {
            checkHex(color);

            boolean hasHash = color.startsWith("#");
            int start = hasHash ? 1 : 0;
            int hexLength = color.length() - start;

            if (hexLength <= 4) {
                return color;
            }

            // 检查是否可以压缩六角星颜色
            for (int i = start; i < color.length(); i += 2) {
                if (Character.toUpperCase(color.charAt(i)) != Character.toUpperCase(color.charAt(i + 1))) {
                    return color;
                }
            }

            char[] chars = new char[hasHash ? 1 + hexLength / 2 : hexLength / 2];
            int idx = 0;
            if (hasHash) {
                chars[idx++] = '#';
            }

            for (int i = start; i < color.length(); i += 2) {
                chars[idx++] = color.charAt(i);
            }

            return new String(chars);
        }

        /**
         * 将十六进制紧凑的颜色字符串扩展为全注 (#RGB -> #RRGGBB).
         *
         * @param color 以 HEX 颜色表示文字
         * @throws IllegalArgumentException 如果文本格式无效
         */
        public static String expandHex(String color) {
            checkHex(color);

            boolean hasHash = color.startsWith("#");
            int start = hasHash ? 1 : 0;
            int hexLength = color.length() - start;

            if (hexLength > 4) {
                return color;
            }

            char[] chars = new char[hasHash ? 1 + hexLength * 2 : hexLength * 2];
            int idx = 0;
            if (hasHash) {
                chars[idx++] = '#';
            }
            for (int i = start; i < color.length(); i++) {
                char c = color.charAt(i);
                chars[idx++] = c;
                chars[idx++] = c;
            }
            return new String(chars);
        }

        private static void checkHex(String color) {
            if (!isValidHex(color)) {
                throw new IllegalArgumentException(
                    "HEX color must be specified as #RRGGBB, #RGB, #RRGGBBAA, #RGBA, RRGGBB, RGB, RRGGBBAA, or RGBA."
                );
            }
        }

        private static boolean isCompressible(int b) {
            return (b >>> 4) == (b & 0xF);
        }

        /** See {@link #toInt(int, int, int, int)}. */
        public static int toInt(int red, int green, int blue) {
            checkInt("Red", red);
            checkInt("Green", green);
            checkInt("Blue", blue);
            return ((red & 0xFF) << 24) | ((green & 0xFF) << 16) | ((blue & 0xFF) << 8) | 0xFF;
        }

        /**
         * Packs integer RGBA components (0–255) into a 32-bit integer (0xRRGGBBAA).
         *
         * @param red   从 0 到 255 的红色通道值
         * @param green 从 0 到 255 的绿色通道值
         * @param blue  从 0 到 255 的蓝色通道值
         * @param alpha α值从 0到 255
         */
        public static int toInt(int red, int green, int blue, int alpha) {
            checkInt("Red", red);
            checkInt("Green", green);
            checkInt("Blue", blue);
            checkInt("Alpha", alpha);
            return ((red & 0xFF) << 24) | ((green & 0xFF) << 16) | ((blue & 0xFF) << 8) | (alpha & 0xFF);
        }

        private static int toByte(double d) {
            int i = (int) (d * 255.0 + 0.5);
            return i < 0 ? 0 : Math.min(i, 255);
        }
    }

    /**
     * 表示 HSB (Hue, 饱和度, 亮度) 颜色空间中的颜色.
     *
     * @param hue        以度为正角, 规范化为范围 [0.0, 360.0]
     * @param saturation 从 0.0 到 1.0 的饱和度
     * @param brightness 从 0.0 到 1.0 的亮度
     * @param opacity    从 0.0 到 1.0 的不透明度
     */
    public record HSB(double hue, double saturation, double brightness, double opacity) {

        public HSB {
            hue = ((hue % 360.0) + 360.0) % 360.0;
            checkRange("Saturation", saturation, 0.0, 1.0);
            checkRange("Brightness", brightness, 0.0, 1.0);
            checkRange("Opacity", opacity, 0.0, 1.0);
        }

        /**
         * 创建不透明 HSB 颜色实例.
         *
         * @param hue        以度为单位的色相角
         * @param saturation 从 0.0 到 1.0 的饱和度
         * @param brightness 从 0.0 到 1.0 的亮度
         */
        public HSB(double hue, double saturation, double brightness) {
            this(hue, saturation, brightness, 1.0);
        }

        /**
         * 将此 HSB 表示式转换为 {@link Colour} 对象.
         */
        public Colour toColour() {
            return rgb(toRGB());
        }

        @Override
        public String toString() {
            int h = (int) Math.round(hue);
            int s = (int) Math.round(saturation * 100.0);
            int b = (int) Math.round(brightness * 100.0);

            if (opacity >= 1.0) {
                return String.format("hsb(%d, %d%%, %d%%)", h, s, b);
            }

            double alpha = Math.round(opacity * 100.0) / 100.0;
            return String.format("hsba(%d, %d%%, %d%%, %.2f)", h, s, b, alpha);
        }

        /** See {@link #fromRGB(double, double, double, double)}. */
        public static HSB fromRGB(double red, double green, double blue) {
            return fromRGB(red, green, blue, 1.0);
        }

        /**
         * Converts floating-point RGB components to an HSB color representation.
         *
         * @param red     从 0.0 到 1.0 的红色通道值
         * @param green   从 0.0 到 1.0 的绿色通道值
         * @param blue    从 0.0 到 1.0 的蓝色通道值
         * @param opacity 从 0.0 到 1.0 的不透明度
         */
        public static HSB fromRGB(double red, double green, double blue, double opacity) {
            checkRange("Red", red, 0.0, 1.0);
            checkRange("Green", green, 0.0, 1.0);
            checkRange("Blue", blue, 0.0, 1.0);
            checkRange("Opacity", opacity, 0.0, 1.0);

            double cmax = Math.max(red, Math.max(green, blue));
            double cmin = Math.min(red, Math.min(green, blue));
            double delta = cmax - cmin;

            @SuppressWarnings("UnnecessaryLocalVariable")
            double brightness = cmax;
            double saturation = (cmax != 0) ? delta / cmax : 0;
            double hue = 0;

            if (saturation != 0) {
                if (red == cmax) {
                    hue = (green - blue) / delta;
                } else if (green == cmax) {
                    hue = 2.0 + (blue - red) / delta;
                } else {
                    hue = 4.0 + (red - green) / delta;
                }

                hue *= 60.0;
                if (hue < 0) {
                    hue += 360.0;
                }
            }

            return new HSB(hue, saturation, brightness, opacity);
        }

        /**
         * Converts this HSB representation to an {@link RGB} color representation.
         *
         * @return 等同的{@link RGB}记录
         */
        public RGB toRGB() {
            return toRGB(hue, saturation, brightness, opacity);
        }

        /**
         * 将 HSB 组件转换为 {@link RGB} 颜色代表.
         *
         * @param hue        以度为单位的色相角
         * @param saturation 从 0.0 到 1.0 的饱和度
         * @param brightness 从 0.0 到 1.0 的亮度
         * @param opacity    从 0.0 到 1.0 的不透明度
         */
        public static RGB toRGB(double hue, double saturation, double brightness, double opacity) {
            checkRange("Saturation", saturation, 0.0, 1.0);
            checkRange("Brightness", brightness, 0.0, 1.0);
            checkRange("Opacity", opacity, 0.0, 1.0);

            double normalizedHue = ((hue % 360.0) + 360.0) % 360.0;

            if (saturation == 0) {
                return new RGB(brightness, brightness, brightness, opacity);
            }

            double h = normalizedHue / 60.0;
            int i = (int) Math.floor(h);
            double f = h - i;

            double p = brightness * (1.0 - saturation);
            double q = brightness * (1.0 - saturation * f);
            double t = brightness * (1.0 - saturation * (1.0 - f));

            return switch (i) {
                case 0 -> new RGB(brightness, t, p, opacity);
                case 1 -> new RGB(q, brightness, p, opacity);
                case 2 -> new RGB(p, brightness, t, opacity);
                case 3 -> new RGB(p, q, brightness, opacity);
                case 4 -> new RGB(t, p, brightness, opacity);
                default -> new RGB(brightness, p, q, opacity);
            };
        }
    }

    /**
     * 表示 HSL (Hue, 饱和度, 光度) 颜色空间中的颜色.
     *
     * @param hue        以度为正角, 规范化为范围 [0.0, 360.0]
     * @param saturation 从 0.0 到 1.0 的饱和度
     * @param lightness  从 0.0 到 1.0 的明度
     * @param opacity    从 0.0 到 1.0 的不透明度
     */
    public record HSL(double hue, double saturation, double lightness, double opacity) {

        public HSL {
            hue = ((hue % 360.0) + 360.0) % 360.0;
            checkRange("Saturation", saturation, 0.0, 1.0);
            checkRange("Lightness", lightness, 0.0, 1.0);
            checkRange("Opacity", opacity, 0.0, 1.0);
        }

        /**
         * 创建不透明 HSL 颜色实例.
         *
         * @param hue        以度为单位的色相角
         * @param saturation 从 0.0 到 1.0 的饱和度
         * @param lightness  从 0.0 到 1.0 的明度
         */
        public HSL(double hue, double saturation, double lightness) {
            this(hue, saturation, lightness, 1.0);
        }

        /**
         * 将此 HSL 表示式转换为 {@link Colour} 对象.
         *
         * @return 新 {@link Colour} 实例
         */
        public Colour toColour() {
            return rgb(toRGB());
        }

        @Override
        public String toString() {
            int h = (int) Math.round(hue);
            int s = (int) Math.round(saturation * 100.0);
            int l = (int) Math.round(lightness * 100.0);

            if (opacity >= 1.0) {
                return String.format("hsl(%d, %d%%, %d%%)", h, s, l);
            }

            double alpha = Math.round(opacity * 100.0) / 100.0;
            return String.format("hsla(%d, %d%%, %d%%, %.2f)", h, s, l, alpha);
        }

        /** See {@link #fromRGB(int, int, int, double)}. */
        public static HSL fromRGB(int red, int green, int blue) {
            return fromRGB(red, green, blue, 1.0);
        }

        /**
         * Converts integer RGB components in the range [0, 255] to an HSL color representation.
         *
         * @param red     从 0 到 255 的红色通道值
         * @param green   从 0 到 255 的绿色通道值
         * @param blue    从 0 到 255 的蓝色通道值
         * @param opacity 从 0.0 到 1.0 的不透明度
         */
        public static HSL fromRGB(int red, int green, int blue, double opacity) {
            return fromRGB(
                checkRange("Red", red, 0, 255) / 255.0,
                checkRange("Green", green, 0, 255) / 255.0,
                checkRange("Blue", blue, 0, 255) / 255.0,
                opacity
            );
        }

        /** See {@link #fromRGB(double, double, double, double)}. */
        public static HSL fromRGB(double red, double green, double blue) {
            return fromRGB(red, green, blue, 1.0);
        }

        /**
         * Converts floating-point RGB components to an HSL color representation.
         *
         * @param red     从 0.0 到 1.0 的红色通道值
         * @param green   从 0.0 到 1.0 的绿色通道值
         * @param blue    从 0.0 到 1.0 的蓝色通道值
         * @param opacity 从 0.0 到 1.0 的不透明度
         */
        public static HSL fromRGB(double red, double green, double blue, double opacity) {
            checkRange("Red", red, 0.0, 1.0);
            checkRange("Green", green, 0.0, 1.0);
            checkRange("Blue", blue, 0.0, 1.0);
            checkRange("Opacity", opacity, 0.0, 1.0);

            double min = Math.min(Math.min(red, green), blue);
            double max = Math.max(Math.max(red, green), blue);
            double range = max - min;

            double lightness = (max + min) / 2.0;
            double saturation = 0.0;
            double hue = 0.0;

            if (range > 0.0) {
                saturation = lightness > 0.5
                    ? range / (2.0 - max - min)
                    : range / (max + min);

                if (max == red) {
                    hue = (green - blue) / range + (green < blue ? 6.0 : 0.0);
                } else if (max == green) {
                    hue = (blue - red) / range + 2.0;
                } else {
                    hue = (red - green) / range + 4.0;
                }
                hue *= 60.0;
            }

            return new HSL(hue, saturation, lightness, opacity);
        }

        /**
         * Converts this HSL representation to an {@link RGB} color representation.
         */
        public RGB toRGB() {
            return toRGB(hue, saturation, lightness, opacity);
        }

        /**
         * 将 HSL 组件转换为 {@link RGB} 颜色代表.
         *
         * @param hue        以度为单位的色相角
         * @param saturation 从 0.0 到 1.0 的饱和度
         * @param lightness  从 0.0 到 1.0 的明度
         * @param opacity    从 0.0 到 1.0 的不透明度
         */
        public static RGB toRGB(double hue, double saturation, double lightness, double opacity) {
            checkRange("Saturation", saturation, 0.0, 1.0);
            checkRange("Lightness", lightness, 0.0, 1.0);
            checkRange("Opacity", opacity, 0.0, 1.0);

            double normalizedHue = ((hue % 360.0) + 360.0) % 360.0;
            double c = (1.0 - Math.abs(2.0 * lightness - 1.0)) * saturation;
            double hPrime = normalizedHue / 60.0;
            double x = c * (1.0 - Math.abs((hPrime % 2.0) - 1.0));
            double m = lightness - c / 2.0;

            int segment = (int) Math.floor(hPrime);

            double r, g, b;
            switch (segment) {
                case 0 -> {
                    r = c;
                    g = x;
                    b = 0;
                }
                case 1 -> {
                    r = x;
                    g = c;
                    b = 0;
                }
                case 2 -> {
                    r = 0;
                    g = c;
                    b = x;
                }
                case 3 -> {
                    r = 0;
                    g = x;
                    b = c;
                }
                case 4 -> {
                    r = x;
                    g = 0;
                    b = c;
                }
                default -> {
                    r = c;
                    g = 0;
                    b = x;
                }
            }

            return new RGB(
                Math.clamp(r + m, 0.0, 1.0),
                Math.clamp(g + m, 0.0, 1.0),
                Math.clamp(b + m, 0.0, 1.0),
                opacity
            );
        }
    }

    /**
     * WCAG 2.0 无障碍对比水平和比率标准.
     *
     * <p>相接比从1:1(单色相接相接,零对比相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相接相
     * 至21:1(纯黑于纯白).
     *
     * @see <a href="https://www.w3.org/TR/WCAG20-TECHS/G18.html">WCAG 2.0 G18 Specification</a>
     */
    public enum ContrastLevel {

        /**
         * Level AA for normal text (smaller than 18pt, or smaller than 14pt bold).
         * 要求最低对比比为4.5:1.
         */
        AA_NORMAL(4.5),

        /**
         * Level AA for large text (at least 18pt, or at least 14pt bold).
         * 要求最小对比比为 3.0: 1.
         */
        AA_LARGE(3.0),

        /**
         * Level AAA for normal text (smaller than 18pt, or smaller than 14pt bold).
         * 要求最小对比比为7.0:1.
         */
        AAA_NORMAL(7.0),

        /**
         * Level AAA for large text (at least 18pt, or at least 14pt bold).
         * 要求最低对比比为4.5:1.
         */
        AAA_LARGE(4.5);

        private final double ratio;

        ContrastLevel(double ratio) {
            this.ratio = ratio;
        }

        /**
         * 检查给定的对比率是否符合或超过此级别的要求.
         *
         * @param ratio 对比比值(从1.0到21.0)
         * @return {@code true} if the ratio satisfies this level, {@code false} otherwise
         */
        public boolean satisfies(double ratio) {
            return this.ratio <= ratio;
        }

        /**
         * 计算两种颜色相差的 WCAG 对比比.
         *
         * @param color1 第一个颜色
         * @param color2 第二个颜色
         * @return [1.0, 21.0] 范围内的对比度
         */
        public static double getContrastRatio(Colour color1, Colour color2) {
            return getContrastRatio(color1.getLuminance(), color2.getLuminance());
        }

        /**
         * Calculates the WCAG contrast ratio between two relative luminance values.
         *
         * @param luminance1 第一个颜色的相对亮度( 0.0至 1.0)
         * @param luminance2 第二色的相对亮度( 0.0至 1.0)
         * @return [1.0, 21.0] 范围内的对比度
         */
        public static double getContrastRatio(double luminance1, double luminance2) {
            double l1 = Math.max(luminance1, luminance2);
            double l2 = Math.min(luminance1, luminance2);
            return (l1 + 0.05) / (l2 + 0.05);
        }

        /**
         * Calculates the WCAG contrast ratio between a foreground color and a background color,
         * 考虑半透明的α通道,通过平整它们来对抗固体基.
         *
         * @param bgColor   背景颜色( 可以是半透明的)
         * @param fgColor   前景颜色( 可以是半透明的)
         * @param baseColor 两层下都有坚实的背景
         * @return [1.0, 21.0] 范围内的对比度
         */
        public static double getContrastRatioOpacityAware(Colour bgColor, Colour fgColor, Colour baseColor) {
            Colour solidBg = bgColor.flatten(baseColor);
            Colour solidFg = fgColor.flatten(baseColor);
            return getContrastRatio(solidBg, solidFg);
        }
    }
    //endregion
}