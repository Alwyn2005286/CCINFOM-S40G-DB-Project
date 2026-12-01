package org.example;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Report 3: Application Workload by Locality, Kind, and State
 */
public class DecisionReportDAO {
    private final Connection externalConn;

    /**
     * Default constructor that obtains connections via DBConnection.getConnection(),
     * matching the connection pattern used across the project's other DAOs.
     */
    public DecisionReportDAO() {
        this.externalConn = null;
    }

    /**
     * Optional constructor accepting an externally managed Connection
     * (for shared transactions or unit testing).
     */
    public DecisionReportDAO(Connection conn) {
        this.externalConn = conn;
    }

    private Connection acquireConnection() throws SQLException {
        return externalConn != null ? externalConn : DBConnection.getConnection();
    }

    private void releaseConnection(Connection conn) {
        if (externalConn == null && conn != null) {
            try {
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }

    public static class WorkloadRow {
        public final String locCode;
        public final String locName;
        public final String appKind;
        public final String appStat;
        public final int applicationCount;
        public final int distinctApplicants;
        public final int distinctFirearms;

        public WorkloadRow(String locCode, String locName, String appKind, String appStat,
                           int applicationCount, int distinctApplicants, int distinctFirearms) {
            this.locCode = locCode;
            this.locName = locName;
            this.appKind = appKind;
            this.appStat = appStat;
            this.applicationCount = applicationCount;
            this.distinctApplicants = distinctApplicants;
            this.distinctFirearms = distinctFirearms;
        }
    }

    public static class Report3Output {
        public final String title = "Report 3: Application Workload by Locality, Kind, and State";
        public final String owner = "Member 3";
        public final String dateBasis = "Application Date (APPDATE)";
        public final LocalDate firstDate;
        public final LocalDate lastDate;
        public final String filterLocCode;
        public final String filterAppKind;
        public final String filterAppStat;
        public final int minGroupCount;
        public final List<WorkloadRow> rows;
        public final String message;
        public final String disclaimer =
            "Note: A group in the Approved state is not a count of issued permit documents, "
            + "and current application states do not reconstruct states at the end of the selected period.";

        public Report3Output(LocalDate firstDate, LocalDate lastDate, String filterLocCode,
                             String filterAppKind, String filterAppStat, int minGroupCount,
                             List<WorkloadRow> rows) {
            this.firstDate = firstDate;
            this.lastDate = lastDate;
            this.filterLocCode = isBlank(filterLocCode) ? "All" : filterLocCode.trim();
            this.filterAppKind = isBlank(filterAppKind) ? "All" : filterAppKind.trim();
            this.filterAppStat = isBlank(filterAppStat) ? "All" : filterAppStat.trim();
            this.minGroupCount = minGroupCount;
            this.rows = rows;
            this.message = rows.isEmpty()
                ? "No application groups matched the selected date range, filters, and minimum count."
                : "Showing " + rows.size() + " qualifying group(s).";
        }
    }

    // Executes Report 3 with inclusive dates, optional filters, and nonnegative minimum count
    public Report3Output getApplicationWorkloadReport(
            LocalDate firstDate, LocalDate lastDate,
            String locCode, String appKind, String appStat,
            int minGroupCount) throws SQLException {

        if (firstDate == null || lastDate == null) {
            throw new IllegalArgumentException("Both start date and end date are required.");
        }
        if (firstDate.isAfter(lastDate)) {
            throw new IllegalArgumentException("Start date cannot be later than end date.");
        }
        if (minGroupCount < 0) {
            throw new IllegalArgumentException("Minimum group count must be a nonnegative whole number.");
        }

        StringBuilder sql = new StringBuilder("""
            SELECT ap.loccode,
                   l.locname,
                   ap.appkind,
                   ap.appstat,
                   COUNT(*) AS application_count,
                   COUNT(DISTINCT ap.appl_no) AS distinct_applicants,
                   COUNT(DISTINCT ap.gun_no) AS distinct_firearms
            FROM applications ap
            INNER JOIN localities l ON ap.loccode = l.loccode
            WHERE ap.appdate BETWEEN ? AND ?
            """);

        List<Object> params = new ArrayList<>();
        params.add(Date.valueOf(firstDate));
        params.add(Date.valueOf(lastDate));

        if (!isBlank(locCode)) {
            sql.append(" AND ap.loccode = ?");
            params.add(locCode.trim());
        }
        if (!isBlank(appKind)) {
            sql.append(" AND ap.appkind = ?");
            params.add(appKind.trim());
        }
        if (!isBlank(appStat)) {
            sql.append(" AND ap.appstat = ?");
            params.add(appStat.trim());
        }

        sql.append("""
             GROUP BY ap.loccode, l.locname, ap.appkind, ap.appstat
            HAVING COUNT(*) >= ?
            ORDER BY application_count DESC, ap.loccode ASC, ap.appkind ASC, ap.appstat ASC
            """);
        params.add(minGroupCount);

        List<WorkloadRow> rows = new ArrayList<>();
        Connection conn = acquireConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new WorkloadRow(
                        rs.getString("loccode"),
                        rs.getString("locname"),
                        rs.getString("appkind"),
                        rs.getString("appstat"),
                        rs.getInt("application_count"),
                        rs.getInt("distinct_applicants"),
                        rs.getInt("distinct_firearms")
                    ));
                }
            }
        } finally {
            releaseConnection(conn);
        }

        return new Report3Output(firstDate, lastDate, locCode, appKind, appStat, minGroupCount, rows);
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
