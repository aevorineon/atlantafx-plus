/* SPDX-License-Identifier: MIT */
package atlantafx.sampler.page.plus;

import io.github.aevorineon.atlantafxplus.samples.ChoiceDocExamples;
import io.github.aevorineon.atlantafxplus.samples.FormDocExamples;
import io.github.aevorineon.atlantafxplus.samples.DataDocExamples;
import io.github.aevorineon.atlantafxplus.samples.TableDocExamples;
import io.github.aevorineon.atlantafxplus.samples.MediaDocExamples;
import io.github.aevorineon.atlantafxplus.samples.MessageBoxDocExamples;
import io.github.aevorineon.atlantafxplus.samples.NotificationExamples;
import io.github.aevorineon.atlantafxplus.samples.PlusExample;
import io.github.aevorineon.atlantafxplus.samples.ScrollBarExamples;
import java.util.List;
import java.util.function.Function;

/** 真实导航页面的注册表；页面类型与原采样器的路由模型一致。 */
public final class PlusPages {
    private PlusPages() {
    }

    public enum Category {
        CHOICE("选择控件", "Choice Controls", ChoiceDocExamples::examples),
        FORM("表单控件", "Form Controls", FormDocExamples::examples),
        DATA("数据展示", "Data Display", DataDocExamples::examples),
        TABLE("表格与描述", "Tables & Descriptions", TableDocExamples::examples),
        MEDIA("基础与反馈", "Basic & Feedback", PlusPages::mediaExamples);

        private final String label;
        private final String navLabel;
        private final Function<String, List<PlusExample>> examples;

        Category(String label, String navLabel, Function<String, List<PlusExample>> examples) {
            this.label = label;
            this.navLabel = navLabel;
            this.examples = examples;
        }

        public String label() { return label; }
        public String navLabel() { return navLabel; }
        public Function<String, List<PlusExample>> examples() { return examples; }
    }

    public record Entry(String id, String label, String navLabel, Category category, Class<? extends PlusComponentPage> pageClass,
                        String summary) {
    }

    private static final List<Entry> ENTRIES = List.of(
        new Entry("autocomplete", "自动补全", "Autocomplete", Category.CHOICE, AutocompletePage.class, "根据用户正在输入的内容展示可选择的建议。"),
        new Entry("cascader", "级联选择", "Cascader", Category.CHOICE, CascaderPage.class, "从有父子关系的选项中逐级选择，支持显示所选路径。"),
        new Entry("mention", "提及", "Mention", Category.CHOICE, MentionPage.class, "在多行文本中通过触发字符引用成员或话题。"),
        new Entry("rate", "评分", "Rate", Category.CHOICE, RatePage.class, "通过鼠标或键盘设置等级，支持半分与自定义图形。"),
        new Entry("transfer", "穿梭框", "Transfer", Category.CHOICE, TransferPage.class, "在两个集合之间筛选并移动选项。"),
        new Entry("form", "表单", "Form", Category.FORM, FormPage.class, "组织字段、反馈校验结果，并保留可操作的重置流程。"),
        new Entry("input-number", "数字输入", "Input Number", Category.FORM, InputNumberPage.class, "使用 BigDecimal 处理整数、精度、范围和步进。"),
        new Entry("input-tag", "标签输入", "Input Tag", Category.FORM, InputTagPage.class, "输入、粘贴、删除和重新排序一组标签。"),
        new Entry("input-otp", "一次性密码", "Input OTP", Category.FORM, InputOtpPage.class, "按位输入短码，处理粘贴、焦点移动和遮蔽。"),
        new Entry("upload", "上传", "Upload", Category.FORM, UploadPage.class, "选择文件并管理队列、上传进度和结果。示例默认使用本地模拟传输。"),
        new Entry("avatar", "头像", "Avatar", Category.DATA, AvatarPage.class, "以图片、文字与图形展示身份，并处理加载失败。"),
        new Entry("badge", "徽章", "Badge", Category.DATA, BadgePage.class, "把数量、状态或提醒挂在可任意选择的节点上。"),
        new Entry("timeline", "时间线", "Timeline", Category.DATA, TimelinePage.class, "按顺序呈现事件，调整时间戳和节点外观。"),
        new Entry("statistic", "统计", "Statistic", Category.DATA, StatisticPage.class, "用恰当格式输出数值，或展示随时间变化的倒计时。"),
        new Entry("table", "增强表格", "Enhanced Table", Category.TABLE, TablePage.class, "在 JavaFX TableView 上实现数据筛选、表头与复杂单元格。"),
        new Entry("descriptions", "描述列表", "Descriptions", Category.TABLE, DescriptionsPage.class, "以成对字段、标题和跨列值呈现结构化详情。"),
        new Entry("image-view", "图片预览", "Image Preview", Category.MEDIA, ImagePreviewPage.class, "比较图片适配方式，观察错误、加载状态并在窗口中操作预览。"),
        new Entry("scrollbars", "滚动条配置", "Scroll Bars", Category.MEDIA, ScrollBarsPage.class,
            "为不同控件类型设置滚动条外观、隐藏和悬停显示；单个控件可独立覆盖。"),
        new Entry("border", "边框", "Border", Category.MEDIA, BorderPage.class, "展示线型、圆角和不同强度的投影。"),
        new Entry("tour", "漫游式引导", "Tour", Category.MEDIA, TourPage.class, "将步骤说明定位到真实节点，演示产品引导与进度。"),
        new Entry("popconfirm", "气泡确认", "Popconfirm", Category.MEDIA, PopconfirmPage.class, "在操作按钮附近确认选择，并区分确认、取消和关闭。"),
        new Entry("steps", "步骤条", "Steps", Category.MEDIA, StepsPage.class, "显示有先后顺序的任务阶段及其状态。"),
        new Entry("message-box", "消息弹框", "MessageBox", Category.MEDIA, MessageBoxPage.class,
            "在宿主窗口内显示提示、确认或输入，区分动作和关闭原因。"),
        new Entry("notification", "通知", "Notification", Category.MEDIA, NotificationPage.class,
            "在窗口的不同角落显示应用内通知，支持语义状态和关闭。"),
        new Entry("tray-notification", "托盘通知", "Tray Notification", Category.MEDIA, TrayNotificationPage.class,
            "展示桌面角落通知，并在系统支持且显式触发时调用原生托盘。")
    );

