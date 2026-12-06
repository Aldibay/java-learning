
package org.example;

import javax.swing.SwingUtilities;
import java.sql.SQLException;
import java.util.List;

public class Controller {

    private final Dashboard view;
    private final ProductDAO products = new ProductDAO();
    private final CustomerDAO customers = new CustomerDAO();
    private final OrderDAO orders = new OrderDAO();
    private final ShopService service = new ShopService();

    public Controller(Dashboard view) {
        this.view = view;
    }

    public void load() {
        view.status("Загрузка из PostgreSQL...");

        Runnable task = () -> {
            try {
                List<ProductDAO.Product> p =
                        products.getProducts();

                List<CustomerDAO.Customer> c =
                        customers.getAll();

                List<OrderDAO.Order> o =
                        orders.getAll();

                ShopService.Statistics stats =
                        service.calculate(p);

                SwingUtilities.invokeLater(
                        () -> view.render(p, c, o, stats)
                );

            } catch (SQLException e) {
                SwingUtilities.invokeLater(
                        () -> view.error(e.getMessage())
                );
            }
        };

        new Thread(task, "shop-db-loader").start();
    }

    public void addProduct() {
        try {
            Dashboard.ProductInput in = view.productForm(
                    null,
                    products.getCategories()
            );

            if (in != null) {
                products.addProduct(
                        in.categoryId(),
                        in.name(),
                        in.price(),
                        in.stock()
                );
                load();
            }

        } catch (SQLException e) {
            view.error(e.getMessage());
        }
    }

    public void editProduct() {
        ProductDAO.Product selected = view.selectedProduct();

        if (selected == null) {
            return;
        }

        try {
            Dashboard.ProductInput in = view.productForm(
                    selected,
                    products.getCategories()
            );

            if (in != null) {
                products.updateProduct(
                        selected.id(),
                        in.categoryId(),
                        in.name(),
                        in.price(),
                        in.stock()
                );
                load();
            }

        } catch (SQLException e) {
            view.error(e.getMessage());
        }
    }

    public void deleteProduct() {
        ProductDAO.Product product = view.selectedProduct();

        if (product == null
                || !view.confirm(
                "Удалить товар «" + product.name() + "»?"
        )) {
            return;
        }

        try {
            products.deleteProduct(product.id());
            load();

        } catch (SQLException e) {
            view.error(e.getMessage());
        }
    }

    public void addCustomer() {
        Dashboard.CustomerInput in =
                view.customerForm(null);

        if (in == null) {
            return;
        }

        try {
            customers.add(in.name(), in.email());
            load();

        } catch (SQLException e) {
            view.error(e.getMessage());
        }
    }

    public void editCustomer() {
        CustomerDAO.Customer customer =
                view.selectedCustomer();

        if (customer == null) {
            return;
        }

        Dashboard.CustomerInput in =
                view.customerForm(customer);

        if (in == null) {
            return;
        }

        try {
            customers.edit(
                    customer.id(),
                    in.name(),
                    in.email()
            );
            load();

        } catch (SQLException e) {
            view.error(e.getMessage());
        }
    }

    public void deleteCustomer() {
        CustomerDAO.Customer customer =
                view.selectedCustomer();

        if (customer == null
                || !view.confirm(
                "Удалить покупателя «" + customer.name() + "»?"
        )) {
            return;
        }

        try {
            customers.delete(customer.id());
            load();

        } catch (SQLException e) {
            view.error(e.getMessage());
        }
    }

    public void addOrder() {
        Dashboard.OrderInput in = view.orderForm();

        if (in == null) {
            return;
        }

        try {
            orders.create(
                    in.customerId(),
                    in.productId(),
                    in.quantity()
            );
            load();

        } catch (SQLException e) {
            view.error(e.getMessage());
        }
    }

    public void editOrder() {
        OrderDAO.Order order = view.selectedOrder();

        if (order == null) {
            return;
        }

        String status = view.statusForm(order.status());

        if (status == null) {
            return;
        }

        try {
            orders.changeStatus(order.id(), status);
            load();

        } catch (SQLException e) {
            view.error(e.getMessage());
        }
    }

    public void deleteOrder() {
        OrderDAO.Order order = view.selectedOrder();

        if (order == null
                || !view.confirm(
                "Удалить заказ №" + order.id() + "?"
        )) {
            return;
        }

        try {
            orders.delete(order.id());
            load();

        } catch (SQLException e) {
            view.error(e.getMessage());
        }
    }
}
