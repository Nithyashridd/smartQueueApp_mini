import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

class Token {
    int tokenId;
    String tokenNumber;
    int customerId;
    String customerName;
    String customerType;
    String status;
    Timestamp createdAt;
    Timestamp startedAt;
    Timestamp completedAt;

    public Token(int tokenId, String tokenNumber, int customerId,
                 String customerName, String customerType, String status,
                 Timestamp createdAt, Timestamp startedAt, Timestamp completedAt) {
        this.tokenId = tokenId;
        this.tokenNumber = tokenNumber;
        this.customerId = customerId;
        this.customerName = customerName;
        this.customerType = customerType;
        this.status = status;
        this.createdAt = createdAt;
        this.startedAt = startedAt;
        this.completedAt = completedAt;
    }
}

public class TokenDAO {

    // Generate token like N001 / P002 based on customer type
    private String generateTokenNumber(Connection conn, String customerType) throws SQLException {
        String prefix = customerType.equalsIgnoreCase("PRIORITY") ? "P" : "N";

        String sql = "SELECT token_number FROM tokens t " +
                     "JOIN customers c ON t.customer_id = c.customer_id " +
                     "WHERE c.customer_type = ? " +
                     "ORDER BY t.token_id DESC LIMIT 1";

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, customerType.toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                int nextNumber = 1;
                if (rs.next()) {
                    String lastToken = rs.getString("token_number"); // e.g., P005
                    if (lastToken != null && lastToken.length() > 1) {
                        String numPart = lastToken.substring(1); // "005"
                        try {
                            int num = Integer.parseInt(numPart);
                            nextNumber = num + 1;
                        } catch (NumberFormatException ignored) {}
                    }
                }
                return String.format("%s%03d", prefix, nextNumber);
            }
        }
    }

    // 1️⃣ Create token for existing customer_id
    public void createToken(int customerId, String customerType) {
        String type = customerType.equalsIgnoreCase("PRIORITY") ? "PRIORITY" : "NORMAL";

        try (Connection conn = DBConnection.getConnection()) {

            String tokenNumber = generateTokenNumber(conn, type);
            LocalDateTime now = LocalDateTime.now();

            String sql = "INSERT INTO tokens " +
                    "(token_number, customer_id, status, created_at) " +
                    "VALUES (?, ?, 'WAITING', ?)";

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, tokenNumber);
                ps.setInt(2, customerId);
                ps.setTimestamp(3, Timestamp.valueOf(now));

                int rows = ps.executeUpdate();
                if (rows > 0) {
                    System.out.println("✅ Token created successfully. Token No: " + tokenNumber);
                } else {
                    System.out.println("❌ Failed to create token.");
                }
            }

        } catch (SQLException e) {
            System.out.println("Error while creating token: " + e.getMessage());
        }
    }

    // Map result → Token object
    private Token mapToken(ResultSet rs) throws SQLException {
        return new Token(
                rs.getInt("token_id"),
                rs.getString("token_number"),
                rs.getInt("customer_id"),
                rs.getString("customer_name"),
                rs.getString("customer_type"),
                rs.getString("status"),
                rs.getTimestamp("created_at"),
                rs.getTimestamp("started_at"),
                rs.getTimestamp("completed_at")
        );
    }

    // 2️⃣ List waiting tokens (PRIORITY first, then NORMAL)
    public List<Token> getWaitingTokens() {
        List<Token> list = new ArrayList<>();

        String sql = "SELECT t.*, c.customer_name, c.customer_type " +
                "FROM tokens t " +
                "JOIN customers c ON t.customer_id = c.customer_id " +
                "WHERE t.status = 'WAITING' " +
                "ORDER BY (CASE WHEN c.customer_type = 'PRIORITY' THEN 0 ELSE 1 END), " +
                "t.created_at ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapToken(rs));
            }

        } catch (SQLException e) {
            System.out.println("Error while fetching waiting tokens: " + e.getMessage());
        }

        return list;
    }

    // 3️⃣ Get next waiting token
    public Token getNextWaitingToken() {
        String sql = "SELECT t.*, c.customer_name, c.customer_type " +
                "FROM tokens t " +
                "JOIN customers c ON t.customer_id = c.customer_id " +
                "WHERE t.status = 'WAITING' " +
                "ORDER BY (CASE WHEN c.customer_type = 'PRIORITY' THEN 0 ELSE 1 END), " +
                "t.created_at ASC LIMIT 1";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return mapToken(rs);
            }

        } catch (SQLException e) {
            System.out.println("Error while fetching next token: " + e.getMessage());
        }
        return null;
    }

    // 4️⃣ Mark token as SERVING
    public void markTokenServing(int tokenId) {
        String sql = "UPDATE tokens SET status = 'SERVING', started_at = ? WHERE token_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setInt(2, tokenId);

            int rows = ps.executeUpdate();
            if (rows > 0) {
                System.out.println("📢 Token " + tokenId + " is now SERVING.");
            } else {
                System.out.println("No token updated. Check token ID.");
            }

        } catch (SQLException e) {
            System.out.println("Error while marking token serving: " + e.getMessage());
        }
    }

    // 5️⃣ Get current SERVING token
    public Token getCurrentServingToken() {
        String sql = "SELECT t.*, c.customer_name, c.customer_type " +
                "FROM tokens t " +
                "JOIN customers c ON t.customer_id = c.customer_id " +
                "WHERE t.status = 'SERVING' " +
                "ORDER BY t.started_at ASC LIMIT 1";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return mapToken(rs);
            }

        } catch (SQLException e) {
            System.out.println("Error while fetching serving token: " + e.getMessage());
        }
        return null;
    }

    // 6️⃣ Mark SERVING token as COMPLETED
    public void markTokenCompleted(int tokenId) {
        String sql = "UPDATE tokens SET status = 'COMPLETED', completed_at = ? WHERE token_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            ps.setInt(2, tokenId);

            int rows = ps.executeUpdate();
            if (rows > 0) {
                System.out.println("✅ Token " + tokenId + " marked as COMPLETED.");
            } else {
                System.out.println("No token updated. Check token ID.");
            }

        } catch (SQLException e) {
            System.out.println("Error while marking token completed: " + e.getMessage());
        }
    }

    // 7️⃣ Today's report
    public void printTodayReport() {
        String sql = "SELECT t.*, c.customer_name, c.customer_type " +
                     "FROM tokens t " +
                     "JOIN customers c ON t.customer_id = c.customer_id " +
                     "WHERE DATE(t.created_at) = CURDATE() " +
                     "ORDER BY t.created_at ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            System.out.println("\n===== TODAY'S TOKENS =====");
            System.out.printf("%-5s %-8s %-15s %-10s %-12s %-20s%n",
                    "ID", "Token", "Name", "Type", "Status", "Created At");

            while (rs.next()) {
                Token t = mapToken(rs);
                System.out.printf("%-5d %-8s %-15s %-10s %-12s %-20s%n",
                        t.tokenId,
                        t.tokenNumber,
                        t.customerName,
                        t.customerType,
                        t.status,
                        t.createdAt != null ? t.createdAt.toString() : "-");
            }

        } catch (SQLException e) {
            System.out.println("Error while fetching report: " + e.getMessage());
        }
    }
}
