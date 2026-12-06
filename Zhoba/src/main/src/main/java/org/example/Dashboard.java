
package org.example;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Pattern;

public class Dashboard extends JFrame {

    public record ProductInput(
            int categoryId,
            String name,
            BigDecimal price,
            int stock
    ) {
    }

    public record CustomerInput(
            String name,
            String email
    ) {
    }

    public record OrderInput(
            int customerId,
            int productId,
            int quantity
    ) {
    }

    private final Controller controller =
            new Controller(this);

    private final CardLayout layout =
            new CardLayout();

    private final JPanel pages =
            new JPanel(layout);

    private final StatisticsPanel statisticsPanel =
            new StatisticsPanel();

    private final JLabel statusLabel =
            new JLabel("Готово");

    private final JLabel statsLabel =
            new JLabel("Статистика загружается...");

    private final DefaultTableModel productModel =
            model(
                    "ID", "Товар", "Категория",
                    "Цена", "Остаток"
            );

    private final DefaultTableModel customerModel =
            model(
                    "ID", "Покупатель", "Email"
            );

    private final DefaultTableModel orderModel =
            model(
                    "ID", "Покупатель", "Статус", "Сумма"
            );

    private final JTable productTable =
            new JTable(productModel);

    private final JTable customerTable =
            new JTable(customerModel);

    private final JTable orderTable =
            new JTable(orderModel);

    private List<ProductDAO.Product> products =
            List.of();

    private List<CustomerDAO.Customer> customers =
            List.of();

    private List<OrderDAO.Order> orders =
            List.of();

    public Dashboard() {

        setTitle(
                "Интернет-магазин комплектующих — Java Swing + PostgreSQL"
        );

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        setSize(1100, 700);

        setMinimumSize(
                new Dimension(850, 540)
        );

        setLocationRelativeTo(null);

        JPanel root =
                new JPanel(new BorderLayout());

        root.setBackground(AppStyle.BG);

        setContentPane(root);

        JPanel sidebar = new JPanel();

        sidebar.setLayout(
                new BoxLayout(
                        sidebar,
                        BoxLayout.Y_AXIS
                )
        );

        sidebar.setBackground(AppStyle.DARK);

        sidebar.setPreferredSize(
                new Dimension(190, 0)
        );

        String[][] menu = {
                {"Товары", "products"},
                {"Покупатели", "customers"},
                {"Заказы", "orders"},
                {"Статистика", "statistics"},
                {"Компоненты", "components"}
        };

        for (String[] item : menu) {

            JButton button =
                    AppStyle.button(item[0]);

            button.setAlignmentX(
                    Component.CENTER_ALIGNMENT
            );

            button.setMaximumSize(
                    new Dimension(175, 44)
            );

            button.addActionListener(
                    e -> layout.show(
                            pages,
                            item[1]
                    )
            );

            sidebar.add(
                    Box.createVerticalStrut(12)
            );

            sidebar.add(button);
        }

        root.add(
                sidebar,
                BorderLayout.WEST
        );

        for (JTable table : new JTable[]{
                productTable,
                customerTable,
                orderTable
        }) {

            AppStyle.table(table);

            table.setSelectionMode(
                    ListSelectionModel.SINGLE_SELECTION
            );
        }

        pages.add(
                tablePage(
                        "Товары",
                        productTable,
                        controller::addProduct,
                        controller::editProduct,
                        controller::deleteProduct
                ),
                "products"
        );

        pages.add(
                tablePage(
                        "Покупатели",
                        customerTable,
                        controller::addCustomer,
                        controller::editCustomer,
                        controller::deleteCustomer
                ),
                "customers"
        );

        pages.add(
                tablePage(
                        "Заказы",
                        orderTable,
                        controller::addOrder,
                        controller::editOrder,
                        controller::deleteOrder
                ),
                "orders"
        );

        pages.add(
                statisticsPanel,
                "statistics"
        );

        pages.add(
                new ComponentsPanel(),
                "components"
        );

        root.add(
                pages,
                BorderLayout.CENTER
        );

        JPanel bottom =
                AppStyle.panel(
                        new BorderLayout()
                );

        bottom.add(
                statusLabel,
                BorderLayout.WEST
        );

        bottom.add(
                statsLabel,
                BorderLayout.EAST
        );

        root.add(
                bottom,
                BorderLayout.SOUTH
        );

        layout.show(pages, "products");

        controller.load();
    }

