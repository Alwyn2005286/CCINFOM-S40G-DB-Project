import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles decision-reporting queries across APPLICATIONS, LOCALITIES, and SUBMISSIONS.
 */
public class DecisionReportDAO {
    private Connection conn;

    // Constructor
    public DecisionReportDAO(Connection conn) {
        this.conn = conn;
    }

    // Returns summary rows grouped by locality, application kind, and decision status
    public List<String> getDecisionSummary() throws SQLException {
        String sql = """
            SELECT ap.loccode, l.locname, ap.appkind, ap.appstat,
                   COUNT(*) AS total_apps,
                   ROUND(AVG(DATEDIFF(ap.decdate, ap.appdate)), 1) AS avg_days,
                   SUM(CASE WHEN s.open_docs > 0 THEN 1 ELSE 0 END) AS with_open_docs
            FROM applications ap
            INNER JOIN localities l ON ap.loccode = l.loccode
            LEFT JOIN (
                SELECT app_no, SUM(CASE WHEN review <> 'Accepted' THEN 1 ELSE 0 END) AS open_docs
                FROM submissions GROUP BY app_no
            ) s ON ap.app_no = s.app_no
            GROUP BY ap.loccode, l.locname, ap.appkind, ap.appstat
            ORDER BY ap.loccode, ap.appkind, ap.appstat
            """;

        List<String> rows = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(String.format("%s (%s) | %s | %s | Count: %d | Avg Days: %s | Open Docs: %d",
                    rs.getString("loccode"),
                    rs.getString("locname"),
                    rs.getString("appkind"),
                    rs.getString("appstat"),
                    rs.getInt("total_apps"),
                    rs.getString("avg_days"),
                    rs.getInt("with_open_docs")));
            }
        }
        return rows;
    }
}
