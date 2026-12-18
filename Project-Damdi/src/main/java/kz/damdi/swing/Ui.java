package kz.damdi.swing;

import com.formdev.flatlaf.FlatLightLaf;

import java.awt.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

final class Ui {
    static final Color BG = new Color(0xf8f8f5),
            INK = new Color(0x202722),
            MUTED = new Color(0x606862),
            RED = new Color(0xd84828),
            TINT = new Color(0xffede6),
            EDGE = new Color(0xe1e4df),
            GREEN = new Color(0x197759),
            WHITE = Color.WHITE;
    static final int PAD = 40;
    static final Cursor HAND = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR);

    static void install() {
        FlatLightLaf.setup();
        UIManager.put("defaultFont", font(14, false));
        UIManager.put("Component.arc", 14);
        UIManager.put("Button.arc", 16);
        UIManager.put("TextComponent.arc", 14);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.focusColor", RED);
        UIManager.put("Component.focusedBorderColor", RED);
        UIManager.put("Component.borderColor", EDGE);
        UIManager.put("Button.borderColor", EDGE);
        UIManager.put("Button.background", WHITE);
        UIManager.put("Label.foreground", INK);
        UIManager.put("TextField.margin", new Insets(7, 10, 7, 10));
        UIManager.put("ComboBox.padding", new Insets(6, 10, 6, 10));
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumbArc", 10);
        UIManager.put("ScrollBar.track", BG);
        UIManager.put("TitlePane.unifiedBackground", true);
    }

    static Font font(int size, boolean bold) {
        return new Font(Font.SANS_SERIF, bold ? Font.BOLD : Font.PLAIN, size);
    }

    static EmptyBorder pad(int t, int l, int b, int r) {
        return new EmptyBorder(t, l, b, r);
    }

    static JPanel panel(LayoutManager layout) {
        var p = new JPanel(layout);
        p.setOpaque(false);
        return p;
    }

    static JPanel line(int gap, JComponent... items) {
        var row = panel(new FlowLayout(FlowLayout.LEFT, gap, 0));
        for (var it : items) row.add(it);
        return row;
    }

    static JLabel label(String text, int size, boolean bold, Color color) {
        var l = new JLabel(text);
        l.putClientProperty("html.disable", true);
        l.setFont(font(size, bold));
        l.setForeground(color);
        return l;
    }

    static JButton button(String text, Runnable action) {
        var b = new JButton(text);
        b.setCursor(HAND);
        b.addActionListener(e -> action.run());
        b.setMargin(new Insets(8, 14, 8, 14));
        b.setFocusPainted(true);
        b.setFont(font(13, true));
        b.setForeground(INK);
        b.setIconTextGap(7);
        return b;
    }

    static void tint(JButton b, Color bg, Color fg) {
        b.setBackground(bg);
        b.setForeground(fg);
        b.putClientProperty("JButton.buttonType", "borderless");
    }

    static JButton primary(String text, Runnable action) {
        JButton b = button(text, action);
        tint(b, RED, WHITE);
        return b;
    }

    static void smooth(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
    }

    static String fit(Graphics2D g, String s, int width) {
        FontMetrics m = g.getFontMetrics();
        if (m.stringWidth(s) <= width) return s;
        while (!s.isEmpty() && m.stringWidth(s + "…") > width) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    static void error(Component owner, Throwable ex) {
        ex.printStackTrace();
        JOptionPane.showMessageDialog(
                owner, ex.getMessage(), "Не удалось выполнить действие", JOptionPane.ERROR_MESSAGE);
    }

    // Исполнение JDBC и запуска локального сервера вне потока событий Swing.
    static <T> void task(Callable<T> work, Consumer<T> success, Consumer<Throwable> failure) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return work.call();
            }

            @Override
            protected void done() {
                try {
                    success.accept(get());
                } catch (ExecutionException e) {
                    failure.accept(e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    failure.accept(e);
                }
            }
        }.execute();
    }
}
