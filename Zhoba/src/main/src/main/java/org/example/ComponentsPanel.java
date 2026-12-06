
package org.example;

import javax.swing.*;
import java.awt.*;

public class ComponentsPanel extends JPanel {

    private final JComboBox<String> category =
            new JComboBox<>(new String[]{
                    "Процессоры",
                    "Видеокарты",
                    "Оперативная память",
                    "SSD",
                    "Другие"
            });

    private final JCheckBox delivery =
            new JCheckBox("Нужна доставка");

    private final JRadioButton retail =
            new JRadioButton("Розница", true);

    private final JRadioButton wholesale =
            new JRadioButton("Опт");

    private final JSpinner quantity =
            new JSpinner(
                    new SpinnerNumberModel(1, 1, 100, 1)
            );

    private final JTextArea notes =
            new JTextArea(4, 20);

    private final JProgressBar progress =
            new JProgressBar(0, 100);

    public ComponentsPanel() {
        setLayout(new BorderLayout(10, 10));
        setBackground(AppStyle.BG);

        add(
                AppStyle.title(
                        "Параметры покупки — компоненты Swing"
                ),
                BorderLayout.NORTH
        );

        JTabbedPane tabs = new JTabbedPane();

        JPanel options = AppStyle.panel(
                new GridLayout(5, 2, 10, 10)
        );

        ButtonGroup group = new ButtonGroup();
        group.add(retail);
        group.add(wholesale);

        options.add(new JLabel("Категория:"));
        options.add(category);

        options.add(new JLabel("Доставка:"));
        options.add(delivery);

        options.add(new JLabel("Тип заказа:"));

        JPanel radios = new JPanel(
                new FlowLayout(FlowLayout.LEFT)
        );

        radios.setOpaque(false);
        radios.add(retail);
        radios.add(wholesale);

        options.add(radios);

        options.add(new JLabel("Количество:"));
        options.add(quantity);

        options.add(new JLabel("Проверка:"));

        AppStyle.combo(category);
        AppStyle.check(delivery);
        AppStyle.radio(retail);
        AppStyle.radio(wholesale);
        AppStyle.spinner(quantity);
        AppStyle.area(notes);
        AppStyle.progress(progress);
        AppStyle.tabs(tabs);

        progress.setValue(70);

        options.add(progress);

        tabs.addTab("Параметры", options);
        tabs.addTab(
                "Комментарий",
                AppStyle.scroll(notes)
        );

        add(tabs, BorderLayout.CENTER);

        JButton submit = AppStyle.button("Submit");

        submit.addActionListener(e -> {
            String message =
                    "Категория: " + category.getSelectedItem() +
                            "\nДоставка: " +
                            (delivery.isSelected() ? "Да" : "Нет") +
                            "\nТип заказа: " +
                            (retail.isSelected() ? "Розница" : "Опт") +
                            "\nКоличество: " + quantity.getValue() +
                            "\nКомментарий: " + notes.getText() +
                            "\nПрогресс: " + progress.getValue() + "%";

            JOptionPane.showMessageDialog(
                    this,
                    message,
                    "Результат Submit",
                    JOptionPane.INFORMATION_MESSAGE
            );
        });

        JPanel footer = new JPanel(
                new FlowLayout(FlowLayout.RIGHT)
        );

        footer.setOpaque(false);
        footer.add(submit);

        add(footer, BorderLayout.SOUTH);
    }
}
