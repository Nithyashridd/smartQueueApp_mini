import java.sql.*;
import java.time.LocalDateTime;

class Customer {
    int customerId;
    String name;
    String type; // NORMAL / PRIORITY
    Timestamp createdAt;

    public Customer(int customerId, String name, String type, Timestamp createdAt) {
        this.customerId = customerId;
        this.name = name;
        this.type = type;
        this.createdAt = createdAt;
    }
}

public class CustomerDAO {

    // Insert customer and return generated customer_id
    public int addCustomer(String name, String type) {
        String sql = "INSERT INTO customers (customer_name, customer_type, created_at) " +
                     "VALUES (?, ?, ?)";
        int generatedId = -1;

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, name);
            ps.setString(2, type.toUpperCase());
            ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));

            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        generatedId = rs.getInt(1);
                    }
                }
                System.out.println("✅ Customer added. ID = " + generatedId);
            } else {
                System.out.println("❌ Failed to add customer.");
            }

        } catch (SQLException e) {
            System.out.println("Error while adding customer: " + e.getMessage());
        }

        return generatedId;
    }

    // Optional: view all customers (for debugging / report)
    public void viewAllCustomers() {
        String sql = "SELECT * FROM customers ORDER BY customer_id";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n===== CUSTOMERS =====");
            System.out.printf("%-5s %-15s %-10s %-20s%n",
                    "ID", "Name", "Type", "Created At");

            while (rs.next()) {
                int id = rs.getInt("customer_id");
                String name = rs.getString("customer_name");
                String type = rs.getString("customer_type");
                Timestamp created = rs.getTimestamp("created_at");

                System.out.printf("%-5d %-15s %-10s %-20s%n",
                        id, name, type, created != null ? created.toString() : "-");
            }

        } catch (SQLException e) {
            System.out.println("Error while fetching customers: " + e.getMessage());
        }
    }
}
