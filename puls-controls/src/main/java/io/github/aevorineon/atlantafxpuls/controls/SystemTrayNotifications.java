/* SPDX-License-Identifier: MIT */
package io.github.aevorineon.atlantafxpuls.controls;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * 可选的操作系统托盘适配器。平台决定通知是否显示及停留多久。
 * 实例只注册及回收自己的图标，不要求宿主事先创建托盘项。
 */
public final class SystemTrayNotifications implements AutoCloseable {
    public enum State { SHOWN, UNSUPPORTED, UNAVAILABLE, CLOSED }
    private final String label;
    private TrayIcon icon;
    private boolean closed;

    public SystemTrayNotifications(String label) { this.label = Objects.requireNonNull(label); }

    public static boolean isSupported() {
        try { return !GraphicsEnvironment.isHeadless() && SystemTray.isSupported(); }
        catch (HeadlessException | SecurityException unavailable) { return false; }
    }

    /** 请求显示。SHOWN 仅表示已交给系统，不保证用户一定看到。 */
    public CompletableFuture<State> show(String title, String message, PulsNotification.Tone tone) {
        Objects.requireNonNull(tone, "tone");
        var result = new CompletableFuture<State>();
        EventQueue.invokeLater(() -> {
            try {
                if (closed) { result.complete(State.CLOSED); return; }
                if (!isSupported()) { result.complete(State.UNSUPPORTED); return; }
                if (icon == null) register();
                var type = switch (tone) {
                    case ERROR -> TrayIcon.MessageType.ERROR;
                    case WARNING -> TrayIcon.MessageType.WARNING;
                    case PRIMARY, SUCCESS, INFO -> TrayIcon.MessageType.INFO;
                };
                icon.displayMessage(Objects.requireNonNullElse(title, label), Objects.requireNonNullElse(message, ""), type);
                result.complete(State.SHOWN);
            } catch (AWTException | RuntimeException unavailable) { result.complete(State.UNAVAILABLE); }
        });
        return result;
    }

    private void register() throws AWTException {
        var image = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        var ink = image.createGraphics();
        try {
            ink.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            ink.setColor(new Color(65, 115, 225));
            ink.fillRoundRect(2, 2, 28, 28, 8, 8);
            ink.setColor(Color.WHITE); ink.setStroke(new BasicStroke(3, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            ink.drawLine(8, 16, 13, 21); ink.drawLine(13, 21, 24, 10);
        } finally { ink.dispose(); }
        var candidate = new TrayIcon(image, label);
        candidate.setImageAutoSize(true);
        SystemTray.getSystemTray().add(candidate);
        icon = candidate;
    }

    /** 在 AWT 事件队列释放自己的图标；可重复调用。 */
    @Override public void close() {
        EventQueue.invokeLater(() -> {
            closed = true;
            if (icon != null) {
                try { SystemTray.getSystemTray().remove(icon); } finally { icon = null; }
            }
        });
    }
}
