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

    private final Connection conn;

    public SubmissionDAO(Connection conn) {
        this.conn = conn;
    }

    // Creates a submission and safely allocates the next positive DOCSEQ within the application
    public int createSubmission(Submission sub) throws SQLException {
        if (sub == null || isBlank(sub.getAppNo())) {
            throw new IllegalArgumentException("Application reference (APP_NO) is required.");
        }

        boolean prevAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            // Lock parent application row so concurrent inserts cannot collide on MAX(docseq)
            LocalDate appDate = lockApplicationAndGetDate(sub.getAppNo().trim());
            if (appDate == null) {
                throw new IllegalArgumentException("Parent application not found: " + sub.getAppNo());
            }

            if (isBlank(sub.getReview())) {
                sub.setReview("Pending");
            }
            validateSubmission(sub, appDate);

            int nextSeq;
            String seqSql = "SELECT COALESCE(MAX(docseq), 0) + 1 FROM submissions WHERE app_no = ?";
            try (PreparedStatement ps = conn.prepareStatement(seqSql)) {
                ps.setString(1, sub.getAppNo().trim());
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
                ps.setString(1, sub.getAppNo().trim());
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
            throw new SQLException(e.getMessage(), e);
        } finally {
            conn.setAutoCommit(prevAutoCommit);
        }
    }

    // Updates an existing submission with review/remarks validation and stale-update protection
    public void updateSubmission(Submission original, Submission updated) throws SQLException {
        if (original == null || updated == null
                || !original.getAppNo().equals(updated.getAppNo())
                || original.getDocSeq() != updated.getDocSeq()) {
            throw new IllegalArgumentException("APP_NO and DOC_SEQ cannot be changed during a submission update.");
        }

        boolean prevAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            LocalDate appDate = lockApplicationAndGetDate(updated.getAppNo().trim());
            if (appDate == null) {
                throw new IllegalArgumentException("Parent application not found: " + updated.getAppNo());
            }

            // Protect approved applications from having accepted evidence downgraded
            if ("Approved".equals(getApplicationState(updated.getAppNo().trim()))
                    && "Accepted".equals(original.getReview())
                    && !"Accepted".equals(updated.getReview())) {
                throw new IllegalStateException("Cannot downgrade an Accepted document on an Approved application.");
            }

            validateSubmission(updated, appDate);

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
            throw new SQLException(e.getMessage(), e);
        } finally {
            conn.setAutoCommit(prevAutoCommit);
        }
    }

    // Deletes an erroneous submission only if the parent application is not Approved
    public void deleteSubmission(String appNo, int docSeq) throws SQLException {
        boolean prevAutoCommit = conn.getAutoCommit();
        conn.setAutoCommit(false);
        try {
            if ("Approved".equals(getApplicationState(appNo.trim()))) {
                throw new IllegalStateException("Cannot delete supporting submissions from an Approved application.");
            }

            String sql = "DELETE FROM submissions WHERE app_no = ? AND docseq = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, appNo.trim());
                ps.setInt(2, docSeq);
                if (ps.executeUpdate() == 0) {
                    throw new SQLException("Submission not found for " + appNo + " sequence " + docSeq);
                }
            }
            conn.commit();
        } catch (Exception e) {
            conn.rollback();
            if (e instanceof SQLException) throw (SQLException) e;
            throw new SQLException(e.getMessage(), e);
        } finally {
            conn.setAutoCommit(prevAutoCommit);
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
        try (PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Date rev = rs.getDate("revdate");
                    list.add(new Submission(
                        rs.getString("app_no"),
                        rs.getInt("docseq"),
                        rs.getString("doccat"),
                        rs.getString("docref"),
                        rs.getDate("recvdate").toLocalDate(),
                        rs.getString("review"),
                        rev != null ? rev.toLocalDate() : null,
                        rs.getString("remarks")
                    ));
                }
            }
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

    private LocalDate lockApplicationAndGetDate(String appNo) throws SQLException {
        String sql = "SELECT appdate FROM applications WHERE app_no = ? FOR UPDATE";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, appNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getDate("appdate").toLocalDate() : null;
            }
        }
    }

    private String getApplicationState(String appNo) throws SQLException {
        String sql = "SELECT appstat FROM applications WHERE app_no = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, appNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString("appstat") : null;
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
