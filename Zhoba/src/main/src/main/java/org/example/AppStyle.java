
package org.example;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public final class AppStyle {

    public static final Color BG =
            new Color(244, 247, 252);

    public static final Color PANEL =
            Color.WHITE;

    public static final Color BLUE =
            new Color(43, 98, 222);

    public static final Color DARK =
            new Color(27, 40, 63);

    public static final Color TEXT =
            new Color(31, 42, 58);

    private AppStyle() {
    }

    public static JButton button(String label) {
        JButton button = new JButton(label);

        button.setFont(
                new Font("SansSerif", Font.BOLD, 13)
        );

        button.setBackground(BLUE);
        button.setForeground(Color.WHITE);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setPreferredSize(new Dimension(118, 38));

        return button;
    }

    public static JPanel panel(LayoutManager layout) {
        JPanel panel = new JPanel(layout);

        panel.setBackground(PANEL);
        panel.setBorder(
                new EmptyBorder(14, 14, 14, 14)
        );

        return panel;
    }

    public static JLabel title(String label) {
        JLabel text = new JLabel(label);

        text.setFont(
                new Font("SansSerif", Font.BOLD, 24)
        );

        text.setForeground(TEXT);
        return text;
    }

    public static void combo(JComboBox<?> combo) {
        combo.setFont(
                new Font("SansSerif", Font.PLAIN, 13)
        );
        combo.setBackground(PANEL);
    }

    public static void check(JCheckBox checkbox) {
        checkbox.setFont(
                new Font("SansSerif", Font.PLAIN, 13)
        );
        checkbox.setOpaque(false);
    }

    public static void radio(JRadioButton radio) {
        radio.setFont(
                new Font("SansSerif", Font.PLAIN, 13)
        );
        radio.setOpaque(false);
    }

    public static void spinner(JSpinner spinner) {
        spinner.setFont(
                new Font("SansSerif", Font.PLAIN, 13)
        );
    }

    public static void area(JTextArea area) {
        area.setFont(
                new Font("SansSerif", Font.PLAIN, 13)
        );
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
    }

    public static void progress(JProgressBar progress) {
        progress.setStringPainted(true);
        progress.setForeground(BLUE);
    }

    public static void tabs(JTabbedPane tabs) {
        tabs.setFont(
                new Font("SansSerif", Font.BOLD, 13)
        );
    }

    public static JScrollPane scroll(Component component) {
        return new JScrollPane(component);
    }

    public static void textField(JTextField field) {
        field.setFont(
                new Font("SansSerif", Font.PLAIN, 13)
        );
    }

    public static void table(JTable table) {
        table.setRowHeight(32);
        table.setFillsViewportHeight(true);

        table.setFont(
                new Font("SansSerif", Font.PLAIN, 13)
        );

        table.getTableHeader().setFont(
                new Font("SansSerif", Font.BOLD, 13)
        );
    }
}
