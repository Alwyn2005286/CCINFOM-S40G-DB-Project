package org.example;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class SubmissionDAO {
    private static final Set<String> VALID_CATEGORIES = Set.of(
        "Identity", "Registration", "Acquisition", "PriorPermit", "Incident", "Other"
    );
    private static final Set<String> VALID_REVIEWS = Set.of(
        "Pending", "Accepted", "NeedsCorrection"
    );

    private final Connection externalConn;

    /**
     * Default constructor that obtains connections via DBConnection.getConnection(),
     * matching the connection pattern used across the project's other DAOs.
     */
    public SubmissionDAO() {
        this.externalConn = null;
    }

    /**
     * Optional constructor accepting an externally managed Connection
     * (for shared transactions or unit testing).
     */
    public SubmissionDAO(Connection conn) {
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

    // Creates a submission and safely allocates the next positive DOCSEQ within the application
    public int createSubmission(Submission sub) throws SQLException {
        if (sub == null || isBlank(sub.getAppNo())) {
            throw new IllegalArgumentException("Application reference (APP_NO) is required.");
        }

        String trimmedAppNo = sub.getAppNo().trim();
        Connection conn = acquireConnection();
        boolean prevAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            // Lock parent application row so concurrent inserts cannot collide on MAX(docseq)
            ApplicationLockInfo appInfo = lockApplication(conn, trimmedAppNo);
            if (appInfo == null) {
                throw new IllegalArgumentException("Parent application not found: " + trimmedAppNo);
            }

            if (isBlank(sub.getReview())) {
                sub.setReview("Pending");
            } else {
                sub.setReview(sub.getReview().trim());
            }
            if (sub.getDocCat() != null) {
                sub.setDocCat(sub.getDocCat().trim());
            }

            validateSubmission(sub, appInfo.appDate);

            int nextSeq;
            String seqSql = "SELECT COALESCE(MAX(docseq), 0) + 1 FROM submissions WHERE app_no = ?";
            try (PreparedStatement ps = conn.prepareStatement(seqSql)) {
                ps.setString(1, trimmedAppNo);
                try (ResultSet rs = ps.executeQuery()) {
                    rs.next();
                    nextSeq = rs.getInt(1);
                }
            }

            String insertSql = """
                INSERT INTO submissions (app_no, docseq, doccat, docref, recvdate, review, revdate, remarks)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, trimmedAppNo);
                ps.setInt(2, nextSeq);
                ps.setString(3, sub.getDocCat());
                setNullableString(ps, 4, sub.getDocRef());
                ps.setDate(5, Date.valueOf(sub.getRecvDate()));
                ps.setString(6, sub.getReview());
                setNullableDate(ps, 7, sub.getRevDate());
                setNullableString(ps, 8, sub.getRemarks());
                ps.executeUpdate();
            }

            conn.commit();
            return nextSeq;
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

    // Updates an existing submission with review/remarks validation and stale-update protection
    public void updateSubmission(Submission original, Submission updated) throws SQLException {
        if (original == null || updated == null
                || isBlank(original.getAppNo()) || isBlank(updated.getAppNo())
                || !original.getAppNo().trim().equals(updated.getAppNo().trim())
                || original.getDocSeq() != updated.getDocSeq()) {
            throw new IllegalArgumentException("APP_NO and DOC_SEQ cannot be changed during a submission update.");
        }
        if (original.getRecvDate() == null) {
            throw new IllegalArgumentException("Original submission receipt date (RECVDATE) is required.");
        }

        String trimmedAppNo = updated.getAppNo().trim();
        Connection conn = acquireConnection();
        boolean prevAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            ApplicationLockInfo appInfo = lockApplication(conn, trimmedAppNo);
            if (appInfo == null) {
                throw new IllegalArgumentException("Parent application not found: " + trimmedAppNo);
            }

            if (updated.getDocCat() != null) {
                updated.setDocCat(updated.getDocCat().trim());
            }
            if (updated.getReview() != null) {
                updated.setReview(updated.getReview().trim());
            }

            // Protect approved applications from having accepted evidence downgraded
            if ("Approved".equals(appInfo.appStat)
                    && "Accepted".equals(original.getReview())
                    && !"Accepted".equals(updated.getReview())) {
                throw new IllegalStateException("Cannot downgrade an Accepted document on an Approved application.");
            }

            validateSubmission(updated, appInfo.appDate);

            String sql = """
                UPDATE submissions
                SET doccat = ?, docref = ?, recvdate = ?, review = ?, revdate = ?, remarks = ?
                WHERE app_no = ?
                  AND docseq = ?
                  AND doccat <=> ?
                  AND docref <=> ?
                  AND recvdate <=> ?
                  AND review <=> ?
                  AND revdate <=> ?
                  AND remarks <=> ?
                """;

            int rowsAffected;
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, updated.getDocCat());
                setNullableString(ps, 2, updated.getDocRef());
                ps.setDate(3, Date.valueOf(updated.getRecvDate()));
                ps.setString(4, updated.getReview());
                setNullableDate(ps, 5, updated.getRevDate());
                setNullableString(ps, 6, updated.getRemarks());

                ps.setString(7, original.getAppNo());
                ps.setInt(8, original.getDocSeq());
                ps.setString(9, original.getDocCat());
                setNullableString(ps, 10, original.getDocRef());
                ps.setDate(11, Date.valueOf(original.getRecvDate()));
                ps.setString(12, original.getReview());
                setNullableDate(ps, 13, original.getRevDate());
                setNullableString(ps, 14, original.getRemarks());

                rowsAffected = ps.executeUpdate();
            }

            if (rowsAffected == 0) {
                throw new SQLException(
                    "Stale update blocked: another user modified or deleted this submission. Reload and try again."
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

    // Deletes an erroneous submission only if the parent application is not Approved
    public void deleteSubmission(String appNo, int docSeq) throws SQLException {
        if (isBlank(appNo)) {
            throw new IllegalArgumentException("Application reference (APP_NO) is required.");
        }
        if (docSeq <= 0) {
            throw new IllegalArgumentException("Document sequence (DOCSEQ) must be positive.");
        }

        String trimmedAppNo = appNo.trim();
        Connection conn = acquireConnection();
        boolean prevAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            // Lock parent application row to prevent concurrent approval during deletion
            ApplicationLockInfo appInfo = lockApplication(conn, trimmedAppNo);
            if (appInfo == null) {
                throw new IllegalArgumentException("Parent application not found: " + trimmedAppNo);
            }
            if ("Approved".equals(appInfo.appStat)) {
                throw new IllegalStateException("Cannot delete supporting submissions from an Approved application.");
            }

            String sql = "DELETE FROM submissions WHERE app_no = ? AND docseq = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, trimmedAppNo);
                ps.setInt(2, docSeq);
                if (ps.executeUpdate() == 0) {
                    throw new SQLException("Submission not found for " + trimmedAppNo + " sequence " + docSeq);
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

    // Searches submissions ordered by DOCSEQ within each application
    public List<Submission> searchSubmissions(
            String appNo, Integer docSeq, String docCat, String docRef,
            LocalDate recvFrom, LocalDate recvTo, String review) throws SQLException {

        StringBuilder sql = new StringBuilder("""
            SELECT app_no, docseq, doccat, docref, recvdate, review, revdate, remarks
            FROM submissions
            WHERE 1 = 1
            """);

        List<Object> params = new ArrayList<>();
        if (!isBlank(appNo)) {
            sql.append(" AND app_no = ?");
            params.add(appNo.trim());
        }
        if (docSeq != null) {
            sql.append(" AND docseq = ?");
            params.add(docSeq);
        }
        if (!isBlank(docCat)) {
            sql.append(" AND doccat = ?");
            params.add(docCat.trim());
        }
        if (!isBlank(docRef)) {
            sql.append(" AND docref LIKE ?");
            params.add("%" + docRef.trim() + "%");
        }
        if (recvFrom != null) {
            sql.append(" AND recvdate >= ?");
            params.add(Date.valueOf(recvFrom));
        }
        if (recvTo != null) {
            sql.append(" AND recvdate <= ?");
            params.add(Date.valueOf(recvTo));
        }
        if (!isBlank(review)) {
            sql.append(" AND review = ?");
            params.add(review.trim());
        }

        sql.append(" ORDER BY app_no ASC, docseq ASC");

        List<Submission> list = new ArrayList<>();
        Connection conn = acquireConnection();
        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date recv = rs.getDate("recvdate");
                    Date rev = rs.getDate("revdate");
                    list.add(new Submission(
                        rs.getString("app_no"),
                        rs.getInt("docseq"),
                        rs.getString("doccat"),
                        rs.getString("docref"),
                        recv != null ? recv.toLocalDate() : null,
                        rs.getString("review"),
                        rev != null ? rev.toLocalDate() : null,
                        rs.getString("remarks")
                    ));
                }
            }
        } finally {
            releaseConnection(conn);
        }
        return list;
    }

    private void validateSubmission(Submission sub, LocalDate appDate) {
        if (!VALID_CATEGORIES.contains(sub.getDocCat())) {
            throw new IllegalArgumentException("Invalid document category: " + sub.getDocCat());
        }
        if (sub.getRecvDate() == null) {
            throw new IllegalArgumentException("Receipt date (RECVDATE) is required.");
        }
        if (sub.getRecvDate().isBefore(appDate)) {
            throw new IllegalArgumentException("Document receipt date cannot precede application date (" + appDate + ").");
        }
        if (sub.getRecvDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Document receipt date cannot be in the future.");
        }
        if (!VALID_REVIEWS.contains(sub.getReview())) {
            throw new IllegalArgumentException("Invalid review result: " + sub.getReview());
        }

        if ("Pending".equals(sub.getReview())) {
            if (sub.getRevDate() != null) {
                throw new IllegalArgumentException("Pending submissions must have a blank review date.");
            }
        } else {
            if (sub.getRevDate() == null) {
                throw new IllegalArgumentException("Review date is required when review is " + sub.getReview() + ".");
            }
            if (sub.getRevDate().isBefore(sub.getRecvDate())) {
                throw new IllegalArgumentException("Review date cannot precede document receipt date (" + sub.getRecvDate() + ").");
            }
            if (sub.getRevDate().isAfter(LocalDate.now())) {
                throw new IllegalArgumentException("Review date cannot be in the future.");
            }
        }

        if ("NeedsCorrection".equals(sub.getReview()) && isBlank(sub.getRemarks())) {
            throw new IllegalArgumentException("Meaningful remarks are required when review is NeedsCorrection.");
        }
    }

    private static final class ApplicationLockInfo {
        final LocalDate appDate;
        final String appStat;

        ApplicationLockInfo(LocalDate appDate, String appStat) {
            this.appDate = appDate;
            this.appStat = appStat;
        }
    }

    private ApplicationLockInfo lockApplication(Connection conn, String appNo) throws SQLException {
        String sql = "SELECT appdate, appstat FROM applications WHERE app_no = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, appNo);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Date d = rs.getDate("appdate");
                if (d == null) {
                    throw new IllegalStateException("Parent application has no application date (APPDATE): " + appNo);
                }
                return new ApplicationLockInfo(d.toLocalDate(), rs.getString("appstat"));
            }
        }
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
