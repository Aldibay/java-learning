
package org.example;

import java.math.BigDecimal;
import java.sql.*;
import java.util.*;

public class ProductDAO {

    public record Product(
            int id,
            int categoryId,
            String name,
            String category,
            BigDecimal price,
            int stock
    ) {
    }

    public record Category(int id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    public List<Product> getProducts() throws SQLException {
        List<Product> result = new ArrayList<>();

        String sql =
                "SELECT p.id, p.category_id, p.name, " +
                        "c.name AS category, p.price, p.stock " +
                        "FROM public.products p " +
                        "JOIN public.categories c ON c.id=p.category_id " +
                        "ORDER BY p.id";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                result.add(new Product(
                        rs.getInt("id"),
                        rs.getInt("category_id"),
                        rs.getString("name"),
                        rs.getString("category"),
                        rs.getBigDecimal("price"),
                        rs.getInt("stock")
                ));
            }
        }

        return result;
    }

    public List<Category> getCategories() throws SQLException {
        List<Category> result = new ArrayList<>();

        String sql =
                "SELECT id, name FROM public.categories ORDER BY name";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                result.add(new Category(
                        rs.getInt(1),
                        rs.getString(2)
                ));
            }
        }

        return result;
    }

    public void addProduct(
            int categoryId,
            String name,
            BigDecimal price,
            int stock
    ) throws SQLException {

        String sql =
                "INSERT INTO public.products " +
                        "(category_id, name, price, stock) VALUES (?, ?, ?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, categoryId);
            ps.setString(2, name);
            ps.setBigDecimal(3, price);
            ps.setInt(4, stock);
            ps.executeUpdate();
        }
    }

    public void updateProduct(
            int id,
            int categoryId,
            String name,
            BigDecimal price,
            int stock
    ) throws SQLException {

        String sql =
                "UPDATE public.products " +
                        "SET category_id=?, name=?, price=?, stock=? " +
                        "WHERE id=?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, categoryId);
            ps.setString(2, name);
            ps.setBigDecimal(3, price);
            ps.setInt(4, stock);
            ps.setInt(5, id);

            if (ps.executeUpdate() == 0) {
                throw new SQLException("Товар не найден");
            }
        }
    }

    public void deleteProduct(int id) throws SQLException {
        String sql =
                "DELETE FROM public.products WHERE id=?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);

            if (ps.executeUpdate() == 0) {
                throw new SQLException("Товар не найден");
            }
        }
    }
}
