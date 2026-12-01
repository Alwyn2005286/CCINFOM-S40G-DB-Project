import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReceiptPermitReportDAO {


    /**
     * Report 4:
     * Receipted Amounts by Application Kind and Payment Method
     *
     * dateFrom/dateTo:
     *     Actual receipt date (PAYDATE)
     *
     * appKind:
     *     Blank = all application kinds
     *
     * payMode:
     *     Blank = all payment methods
     *
     * locCode:
     *     Blank = all application-time localities
     *
     * minimumTotal:
     *     Minimum total receipted amount
     */
    public List<ReceiptPermitReport> generateReport(
            LocalDate dateFrom,
            LocalDate dateTo,
            String appKind,
            String payMode,
            String locCode,
            double minimumTotal) throws SQLException {

        List<ReceiptPermitReport> report = new ArrayList<>();

        if (dateFrom == null || dateTo == null) {
            throw new IllegalArgumentException(
                    "Receipt date range is required."
            );
        }

        if (dateFrom.isAfter(dateTo)) {
            throw new IllegalArgumentException(
                    "Start date cannot be later than end date."
            );
        }

        if (minimumTotal < 0) {
            throw new IllegalArgumentException(
                    "Minimum total cannot be negative."
            );
        }

        String query =
                "SELECT " +
                        "a.appkind, " +
                        "p.paymode, " +
                        "COUNT(p.rcpt_no) AS receipt_count, " +
                        "COUNT(DISTINCT p.app_no) AS distinct_applications, " +
                        "SUM(p.amount) AS total_receipted_pesos " +

                        "FROM payments p " +

                        "JOIN applications a " +
                        "ON p.app_no = a.app_no " +

                        "WHERE p.paydate >= ? " +
                        "AND p.paydate <= ? " +

                        "AND (? = '' OR a.appkind = ?) " +

                        "AND (? = '' OR p.paymode = ?) " +

                        "AND (? = '' OR a.loccode = ?) " +

                        "GROUP BY a.appkind, p.paymode " +

                        "HAVING SUM(p.amount) >= ? " +

                        "ORDER BY total_receipted_pesos DESC, " +
                        "a.appkind, " +
                        "p.paymode";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            int i = 1;

            // Receipt date range
            stmt.setDate(i++, Date.valueOf(dateFrom));
            stmt.setDate(i++, Date.valueOf(dateTo));

            // Application kind
            String kind = appKind == null ? "" : appKind;
            stmt.setString(i++, kind);
            stmt.setString(i++, kind);

            // Payment method
            String mode = payMode == null ? "" : payMode;
            stmt.setString(i++, mode);
            stmt.setString(i++, mode);

            // Application-time locality
            String locality = locCode == null ? "" : locCode;
            stmt.setString(i++, locality);
            stmt.setString(i++, locality);

            // Minimum total
            stmt.setDouble(i++, minimumTotal);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {

                    ReceiptPermitReport row = new ReceiptPermitReport(
                            rs.getString("appkind"),
                            rs.getString("paymode"),
                            rs.getInt("receipt_count"),
                            rs.getInt("distinct_applications"),
                            rs.getDouble("total_receipted_pesos")
                    );

                    report.add(row);
                }
            }
        }

        return report;
    }
}
