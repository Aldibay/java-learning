
package org.example;

import java.sql.*;
import java.util.*;

public class CustomerDAO {

    public record Customer(int id, String name, String email) {
        @Override
        public String toString() {
            return id + " — " + name;
        }
    }

    public List<Customer> getAll() throws SQLException {
        List<Customer> result = new ArrayList<>();

        String sql =
                "SELECT id, full_name, email " +
                        "FROM public.customers ORDER BY id";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                result.add(new Customer(
                        rs.getInt(1),
                        rs.getString(2),
                        rs.getString(3)
                ));
            }
        }

        return result;
    }

    public void add(String name, String email)
            throws SQLException {

        String sql =
                "INSERT INTO public.customers " +
                        "(full_name, email) VALUES (?, ?)";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, name);
            ps.setString(2, email);
            ps.executeUpdate();
        }
    }

    public void edit(int id, String name, String email)
            throws SQLException {

        String sql =
                "UPDATE public.customers " +
                        "SET full_name=?, email=? WHERE id=?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, name);
            ps.setString(2, email);
            ps.setInt(3, id);

            if (ps.executeUpdate() == 0) {
                throw new SQLException("Покупатель не найден");
            }
        }
    }

    public void delete(int id) throws SQLException {
        String sql =
                "DELETE FROM public.customers WHERE id=?";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);

            if (ps.executeUpdate() == 0) {
                throw new SQLException("Покупатель не найден");
            }
        }
    }
}
