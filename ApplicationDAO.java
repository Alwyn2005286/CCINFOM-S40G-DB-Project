package org.example;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

public class ApplicationDAO {
    private static final Set<String> VALID_KINDS = Set.of("New", "Renewal", "Replacement");
    private static final Set<String> VALID_STATES = Set.of(
        "Submitted", "UnderReview", "Approved", "Rejected", "Withdrawn"
    );

    private final Connection externalConn;

    /**
     * Default constructor that obtains connections via DBConnection.getConnection(),
     * matching the connection pattern used across the project's other DAOs.
     */
    public ApplicationDAO() {
        this.externalConn = null;
    }

    /**
     * Optional constructor accepting an externally managed Connection
     * (for shared transactions or unit testing).
     */
    public ApplicationDAO(Connection conn) {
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

    // Read-only DTO for search results and full detail views (joins localities, payments, permits)
    public static class ApplicationDetail {
        public final Application application;
        public final String locName;
        public final String applicantName;
        public final String firearmSummary;
        public final List<PaymentInfo> payments;
        public final PermitInfo permit;

        public ApplicationDetail(Application application, String locName, String applicantName,
                                 String firearmSummary, List<PaymentInfo> payments, PermitInfo permit) {
            this.application = application;
            this.locName = locName;
            this.applicantName = applicantName;
            this.firearmSummary = firearmSummary;
            this.payments = payments;
            this.permit = permit;
        }
    }

    // Read-only view of a payment receipt (owned by Member 4)
    public static class PaymentInfo {
        public final String rcptNo;
        public final LocalDate payDate;
        public final double amount;
        public final String payMode;

        public PaymentInfo(String rcptNo, LocalDate payDate, double amount, String payMode) {
            this.rcptNo = rcptNo;
            this.payDate = payDate;
            this.amount = amount;
            this.payMode = payMode;
        }
    }

    // Read-only view of an issued permit (owned by Member 4)
    public static class PermitInfo {
        public final String permNo;
        public final LocalDate issueDt;
        public final LocalDate validFr;
        public final LocalDate validTo;
        public final String permStat;

        public PermitInfo(String permNo, LocalDate issueDt, LocalDate validFr,
                          LocalDate validTo, String permStat) {
            this.permNo = permNo;
            this.issueDt = issueDt;
            this.validFr = validFr;
            this.validTo = validTo;
            this.permStat = permStat;
        }
    }

    // Creates a new application after enforcing all business and relational rules
    public void createApplication(Application app) throws SQLException {
        if (app == null || isBlank(app.getAppNo())) {
            throw new IllegalArgumentException("Application reference (APP_NO) is required.");
        }

        String trimmedAppNo = app.getAppNo().trim();
        Connection conn = acquireConnection();
        boolean prevAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            if (existsByAppNo(conn, trimmedAppNo)) {
                throw new IllegalArgumentException("Application reference already exists: " + trimmedAppNo);
            }
            if (isBlank(app.getAppStat())) {
                app.setAppStat("Submitted");
            } else {
                app.setAppStat(app.getAppStat().trim());
            }
            if (app.getAppKind() != null) {
                app.setAppKind(app.getAppKind().trim());
            }

            validateApplication(conn, app, false);

            String sql = """
                INSERT INTO applications (
                    app_no, appl_no, gun_no, appdate, appkind, appstat, decdate,
                    loccode, proofref, proofdt, prevperm, renwhy, lostdate, lossref
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, trimmedAppNo);
                ps.setString(2, app.getApplNo().trim());
                ps.setString(3, app.getGunNo().trim());
                ps.setDate(4, Date.valueOf(app.getAppDate()));
                ps.setString(5, app.getAppKind());
                ps.setString(6, app.getAppStat());
                setNullableDate(ps, 7, app.getDecDate());
                ps.setString(8, app.getLocCode().trim());
                setNullableString(ps, 9, app.getProofRef());
                setNullableDate(ps, 10, app.getProofDt());
                setNullableString(ps, 11, app.getPrevPerm());
                setNullableString(ps, 12, app.getRenWhy());
                setNullableDate(ps, 13, app.getLostDate());
                setNullableString(ps, 14, app.getLossRef());
                ps.executeUpdate();
            }

            conn.commit();
        } catch (Exception e) {
            conn.rollback();
            if (e instanceof SQLException) throw (SQLException) e;
            if (e instanceof RuntimeException) throw (RuntimeException) e;
            throw new SQLException(e.getMessage(), e);
        } finally {
            try {
                conn.setAutoCommit(prevAutoCommit);
            } finally {
                releaseConnection(conn);
            }
        }
    }

    // Updates an existing application with history protection and optimistic concurrency
    public void updateApplication(Application original, Application updated) throws SQLException {
        if (original == null || updated == null
                || isBlank(original.getAppNo()) || isBlank(updated.getAppNo())
                || !original.getAppNo().trim().equals(updated.getAppNo().trim())) {
            throw new IllegalArgumentException("Application reference cannot be changed during an edit.");
        }
        if (original.getAppDate() == null) {
            throw new IllegalArgumentException("Original application date (APPDATE) is required.");
        }

        String trimmedAppNo = updated.getAppNo().trim();
        Connection conn = acquireConnection();
        boolean prevAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            if (!lockApplicationRow(conn, trimmedAppNo)) {
                throw new IllegalArgumentException("Application not found: " + trimmedAppNo);
            }

            if (updated.getAppKind() != null) {
                updated.setAppKind(updated.getAppKind().trim());
            }
            if (updated.getAppStat() != null) {
                updated.setAppStat(updated.getAppStat().trim());
            }

            validateApplication(conn, updated, true);
            protectAttributionAndHistory(conn, original, updated);

            String sql = """
                UPDATE applications
                SET appl_no = ?, gun_no = ?, appdate = ?, appkind = ?, appstat = ?, decdate = ?,
                    loccode = ?, proofref = ?, proofdt = ?, prevperm = ?, renwhy = ?,
                    lostdate = ?, lossref = ?
                WHERE app_no = ?
                  AND appl_no <=> ?
                  AND gun_no <=> ?
                  AND appdate <=> ?
                  AND appkind <=> ?
                  AND appstat <=> ?
                  AND decdate <=> ?
                  AND loccode <=> ?
                  AND proofref <=> ?
                  AND proofdt <=> ?
                  AND prevperm <=> ?
                  AND renwhy <=> ?
                  AND lostdate <=> ?
                  AND lossref <=> ?
                """;

            int rowsAffected;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                // New values (1..13)
                ps.setString(1, updated.getApplNo().trim());
                ps.setString(2, updated.getGunNo().trim());
                ps.setDate(3, Date.valueOf(updated.getAppDate()));
                ps.setString(4, updated.getAppKind());
                ps.setString(5, updated.getAppStat());
                setNullableDate(ps, 6, updated.getDecDate());
                ps.setString(7, updated.getLocCode().trim());
                setNullableString(ps, 8, updated.getProofRef());
                setNullableDate(ps, 9, updated.getProofDt());
                setNullableString(ps, 10, updated.getPrevPerm());
                setNullableString(ps, 11, updated.getRenWhy());
                setNullableDate(ps, 12, updated.getLostDate());
                setNullableString(ps, 13, updated.getLossRef());

                // Original snapshot values for stale-update check (14..27)
                ps.setString(14, original.getAppNo());
                ps.setString(15, original.getApplNo());
                ps.setString(16, original.getGunNo());
                ps.setDate(17, Date.valueOf(original.getAppDate()));
                ps.setString(18, original.getAppKind());
                ps.setString(19, original.getAppStat());
                setNullableDate(ps, 20, original.getDecDate());
                ps.setString(21, original.getLocCode());
                setNullableString(ps, 22, original.getProofRef());
                setNullableDate(ps, 23, original.getProofDt());
                setNullableString(ps, 24, original.getPrevPerm());
                setNullableString(ps, 25, original.getRenWhy());
                setNullableDate(ps, 26, original.getLostDate());
                setNullableString(ps, 27, original.getLossRef());

                rowsAffected = ps.executeUpdate();
            }

            if (rowsAffected == 0) {
                throw new SQLException(
                    "Stale update blocked: another user modified or removed this application. Reload and try again."
                );
            }

            conn.commit();
        } catch (Exception e) {
            conn.rollback();
            if (e instanceof SQLException) throw (SQLException) e;
            if (e instanceof RuntimeException) throw (RuntimeException) e;
            throw new SQLException(e.getMessage(), e);
        } finally {
            try {
                conn.setAutoCommit(prevAutoCommit);
            } finally {
                releaseConnection(conn);
            }
        }
    }

    // Deletes an erroneous application only when no dependent records exist
    public void deleteApplication(String appNo) throws SQLException {
        if (isBlank(appNo)) {
            throw new IllegalArgumentException("Application reference is required.");
        }

        String trimmedAppNo = appNo.trim();
        Connection conn = acquireConnection();
        boolean prevAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            // Lock parent row to prevent concurrent child record inserts during deletion
            if (!lockApplicationRow(conn, trimmedAppNo)) {
                throw new SQLException("Application not found: " + trimmedAppNo);
            }
            if (hasDependentRows(conn, "submissions", trimmedAppNo)) {
                throw new IllegalStateException("Cannot delete application: supporting submissions still exist.");
            }
            if (hasDependentRows(conn, "payments", trimmedAppNo)) {
                throw new IllegalStateException("Cannot delete application: payment receipts still exist.");
            }
            if (hasDependentRows(conn, "permits", trimmedAppNo)) {
                throw new IllegalStateException("Cannot delete application: an issued permit record exists.");
            }

            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM applications WHERE app_no = ?")) {
                ps.setString(1, trimmedAppNo);
                if (ps.executeUpdate() == 0) {
                    throw new SQLException("Application not found: " + trimmedAppNo);
                }
            }
            conn.commit();
        } catch (Exception e) {
            conn.rollback();
            if (e instanceof SQLException) throw (SQLException) e;
            if (e instanceof RuntimeException) throw (RuntimeException) e;
            throw new SQLException(e.getMessage(), e);
        } finally {
            try {
                conn.setAutoCommit(prevAutoCommit);
            } finally {
                releaseConnection(conn);
            }
        }
    }

    // Searches applications ordered by newest application date descending, then app_no
    public List<ApplicationDetail> searchApplications(
            String appNo, String applNo, String gunNo,
            LocalDate dateFrom, LocalDate dateTo,
            String appKind, String locCode, String appStat) throws SQLException {

        StringBuilder sql = new StringBuilder("""
            SELECT a.*, l.locname,
                   CONCAT(p.lastname, ', ', p.frstname) AS applicant_name,
                   CONCAT(f.maker, ' ', f.model, ' (', f.serialno, ')') AS firearm_summary
            FROM applications a
            INNER JOIN localities l ON a.loccode = l.loccode
            INNER JOIN applicants p ON a.appl_no = p.appl_no
            INNER JOIN firearms f ON a.gun_no = f.gun_no
            WHERE 1 = 1
            """);

        List<Object> params = new ArrayList<>();
        if (!isBlank(appNo)) {
            sql.append(" AND a.app_no LIKE ?");
            params.add("%" + appNo.trim() + "%");
        }
        if (!isBlank(applNo)) {
            sql.append(" AND a.appl_no = ?");
            params.add(applNo.trim());
        }
        if (!isBlank(gunNo)) {
            sql.append(" AND a.gun_no = ?");
            params.add(gunNo.trim());
        }
        if (dateFrom != null) {
            sql.append(" AND a.appdate >= ?");
            params.add(Date.valueOf(dateFrom));
        }
        if (dateTo != null) {
            sql.append(" AND a.appdate <= ?");
            params.add(Date.valueOf(dateTo));
        }
        if (!isBlank(appKind)) {
            sql.append(" AND a.appkind = ?");
            params.add(appKind.trim());
        }
        if (!isBlank(locCode)) {
            sql.append(" AND a.loccode = ?");
            params.add(locCode.trim());
        }
        if (!isBlank(appStat)) {
            sql.append(" AND a.appstat = ?");
            params.add(appStat.trim());
        }

        sql.append(" ORDER BY a.appdate DESC, a.app_no ASC");

        List<ApplicationDetail> results = new ArrayList<>();
        Connection conn = acquireConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Application app = mapApplication(rs);
                    results.add(new ApplicationDetail(
                        app,
                        rs.getString("locname"),
                        rs.getString("applicant_name"),
                        rs.getString("firearm_summary"),
                        List.of(),
                        null
                    ));
                }
            }
        } finally {
            releaseConnection(conn);
        }
        return results;
    }

    // Loads a single application with locality name and read-only payments & permit context
    public ApplicationDetail getApplicationWithReadOnlyContext(String appNo) throws SQLException {
        if (isBlank(appNo)) {
            throw new IllegalArgumentException("Application reference (APP_NO) is required.");
        }

        String trimmedAppNo = appNo.trim();
        String sql = """
            SELECT a.*, l.locname,
                   CONCAT(p.lastname, ', ', p.frstname) AS applicant_name,
                   CONCAT(f.maker, ' ', f.model, ' (', f.serialno, ')') AS firearm_summary
            FROM applications a
            INNER JOIN localities l ON a.loccode = l.loccode
            INNER JOIN applicants p ON a.appl_no = p.appl_no
            INNER JOIN firearms f ON a.gun_no = f.gun_no
            WHERE a.app_no = ?
            """;

        Connection conn = acquireConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trimmedAppNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Application app = mapApplication(rs);
                List<PaymentInfo> payments = fetchReadOnlyPayments(conn, app.getAppNo());
                PermitInfo permit = fetchReadOnlyPermit(conn, app.getAppNo());
                return new ApplicationDetail(
                    app,
                    rs.getString("locname"),
                    rs.getString("applicant_name"),
                    rs.getString("firearm_summary"),
                    payments,
                    permit
                );
            }
        } finally {
            releaseConnection(conn);
        }
    }

    private List<PaymentInfo> fetchReadOnlyPayments(Connection conn, String appNo) throws SQLException {
        String sql = "SELECT rcpt_no, paydate, amount, paymode FROM payments WHERE app_no = ? ORDER BY paydate DESC, rcpt_no ASC";
        List<PaymentInfo> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, appNo);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new PaymentInfo(
                        rs.getString("rcpt_no"),
                        toLocalDate(rs.getDate("paydate")),
                        rs.getDouble("amount"),
                        rs.getString("paymode")
                    ));
                }
            }
        }
        return list;
    }

    private PermitInfo fetchReadOnlyPermit(Connection conn, String appNo) throws SQLException {
        String sql = "SELECT perm_no, issuedt, validfr, validto, permstat FROM permits WHERE app_no = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, appNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new PermitInfo(
                        rs.getString("perm_no"),
                        toLocalDate(rs.getDate("issuedt")),
                        toLocalDate(rs.getDate("validfr")),
                        toLocalDate(rs.getDate("validto")),
                        rs.getString("permstat")
                    );
                }
            }
        }
        return null;
    }

    private void validateApplication(Connection conn, Application app, boolean isUpdate) throws SQLException {
        if (isBlank(app.getApplNo()) || isBlank(app.getGunNo()) || isBlank(app.getLocCode())) {
            throw new IllegalArgumentException("Applicant, firearm, and locality code are required.");
        }
        if (app.getAppDate() == null) {
            throw new IllegalArgumentException("Application date is required.");
        }
        if (app.getAppDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Application date cannot be in the future.");
        }
        if (!VALID_KINDS.contains(app.getAppKind())) {
            throw new IllegalArgumentException("Invalid application kind: " + app.getAppKind());
        }
        if (!VALID_STATES.contains(app.getAppStat())) {
            throw new IllegalArgumentException("Invalid application state: " + app.getAppStat());
        }

        // Verify locality exists in normalized localities table
        if (!recordExists(conn, "SELECT 1 FROM localities WHERE loccode = ?", app.getLocCode().trim())) {
            throw new IllegalArgumentException("Locality code does not exist in localities table: " + app.getLocCode());
        }

        // Verify applicant exists and registration date <= application date
        if (!recordExists(conn, "SELECT 1 FROM applicants WHERE appl_no = ?", app.getApplNo().trim())) {
            throw new IllegalArgumentException("Applicant reference not found: " + app.getApplNo());
        }
        LocalDate regDate = fetchDate(conn, "SELECT regdate FROM applicants WHERE appl_no = ?", app.getApplNo().trim());
        if (regDate != null && app.getAppDate().isBefore(regDate)) {
            throw new IllegalArgumentException("Application date cannot precede applicant registration date (" + regDate + ").");
        }

        // Verify firearm exists and record date <= application date
        if (!recordExists(conn, "SELECT 1 FROM firearms WHERE gun_no = ?", app.getGunNo().trim())) {
            throw new IllegalArgumentException("Firearm reference not found: " + app.getGunNo());
        }
        LocalDate recDate = fetchDate(conn, "SELECT recdate FROM firearms WHERE gun_no = ?", app.getGunNo().trim());
        if (recDate != null && app.getAppDate().isBefore(recDate)) {
            throw new IllegalArgumentException("Application date cannot precede firearm record date (" + recDate + ").");
        }

        boolean isApproving = "Approved".equals(app.getAppStat());

        // Subtype column exclusivity: inapplicable fields must stay blank, while incomplete pending requests remain allowed
        switch (app.getAppKind()) {
            case "New" -> {
                if (!isBlank(app.getPrevPerm()) || !isBlank(app.getRenWhy())
                        || app.getLostDate() != null || !isBlank(app.getLossRef())) {
                    throw new IllegalArgumentException("New applications must leave renewal and replacement fields blank.");
                }
                if (app.getProofDt() != null && app.getProofDt().isAfter(app.getAppDate())) {
                    throw new IllegalArgumentException("Proof date cannot be after the application date.");
                }
                if (isApproving && (isBlank(app.getProofRef()) || app.getProofDt() == null)) {
                    throw new IllegalArgumentException("New applications require proof reference and proof date before approval.");
                }
            }
            case "Renewal" -> {
                if (!isBlank(app.getProofRef()) || app.getProofDt() != null
                        || app.getLostDate() != null || !isBlank(app.getLossRef())) {
                    throw new IllegalArgumentException("Renewal applications must leave new-proof and replacement fields blank.");
                }
                if (!isBlank(app.getPrevPerm())) {
                    validatePrecedingPermit(conn, app);
                }
                if (isApproving && (isBlank(app.getPrevPerm()) || isBlank(app.getRenWhy()))) {
                    throw new IllegalArgumentException("Renewal applications require preceding permit and renewal reason before approval.");
                }
            }
            case "Replacement" -> {
                if (!isBlank(app.getProofRef()) || app.getProofDt() != null
                        || !isBlank(app.getPrevPerm()) || !isBlank(app.getRenWhy())) {
                    throw new IllegalArgumentException("Replacement applications must leave new-proof and renewal fields blank.");
                }
                if (app.getLostDate() != null && app.getLostDate().isAfter(app.getAppDate())) {
                    throw new IllegalArgumentException("Loss date cannot be after the application date.");
                }
                if (isApproving && (app.getLostDate() == null || isBlank(app.getLossRef()))) {
                    throw new IllegalArgumentException("Replacement applications require loss date and incident/loss reference before approval.");
                }
            }
        }

        // State and decision date consistency
        boolean isDecided = isApproving || "Rejected".equals(app.getAppStat());
        if (isDecided) {
            if (app.getDecDate() == null) {
                throw new IllegalArgumentException("Decision date is required when state is Approved or Rejected.");
            }
            if (app.getDecDate().isBefore(app.getAppDate())) {
                throw new IllegalArgumentException("Decision date cannot precede the application date.");
            }
            if (app.getDecDate().isAfter(LocalDate.now())) {
                throw new IllegalArgumentException("Decision date cannot be in the future.");
            }
        } else if (app.getDecDate() != null) {
            throw new IllegalArgumentException("Decision date must be blank when state is " + app.getAppStat() + ".");
        }

        // Supporting documents must be accepted before approval
        if (isApproving) {
            if (!isUpdate) {
                throw new IllegalArgumentException("A new application cannot be saved directly as Approved without accepted submissions.");
            }
            validateSubmissionsReadyForApproval(conn, app.getAppNo().trim());
        }
    }

    private void validatePrecedingPermit(Connection conn, Application app) throws SQLException {
        String sql = """
            SELECT p.app_no, p.issuedt, a.appl_no, a.gun_no
            FROM permits p
            INNER JOIN applications a ON p.app_no = a.app_no
            WHERE p.perm_no = ?
            """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, app.getPrevPerm().trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalArgumentException("Preceding permit does not exist: " + app.getPrevPerm());
                }
                String prevAppNo = rs.getString("app_no");
                String prevApplNo = rs.getString("appl_no");
                String prevGunNo = rs.getString("gun_no");
                LocalDate prevIssueDt = toLocalDate(rs.getDate("issuedt"));

                if (Objects.equals(prevAppNo, app.getAppNo().trim())) {
                    throw new IllegalArgumentException("Renewal cannot reference a permit issued from the same application.");
                }
                if (!Objects.equals(prevApplNo, app.getApplNo().trim())
                        || !Objects.equals(prevGunNo, app.getGunNo().trim())) {
                    throw new IllegalArgumentException("Preceding permit must belong to the exact same applicant and firearm.");
                }
                if (prevIssueDt != null && prevIssueDt.isAfter(app.getAppDate())) {
                    throw new IllegalArgumentException("Preceding permit issue date (" + prevIssueDt + ") cannot be after renewal application date.");
                }
            }
        }
    }

    private void validateSubmissionsReadyForApproval(Connection conn, String appNo) throws SQLException {
        String sql = """
            SELECT COUNT(*) AS total_docs,
                   SUM(CASE WHEN review <> 'Accepted' THEN 1 ELSE 0 END) AS unaccepted_docs
            FROM submissions
            WHERE app_no = ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, appNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    int total = rs.getInt("total_docs");
                    int unaccepted = rs.getInt("unaccepted_docs");
                    if (total == 0) {
                        throw new IllegalStateException("Cannot approve application without at least one accepted submission.");
                    }
                    if (unaccepted > 0) {
                        throw new IllegalStateException("Cannot approve application while " + unaccepted + " submission(s) are not Accepted.");
                    }
                }
            }
        }
    }

    private void protectAttributionAndHistory(Connection conn, Application original, Application updated) throws SQLException {
        String origAppNo = original.getAppNo().trim();
        String origApplNo = original.getApplNo() != null ? original.getApplNo().trim() : null;
        String origGunNo = original.getGunNo() != null ? original.getGunNo().trim() : null;
        String updApplNo = updated.getApplNo() != null ? updated.getApplNo().trim() : null;
        String updGunNo = updated.getGunNo() != null ? updated.getGunNo().trim() : null;

        // 1. Preserve confirmed applicant/firearm attribution once review has started or child records exist
        boolean hasHistory = !"Submitted".equals(original.getAppStat())
                || hasDependentRows(conn, "submissions", origAppNo)
                || hasDependentRows(conn, "payments", origAppNo);

        if (hasHistory && (!Objects.equals(origApplNo, updApplNo) || !Objects.equals(origGunNo, updGunNo))) {
            throw new IllegalStateException(
                "Ordinary updates cannot reassign applicant or firearm once review has started or supporting records exist."
            );
        }

        // 2. Ensure updated APPDATE does not move after an existing submission's receipt date
        LocalDate earliestRecvDate = fetchDate(
            conn, "SELECT MIN(recvdate) FROM submissions WHERE app_no = ?", origAppNo
        );
        if (earliestRecvDate != null && updated.getAppDate() != null
                && updated.getAppDate().isAfter(earliestRecvDate)) {
            throw new IllegalArgumentException(
                "Application date cannot be later than existing submission receipt date (" + earliestRecvDate + ")."
            );
        }

        // 3. Protect already-issued permit and any later renewal referencing that permit
        PermitInfo existingPermit = fetchReadOnlyPermit(conn, origAppNo);
        if (existingPermit != null) {
            if (!Objects.equals(origApplNo, updApplNo)
                    || !Objects.equals(origGunNo, updGunNo)
                    || !Objects.equals(original.getAppKind(), updated.getAppKind())
                    || !"Approved".equals(updated.getAppStat())) {
                throw new IllegalStateException(
                    "Cannot alter applicant, firearm, kind, or Approved status because permit "
                    + existingPermit.permNo + " has already been issued."
                );
            }
            if (existingPermit.issueDt != null && updated.getDecDate() != null
                    && updated.getDecDate().isAfter(existingPermit.issueDt)) {
                throw new IllegalStateException(
                    "Decision date cannot be moved after existing permit issue date (" + existingPermit.issueDt + ")."
                );
            }
            if (recordExists(conn, "SELECT 1 FROM applications WHERE prevperm = ? LIMIT 1", existingPermit.permNo)) {
                if (!Objects.equals(original.getAppDate(), updated.getAppDate())) {
                    throw new IllegalStateException(
                        "Cannot alter application date because permit " + existingPermit.permNo
                        + " is referenced by a later renewal application."
                    );
                }
            }
        }
    }

    private Application mapApplication(ResultSet rs) throws SQLException {
        return new Application(
            rs.getString("app_no"),
            rs.getString("appl_no"),
            rs.getString("gun_no"),
            toLocalDate(rs.getDate("appdate")),
            rs.getString("appkind"),
            rs.getString("appstat"),
            toLocalDate(rs.getDate("decdate")),
            rs.getString("loccode"),
            rs.getString("proofref"),
            toLocalDate(rs.getDate("proofdt")),
            rs.getString("prevperm"),
            rs.getString("renwhy"),
            toLocalDate(rs.getDate("lostdate")),
            rs.getString("lossref")
        );
    }

    private boolean lockApplicationRow(Connection conn, String appNo) throws SQLException {
        return recordExists(conn, "SELECT 1 FROM applications WHERE app_no = ? FOR UPDATE", appNo);
    }

    private boolean existsByAppNo(Connection conn, String appNo) throws SQLException {
        return recordExists(conn, "SELECT 1 FROM applications WHERE app_no = ?", appNo);
    }

    private boolean hasDependentRows(Connection conn, String tableName, String appNo) throws SQLException {
        return recordExists(conn, "SELECT 1 FROM " + tableName + " WHERE app_no = ? LIMIT 1", appNo);
    }

    private boolean recordExists(Connection conn, String sql, String param) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private LocalDate fetchDate(Connection conn, String sql, String param) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? toLocalDate(rs.getDate(1)) : null;
            }
        }
    }

    private static LocalDate toLocalDate(Date d) {
        return d != null ? d.toLocalDate() : null;
    }

    private static void setNullableDate(PreparedStatement ps, int idx, LocalDate d) throws SQLException {
        if (d != null) ps.setDate(idx, Date.valueOf(d));
        else ps.setNull(idx, Types.DATE);
    }

    private static void setNullableString(PreparedStatement ps, int idx, String s) throws SQLException {
        if (!isBlank(s)) ps.setString(idx, s.trim());
        else ps.setNull(idx, Types.VARCHAR);
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