    private static List<PlusExample> mediaExamples(String id) {
        return switch (id) {
            case "scrollbars" -> ScrollBarExamples.examples();
            case "message-box" -> MessageBoxDocExamples.examples();
            case "notification", "tray-notification" -> NotificationExamples.examples(id);
            default -> MediaDocExamples.examples(id);
        };
    }

    public static List<Entry> entries() { return ENTRIES; }

    public static Entry require(String id) {
        return ENTRIES.stream().filter(entry -> entry.id().equals(id)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("未知控件：" + id));
    }

    public static final class AutocompletePage extends PlusComponentPage {
        public AutocompletePage() { super("autocomplete"); }
    }

    public static final class CascaderPage extends PlusComponentPage {
        public CascaderPage() { super("cascader"); }
    }

    public static final class MentionPage extends PlusComponentPage {
        public MentionPage() { super("mention"); }
    }

    public static final class RatePage extends PlusComponentPage {
        public RatePage() { super("rate"); }
    }

    public static final class TransferPage extends PlusComponentPage {
        public TransferPage() { super("transfer"); }
    }

    public static final class FormPage extends PlusComponentPage {
        public FormPage() { super("form"); }
    }

    public static final class InputNumberPage extends PlusComponentPage {
        public InputNumberPage() { super("input-number"); }
    }

    public static final class InputTagPage extends PlusComponentPage {
        public InputTagPage() { super("input-tag"); }
    }

    public static final class InputOtpPage extends PlusComponentPage {
        public InputOtpPage() { super("input-otp"); }
    }

    public static final class UploadPage extends PlusComponentPage {
        public UploadPage() { super("upload"); }
    }

    public static final class AvatarPage extends PlusComponentPage {
        public AvatarPage() { super("avatar"); }
    }

    public static final class BadgePage extends PlusComponentPage {
        public BadgePage() { super("badge"); }
    }

    public static final class TimelinePage extends PlusComponentPage {
        public TimelinePage() { super("timeline"); }
    }

    public static final class StatisticPage extends PlusComponentPage {
        public StatisticPage() { super("statistic"); }
    }

    public static final class TablePage extends PlusComponentPage {
        public TablePage() { super("table"); }
    }

    public static final class DescriptionsPage extends PlusComponentPage {
        public DescriptionsPage() { super("descriptions"); }
    }

    public static final class ImagePreviewPage extends PlusComponentPage {
        public ImagePreviewPage() { super("image-view"); }
    }

    public static final class ScrollBarsPage extends PlusComponentPage {
        public ScrollBarsPage() { super("scrollbars"); }
    }

    public static final class BorderPage extends PlusComponentPage {
        public BorderPage() { super("border"); }
    }

    public static final class TourPage extends PlusComponentPage {
        public TourPage() { super("tour"); }
    }

    public static final class PopconfirmPage extends PlusComponentPage {
        public PopconfirmPage() { super("popconfirm"); }
    }

    public static final class StepsPage extends PlusComponentPage {
        public StepsPage() { super("steps"); }
    }

    public static final class MessageBoxPage extends PlusComponentPage {
        public MessageBoxPage() { super("message-box"); }
    }

    public static final class NotificationPage extends PlusComponentPage {
        public NotificationPage() { super("notification"); }
    }

    public static final class TrayNotificationPage extends PlusComponentPage {
        public TrayNotificationPage() { super("tray-notification"); }
    }
}
