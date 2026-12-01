import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReceiptDAO {

    // Receipt Creation

    public void addReceipt(Receipt receipt) throws SQLException {

        // Amount must be positive.
        if (receipt.getAmount() <= 0) {
            System.out.println(
                    "Invalid receipt. Amount must be positive."
            );
            return;
        }

        // Check whether application exists.
        String checkApplication =
                "SELECT app_no FROM applications WHERE app_no = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement checkStmt =
                     conn.prepareStatement(checkApplication)) {

            checkStmt.setString(1, receipt.getAppNo());

            try (ResultSet rs = checkStmt.executeQuery()) {

                if (!rs.next()) {
                    System.out.println(
                            "Cannot create receipt. Application does not exist."
                    );
                    return;
                }
            }
        }

        String query =
                "INSERT INTO payments " +
                        "(rcpt_no, app_no, paydate, amount, paymode) " +
                        "VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, receipt.getRcptNo());
            stmt.setString(2, receipt.getAppNo());
            stmt.setDate(3, Date.valueOf(receipt.getPayDate()));
            stmt.setDouble(4, receipt.getAmount());
            stmt.setString(5, receipt.getPayMode());

            int rows = stmt.executeUpdate();

            if (rows > 0) {
                System.out.println("Receipt successfully recorded.");
            }
        }
    }


    // Read only 1 receipt

    public Receipt getReceipt(String rcptNo) throws SQLException {

        String query =
                "SELECT * FROM payments WHERE rcpt_no = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, rcptNo);

            try (ResultSet rs = stmt.executeQuery()) {

                if (rs.next()) {
                    return createReceiptFromResultSet(rs);
                }
            }
        }

        return null;
    }

    // Read All

    public List<Receipt> getAllReceipts() throws SQLException {

        List<Receipt> receipts = new ArrayList<>();

        String query =
                "SELECT * FROM payments " +
                        "ORDER BY paydate DESC, rcpt_no";

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                receipts.add(createReceiptFromResultSet(rs));
            }
        }

        return receipts;
    }

    // Update

    public void updateReceipt(Receipt receipt) throws SQLException {

        /*
         * APP_NO is deliberately not updated.
         *
         * A correction can fix the receipt itself, but cannot
         * move a real payment to another application.
         */
        String query =
                "UPDATE payments SET " +
                        "paydate = ?, " +
                        "amount = ?, " +
                        "paymode = ? " +
                        "WHERE rcpt_no = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setDate(1, Date.valueOf(receipt.getPayDate()));
            stmt.setDouble(2, receipt.getAmount());
            stmt.setString(3, receipt.getPayMode());
            stmt.setString(4, receipt.getRcptNo());

            int rows = stmt.executeUpdate();

            if (rows > 0) {
                System.out.println("Receipt successfully updated.");
            } else {
                System.out.println("No receipt found.");
            }
        }
    }

    // Deletion Process

    public void deleteReceipt(String rcptNo) throws SQLException {

        /*
         * The specification limits deletion to an erroneous
         * entry that did not represent a valid receipt.
         *
         * Therefore this method should only be used after
         * confirming that the record is erroneous.
         */

        Receipt receipt = getReceipt(rcptNo);

        if (receipt == null) {
            System.out.println("No receipt found.");
            return;
        }

        System.out.println(
                "WARNING: This should only remove a confirmed erroneous receipt."
        );

        String query =
                "DELETE FROM payments WHERE rcpt_no = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, rcptNo);

            int rows = stmt.executeUpdate();

            if (rows > 0) {
                System.out.println("Receipt successfully deleted.");
            }
        }
    }

    // Search

    public List<Receipt> searchReceipts(String keyword)
            throws SQLException {

        List<Receipt> receipts = new ArrayList<>();

        String query =
                "SELECT * FROM payments " +
                        "WHERE rcpt_no LIKE ? " +
                        "OR app_no LIKE ? " +
                        "OR paymode LIKE ? " +
                        "ORDER BY paydate DESC, rcpt_no";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            String searchValue = "%" + keyword + "%";

            stmt.setString(1, searchValue);
            stmt.setString(2, searchValue);
            stmt.setString(3, searchValue);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    receipts.add(createReceiptFromResultSet(rs));
                }
            }
        }

        return receipts;
    }

    // Search via date and method

    public List<Receipt> searchReceipts(
            String keyword,
            LocalDate dateFrom,
            LocalDate dateTo,
            String payMode) throws SQLException {

        List<Receipt> receipts = new ArrayList<>();

        String query =
                "SELECT * FROM payments " +
                        "WHERE (rcpt_no LIKE ? OR app_no LIKE ?) " +
                        "AND (? IS NULL OR paydate >= ?) " +
                        "AND (? IS NULL OR paydate <= ?) " +
                        "AND (? = '' OR paymode = ?) " +
                        "ORDER BY paydate DESC, rcpt_no";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            String searchValue = "%" + keyword + "%";

            stmt.setString(1, searchValue);
            stmt.setString(2, searchValue);

            if (dateFrom == null) {
                stmt.setNull(3, Types.DATE);
                stmt.setNull(4, Types.DATE);
            } else {
                stmt.setDate(3, Date.valueOf(dateFrom));
                stmt.setDate(4, Date.valueOf(dateFrom));
            }

            if (dateTo == null) {
                stmt.setNull(5, Types.DATE);
                stmt.setNull(6, Types.DATE);
            } else {
                stmt.setDate(5, Date.valueOf(dateTo));
                stmt.setDate(6, Date.valueOf(dateTo));
            }

            String mode = payMode == null ? "" : payMode;

            stmt.setString(7, mode);
            stmt.setString(8, mode);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    receipts.add(createReceiptFromResultSet(rs));
                }
            }
        }

        return receipts;
    }

    // Helper

    private Receipt createReceiptFromResultSet(ResultSet rs)
            throws SQLException {

        return new Receipt(
                rs.getString("rcpt_no"),
                rs.getString("app_no"),
                rs.getDate("paydate").toLocalDate(),
                rs.getDouble("amount"),
                rs.getString("paymode")
        );
    }
}
