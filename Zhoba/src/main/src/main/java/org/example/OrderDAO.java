
package org.example;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

public class OrderDAO {

    public record Order(
            int id,
            int customerId,
            String customer,
            String status,
            BigDecimal total
    ) {
    }

    public List<Order> getAll() throws SQLException {
        List<Order> result = new ArrayList<>();

        String sql =
                "SELECT o.id, o.customer_id, c.full_name, o.status, " +
                        "COALESCE(SUM(i.quantity*i.unit_price),0) AS total " +
                        "FROM public.orders o " +
                        "JOIN public.customers c ON c.id=o.customer_id " +
                        "LEFT JOIN public.order_items i ON i.order_id=o.id " +
                        "GROUP BY o.id,o.customer_id,c.full_name,o.status " +
                        "ORDER BY o.id DESC";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                result.add(new Order(
                        rs.getInt(1),
                        rs.getInt(2),
                        rs.getString(3),
                        rs.getString(4),
                        rs.getBigDecimal(5)
                ));
            }
        }

        return result;
    }

    public void create(
            int customerId,
            int productId,
            int quantity
    ) throws SQLException {

        if (quantity <= 0) {
            throw new SQLException(
                    "Количество должно быть положительным"
            );
        }

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);

            try {
                BigDecimal price;

                String checkSql =
                        "SELECT price,stock FROM public.products " +
                                "WHERE id=? FOR UPDATE";

                try (PreparedStatement ps =
                             con.prepareStatement(checkSql)) {

                    ps.setInt(1, productId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Товар не найден");
                        }

                        if (rs.getInt("stock") < quantity) {
                            throw new SQLException(
                                    "Недостаточно товара на складе"
                            );
                        }

                        price = rs.getBigDecimal("price");
                    }
                }

                int orderId;

                String orderSql =
                        "INSERT INTO public.orders(customer_id,status) " +
                                "VALUES(?,'NEW') RETURNING id";

                try (PreparedStatement ps =
                             con.prepareStatement(orderSql)) {

                    ps.setInt(1, customerId);

                    try (ResultSet rs = ps.executeQuery()) {
                        rs.next();
                        orderId = rs.getInt(1);
                    }
                }

                String itemSql =
                        "INSERT INTO public.order_items " +
                                "(order_id,product_id,quantity,unit_price) " +
                                "VALUES(?,?,?,?)";

                try (PreparedStatement ps =
                             con.prepareStatement(itemSql)) {

                    ps.setInt(1, orderId);
                    ps.setInt(2, productId);
                    ps.setInt(3, quantity);
                    ps.setBigDecimal(4, price);
                    ps.executeUpdate();
                }

                String stockSql =
                        "UPDATE public.products " +
                                "SET stock=stock-? WHERE id=?";

                try (PreparedStatement ps =
                             con.prepareStatement(stockSql)) {

                    ps.setInt(1, quantity);
                    ps.setInt(2, productId);
                    ps.executeUpdate();
                }

                con.commit();

            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    public void changeStatus(
            int orderId,
            String status
    ) throws SQLException {

        if (!Set.of("NEW", "PAID", "CANCELLED").contains(status)) {
            throw new SQLException("Неверный статус");
        }

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);

            try {
                String oldStatus;

                String checkSql =
                        "SELECT status FROM public.orders " +
                                "WHERE id=? FOR UPDATE";

                try (PreparedStatement ps =
                             con.prepareStatement(checkSql)) {

                    ps.setInt(1, orderId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Заказ не найден");
                        }

                        oldStatus = rs.getString(1);
                    }
                }

                if ("CANCELLED".equals(oldStatus)
                        && !"CANCELLED".equals(status)) {
                    throw new SQLException(
                            "Отменённый заказ нельзя восстановить"
                    );
                }

                if (!"CANCELLED".equals(oldStatus)
                        && "CANCELLED".equals(status)) {
                    restoreStock(con, orderId);
                }

                String sql =
                        "UPDATE public.orders SET status=? WHERE id=?";

                try (PreparedStatement ps =
                             con.prepareStatement(sql)) {

                    ps.setString(1, status);
                    ps.setInt(2, orderId);
                    ps.executeUpdate();
                }

                con.commit();

            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    public void delete(int orderId) throws SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);

            try {
                String status;

                String checkSql =
                        "SELECT status FROM public.orders " +
                                "WHERE id=? FOR UPDATE";

                try (PreparedStatement ps =
                             con.prepareStatement(checkSql)) {

                    ps.setInt(1, orderId);

                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Заказ не найден");
                        }

                        status = rs.getString(1);
                    }
                }

                if (!"CANCELLED".equals(status)) {
                    restoreStock(con, orderId);
                }

                String sql =
                        "DELETE FROM public.orders WHERE id=?";

                try (PreparedStatement ps =
                             con.prepareStatement(sql)) {

                    ps.setInt(1, orderId);
                    ps.executeUpdate();
                }

                con.commit();

            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    private void restoreStock(
            Connection con,
            int orderId
    ) throws SQLException {

        String sql =
                "UPDATE public.products p " +
                        "SET stock=p.stock+i.quantity " +
                        "FROM public.order_items i " +
                        "WHERE i.order_id=? AND i.product_id=p.id";

        try (PreparedStatement ps =
                     con.prepareStatement(sql)) {

            ps.setInt(1, orderId);
            ps.executeUpdate();
        }
    }
}
