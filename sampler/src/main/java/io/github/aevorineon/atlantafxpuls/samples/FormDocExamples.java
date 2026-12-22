package io.github.aevorineon.atlantafxpuls.samples;
import java.util.List;
/** Element Plus 2.14.9 表单示例入口。 */
public final class FormDocExamples {
    private FormDocExamples() {}
    public static List<PulsExample> examples(String id) {
        return switch (id) {
            case "form" -> FormPageExamples.examples();
            case "input-number" -> NumberPageExamples.examples();
            case "input-tag" -> TagPageExamples.examples();
            case "input-otp" -> OtpPageExamples.examples();
            case "upload" -> UploadPageExamples.examples();
            default -> List.of();
        };
    }
}