    private static DefaultTableModel model(
            String... columns
    ) {

        return new DefaultTableModel(
                columns,
                0
        ) {

            @Override
            public boolean isCellEditable(
                    int row,
                    int column
            ) {
                return false;
            }
        };
    }

    private JPanel tablePage(
            String title,
            JTable table,
            Runnable add,
            Runnable edit,
            Runnable delete
    ) {

        JPanel panel =
                new JPanel(
                        new BorderLayout(12, 12)
                );

        panel.setBackground(AppStyle.BG);

        JPanel header =
                AppStyle.panel(
                        new BorderLayout()
                );

        header.add(
                AppStyle.title(title),
                BorderLayout.WEST
        );

        JTextField search =
                new JTextField(18);

        AppStyle.textField(search);

        header.add(
                search,
                BorderLayout.EAST
        );

        TableRowSorter<DefaultTableModel> sorter =
                new TableRowSorter<>(
                        (DefaultTableModel) table.getModel()
                );

        table.setRowSorter(sorter);

        search.getDocument().addDocumentListener(
                new javax.swing.event.DocumentListener() {

                    private void filter() {

                        String text =
                                search.getText().trim();

                        sorter.setRowFilter(
                                text.isEmpty()
                                        ? null
                                        : RowFilter.regexFilter(
                                        "(?i)" +
                                                Pattern.quote(text)
                                )
                        );
                    }

                    @Override
                    public void insertUpdate(
                            javax.swing.event.DocumentEvent e
                    ) {
                        filter();
                    }

                    @Override
                    public void removeUpdate(
                            javax.swing.event.DocumentEvent e
                    ) {
                        filter();
                    }

                    @Override
                    public void changedUpdate(
                            javax.swing.event.DocumentEvent e
                    ) {
                        filter();
                    }
                }
        );

        panel.add(
                header,
                BorderLayout.NORTH
        );

        panel.add(
                AppStyle.scroll(table),
                BorderLayout.CENTER
        );

        JPanel buttons =
                AppStyle.panel(
                        new FlowLayout(
                                FlowLayout.LEFT
                        )
                );

        JButton addButton =
                AppStyle.button("Add");

        JButton editButton =
                AppStyle.button("Edit");

        JButton deleteButton =
                AppStyle.button("Delete");

        JButton refreshButton =
                AppStyle.button("Refresh");

        addButton.addActionListener(
                e -> add.run()
        );

        editButton.addActionListener(
                e -> edit.run()
        );

        deleteButton.addActionListener(
                e -> delete.run()
        );

        refreshButton.addActionListener(
                e -> controller.load()
        );

        buttons.add(addButton);
        buttons.add(editButton);
        buttons.add(deleteButton);
        buttons.add(refreshButton);

        panel.add(
                buttons,
                BorderLayout.SOUTH
        );

        return panel;
    }

    public void render(
            List<ProductDAO.Product> loadedProducts,
            List<CustomerDAO.Customer> loadedCustomers,
            List<OrderDAO.Order> loadedOrders,
            ShopService.Statistics statistics
    ) {

        products =
                List.copyOf(loadedProducts);

        customers =
                List.copyOf(loadedCustomers);

        orders =
                List.copyOf(loadedOrders);

        productModel.setRowCount(0);

        for (ProductDAO.Product product : products) {

            productModel.addRow(
                    new Object[]{
                            product.id(),
                            product.name(),
                            product.category(),
                            product.price(),
                            product.stock()
                    }
            );
        }

        customerModel.setRowCount(0);

        for (CustomerDAO.Customer customer : customers) {

            customerModel.addRow(
                    new Object[]{
                            customer.id(),
                            customer.name(),
                            customer.email()
                    }
            );
        }

        orderModel.setRowCount(0);

        for (OrderDAO.Order order : orders) {

            orderModel.addRow(
                    new Object[]{
                            order.id(),
                            order.customer(),
                            order.status(),
                            order.total()
                    }
            );
        }

        statsLabel.setText(
                "Товаров: " +
                        statistics.totalProducts() +
                        " | Мало на складе: " +
                        statistics.lowStock() +
                        " | Категорий: " +
                        statistics.categories().size()
        );

        statisticsPanel.updateStatistics(
                statistics
        );

        status(
                "Подключено к PostgreSQL. Заказов: " +
                        orders.size()
        );
    }

