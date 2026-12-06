
package org.example;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.Map;
import java.util.Set;

public class StatisticsPanel extends JPanel {

    private final JLabel totalLabel =
            new JLabel("Всего товаров: 0");

    private final JLabel lowStockLabel =
            new JLabel("Мало на складе: 0");

    private final JLabel categoriesLabel =
            new JLabel("Категорий: 0");

    private final DefaultTableModel model =
            new DefaultTableModel(
                    new String[]{
                            "Категория",
                            "Количество товаров"
                    }, 0
            ) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

    private final JTable table = new JTable(model);

    public StatisticsPanel() {
        setLayout(new BorderLayout(15, 15));
        setBackground(AppStyle.BG);
        setBorder(new EmptyBorder(20, 20, 20, 20));

        add(
                AppStyle.title("Статистика интернет-магазина"),
                BorderLayout.NORTH
        );

        JPanel center = new JPanel(new BorderLayout(15, 15));
        center.setOpaque(false);

        JPanel cards = AppStyle.panel(
                new GridLayout(1, 3, 15, 15)
        );

        styleLabel(totalLabel);
        styleLabel(lowStockLabel);
        styleLabel(categoriesLabel);

        cards.add(totalLabel);
        cards.add(lowStockLabel);
        cards.add(categoriesLabel);

        center.add(cards, BorderLayout.NORTH);

        AppStyle.table(table);

        center.add(
                AppStyle.scroll(table),
                BorderLayout.CENTER
        );

        add(center, BorderLayout.CENTER);

        JLabel description = new JLabel(
                "Статистика рассчитывается с помощью List, Map и Set"
        );

        description.setForeground(AppStyle.TEXT);
        description.setFont(
                new Font("SansSerif", Font.PLAIN, 13)
        );

        add(description, BorderLayout.SOUTH);
    }

    private void styleLabel(JLabel label) {
        label.setFont(
                new Font("SansSerif", Font.BOLD, 16)
        );

        label.setForeground(AppStyle.TEXT);
        label.setHorizontalAlignment(SwingConstants.CENTER);
    }

    public void updateStatistics(
            ShopService.Statistics statistics
    ) {
        totalLabel.setText(
                "Всего товаров: " + statistics.totalProducts()
        );

        lowStockLabel.setText(
                "Мало на складе: " + statistics.lowStock()
        );

        Set<String> categories = statistics.categories();

        categoriesLabel.setText(
                "Категорий: " + categories.size()
        );

        model.setRowCount(0);

        Map<String, Integer> categoryCounts =
                statistics.productsByCategory();

        for (Map.Entry<String, Integer> entry
                : categoryCounts.entrySet()) {

            model.addRow(new Object[]{
                    entry.getKey(),
                    entry.getValue()
            });
        }
    }
}