    public void status(String text) {
        statusLabel.setText(text);
    }

    public void error(String text) {

        status(
                "Ошибка: " + text
        );

        JOptionPane.showMessageDialog(
                this,
                text,
                "Ошибка",
                JOptionPane.ERROR_MESSAGE
        );
    }

    public boolean confirm(String text) {

        return JOptionPane.showConfirmDialog(
                this,
                text,
                "Подтверждение",
                JOptionPane.YES_NO_OPTION
        ) == JOptionPane.YES_OPTION;
    }

    private int selectedId(JTable table) {

        int row =
                table.getSelectedRow();

        if (row < 0) {

            error(
                    "Сначала выберите строку"
            );

            return -1;
        }

        int modelRow =
                table.convertRowIndexToModel(row);

        return (int) table.getModel().getValueAt(
                modelRow,
                0
        );
    }

    public ProductDAO.Product selectedProduct() {

        int id =
                selectedId(productTable);

        return products.stream()
                .filter(p -> p.id() == id)
                .findFirst()
                .orElse(null);
    }

    public CustomerDAO.Customer selectedCustomer() {

        int id =
                selectedId(customerTable);

        return customers.stream()
                .filter(c -> c.id() == id)
                .findFirst()
                .orElse(null);
    }

    public OrderDAO.Order selectedOrder() {

        int id =
                selectedId(orderTable);

        return orders.stream()
                .filter(o -> o.id() == id)
                .findFirst()
                .orElse(null);
    }

    public ProductInput productForm(
            ProductDAO.Product selected,
            List<ProductDAO.Category> categories
    ) {

        if (categories.isEmpty()) {

            error(
                    "Сначала добавьте категории в базу данных"
            );

            return null;
        }

        JComboBox<ProductDAO.Category> category =
                new JComboBox<>(
                        categories.toArray(
                                new ProductDAO.Category[0]
                        )
                );

        JTextField name =
                new JTextField(
                        selected == null
                                ? ""
                                : selected.name()
                );

        JTextField price =
                new JTextField(
                        selected == null
                                ? ""
                                : selected.price().toPlainString()
                );

        JTextField stock =
                new JTextField(
                        selected == null
                                ? "0"
                                : String.valueOf(
                                selected.stock()
                        )
                );

        if (selected != null) {

            for (ProductDAO.Category item : categories) {

                if (item.id() == selected.categoryId()) {

                    category.setSelectedItem(item);

                    break;
                }
            }
        }

        JPanel form = fields(
                "Категория", category,
                "Название", name,
                "Цена", price,
                "Остаток", stock
        );

        while (JOptionPane.showConfirmDialog(
                this,
                form,
                "Товар",
                JOptionPane.OK_CANCEL_OPTION
        ) == JOptionPane.OK_OPTION) {

            try {

                String productName =
                        name.getText().trim();

                BigDecimal amount =
                        new BigDecimal(
                                price.getText()
                                        .trim()
                                        .replace(',', '.')
                        );

                int quantity =
                        Integer.parseInt(
                                stock.getText().trim()
                        );

                if (productName.isBlank()
                        || productName.length() > 150
                        || amount.signum() < 0
                        || amount.scale() > 2
                        || amount.precision()
                        - amount.scale() > 10
                        || quantity < 0) {

                    throw new IllegalArgumentException(
                            "Проверьте название, цену и остаток"
                    );
                }

                ProductDAO.Category selectedCategory =
                        (ProductDAO.Category)
                                category.getSelectedItem();

                if (selectedCategory == null) {
                    throw new IllegalArgumentException(
                            "Выберите категорию"
                    );
                }

                return new ProductInput(
                        selectedCategory.id(),
                        productName,
                        amount,
                        quantity
                );

            } catch (RuntimeException ex) {

                error(
                        "Неверные данные: " +
                                ex.getMessage()
                );
            }
        }

        return null;
    }

    public CustomerInput customerForm(
            CustomerDAO.Customer selected
    ) {

        JTextField name =
                new JTextField(
                        selected == null
                                ? ""
                                : selected.name()
                );

        JTextField email =
                new JTextField(
                        selected == null
                                ? ""
                                : selected.email()
                );

        JPanel form = fields(
                "ФИО", name,
                "Email", email
        );

        while (JOptionPane.showConfirmDialog(
                this,
                form,
                "Покупатель",
                JOptionPane.OK_CANCEL_OPTION
        ) == JOptionPane.OK_OPTION) {

            String customerName =
                    name.getText().trim();

            String customerEmail =
                    email.getText().trim();

            if (!customerName.isBlank()
                    && customerName.length() <= 150
                    && customerEmail.matches(
                    "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"
            )
                    && customerEmail.length() <= 150) {

                return new CustomerInput(
                        customerName,
                        customerEmail
                );
            }

            error(
                    "Укажите ФИО и корректный email"
            );
        }

        return null;
    }

    public OrderInput orderForm() {

        if (customers.isEmpty()
                || products.isEmpty()) {

            error(
                    "Нужны хотя бы один покупатель и товар"
            );

            return null;
        }

        JComboBox<CustomerDAO.Customer> customer =
                new JComboBox<>(
                        customers.toArray(
                                new CustomerDAO.Customer[0]
                        )
                );

        JComboBox<String> product =
                new JComboBox<>();

        for (ProductDAO.Product item : products) {

            product.addItem(
                    item.id() +
                            " — " +
                            item.name() +
                            " (остаток " +
                            item.stock() +
                            ")"
            );
        }

        JSpinner quantity =
                new JSpinner(
                        new SpinnerNumberModel(
                                1,
                                1,
                                100000,
                                1
                        )
                );

        JPanel form = fields(
                "Покупатель", customer,
                "Товар", product,
                "Количество", quantity
        );

        if (JOptionPane.showConfirmDialog(
                this,
                form,
                "Новый заказ",
                JOptionPane.OK_CANCEL_OPTION
        ) != JOptionPane.OK_OPTION) {

            return null;
        }

        CustomerDAO.Customer selectedCustomer =
                (CustomerDAO.Customer)
                        customer.getSelectedItem();

        int productIndex =
                product.getSelectedIndex();

        if (selectedCustomer == null
                || productIndex < 0) {

            error(
                    "Выберите покупателя и товар"
            );

            return null;
        }

        return new OrderInput(
                selectedCustomer.id(),
                products.get(
                        productIndex
                ).id(),
                (Integer) quantity.getValue()
        );
    }

    public String statusForm(String current) {

        JComboBox<String> statuses =
                new JComboBox<>(
                        new String[]{
                                "NEW",
                                "PAID",
                                "CANCELLED"
                        }
                );

        statuses.setSelectedItem(current);

        if (JOptionPane.showConfirmDialog(
                this,
                statuses,
                "Статус заказа",
                JOptionPane.OK_CANCEL_OPTION
        ) == JOptionPane.OK_OPTION) {

            return (String)
                    statuses.getSelectedItem();
        }

        return null;
    }

    private JPanel fields(Object... pairs) {

        JPanel panel =
                AppStyle.panel(
                        new GridLayout(
                                pairs.length / 2,
                                2,
                                10,
                                10
                        )
                );

        for (int i = 0; i < pairs.length; i += 2) {

            panel.add(
                    new JLabel(
                            (String) pairs[i]
                    )
            );

            panel.add(
                    (Component) pairs[i + 1]
            );
        }

        return panel;
    }
}
