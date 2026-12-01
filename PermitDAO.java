public class PermitDAO import java.sql.*;
        import java.util.ArrayList;
import java.util.List;

public class PermitDAO {

    // Create Permit

    public void addPermit(Permit permit) throws SQLException {

        // Check that the application exists and is Approved
        String checkApplication =
                "SELECT appstat, decdate FROM applications WHERE app_no = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement checkStmt = conn.prepareStatement(checkApplication)) {

            checkStmt.setString(1, permit.getAppNo());

            try (ResultSet rs = checkStmt.executeQuery()) {

                if (!rs.next()) {
                    System.out.println("Application does not exist.");
                    return;
                }

                String appStat = rs.getString("appstat");
                Date decisionDate = rs.getDate("decdate");

                if (!"Approved".equals(appStat)) {
                    System.out.println(
                            "Cannot create permit. Application is not Approved."
                    );
                    return;
                }

                if (decisionDate == null) {
                    System.out.println(
                            "Cannot create permit. Application has no decision date."
                    );
                    return;
                }

                LocalDate decision = decisionDate.toLocalDate();

                // Issue date must not precede approval decision.
                if (permit.getIssuedt().isBefore(decision)) {
                    System.out.println(
                            "Invalid permit. Issue date cannot precede approval decision."
                    );
                    return;
                }

                // Validity start must follow or equal issue date.
                if (permit.getValidfr().isBefore(permit.getIssuedt())) {
                    System.out.println(
                            "Invalid permit. Validity start cannot precede issue date."
                    );
                    return;
                }

                // Validity end must follow or equal validity start.
                if (permit.getValidto().isBefore(permit.getValidfr())) {
                    System.out.println(
                            "Invalid permit. Validity end cannot precede validity start."
                    );
                    return;
                }
            }
        }

        // Check if application already has a permit
        String checkPermit =
                "SELECT perm_no FROM permits WHERE app_no = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement checkStmt = conn.prepareStatement(checkPermit)) {

            checkStmt.setString(1, permit.getAppNo());

            try (ResultSet rs = checkStmt.executeQuery()) {

                if (rs.next()) {
                    System.out.println(
                            "Cannot create permit. This application already has a permit."
                    );
                    return;
                }
            }
        }

        // Insert permit
        String insertQuery =
                "INSERT INTO permits " +
                        "(perm_no, app_no, issuedt, validfr, validto, permstat) " +
                        "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(insertQuery)) {

            stmt.setString(1, permit.getPermNo());
            stmt.setString(2, permit.getAppNo());
            stmt.setDate(3, Date.valueOf(permit.getIssuedt()));
            stmt.setDate(4, Date.valueOf(permit.getValidfr()));
            stmt.setDate(5, Date.valueOf(permit.getValidto()));
            stmt.setString(6, permit.getPermstat());

            int rows = stmt.executeUpdate();

            if (rows > 0) {
                System.out.println("Permit successfully created.");
            }
        }
    }

    // Read 1 Permit

    public Permit getPermit(String permNo) throws SQLException {

        String query =
                "SELECT * FROM permits WHERE perm_no = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setString(1, permNo);

            try (ResultSet rs = stmt.executeQuery()) {

                if (rs.next()) {
                    return createPermitFromResultSet(rs);
                }
            }
        }

        return null;
    }

    // Read Everything

    public List<Permit> getAllPermits() throws SQLException {

        List<Permit> permits = new ArrayList<>();

        String query =
                "SELECT * FROM permits " +
                        "ORDER BY issuedt DESC, perm_no";

        try (Connection conn = DBConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                permits.add(createPermitFromResultSet(rs));
            }
        }

        return permits;
    }

    // Update Permit

    public void updatePermit(Permit permit) throws SQLException {

        // APP_NO is intentionally NOT updated.
        // A permit cannot be reassigned to another application.

        String query =
                "UPDATE permits SET " +
                        "issuedt = ?, " +
                        "validfr = ?, " +
                        "validto = ?, " +
                        "permstat = ? " +
                        "WHERE perm_no = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            stmt.setDate(1, Date.valueOf(permit.getIssuedt()));
            stmt.setDate(2, Date.valueOf(permit.getValidfr()));
            stmt.setDate(3, Date.valueOf(permit.getValidto()));
            stmt.setString(4, permit.getPermstat());
            stmt.setString(5, permit.getPermNo());

            int rows = stmt.executeUpdate();

            if (rows > 0) {
                System.out.println("Permit successfully updated.");
            } else {
                System.out.println("No permit found with that reference.");
            }
        }
    }

    // Permit Deletion

    public void deletePermit(String permNo) throws SQLException {

        // A later renewal may reference this permit through
        // applications.prevperm.
        String checkRenewal =
                "SELECT COUNT(*) FROM applications WHERE prevperm = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement checkStmt =
                     conn.prepareStatement(checkRenewal)) {

            checkStmt.setString(1, permNo);

            try (ResultSet rs = checkStmt.executeQuery()) {

                rs.next();

                int renewalCount = rs.getInt(1);

                if (renewalCount > 0) {
                    System.out.println(
                            "Cannot delete permit. A later renewal depends on it."
                    );
                    return;
                }
            }
        }

        String deleteQuery =
                "DELETE FROM permits WHERE perm_no = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(deleteQuery)) {

            stmt.setString(1, permNo);

            int rows = stmt.executeUpdate();

            if (rows > 0) {
                System.out.println("Permit successfully deleted.");
            } else {
                System.out.println("No permit found.");
            }
        }
    }

    // Search

    public List<Permit> searchPermits(String keyword) throws SQLException {

        List<Permit> permits = new ArrayList<>();

        /*
         * Search by:
         * permit reference
         * application reference
         * applicant reference
         * firearm reference
         */
        String query =
                "SELECT p.* " +
                        "FROM permits p " +
                        "JOIN applications a ON p.app_no = a.app_no " +
                        "WHERE p.perm_no LIKE ? " +
                        "OR p.app_no LIKE ? " +
                        "OR a.appl_no LIKE ? " +
                        "OR a.gun_no LIKE ? " +
                        "ORDER BY p.issuedt DESC, p.perm_no";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            String searchValue = "%" + keyword + "%";

            for (int i = 1; i <= 4; i++) {
                stmt.setString(i, searchValue);
            }

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    permits.add(createPermitFromResultSet(rs));
                }
            }
        }

        return permits;
    }


    // Search with Date And/Or State

    public List<Permit> searchPermits(
            String keyword,
            LocalDate issueFrom,
            LocalDate issueTo,
            String permstat) throws SQLException {

        List<Permit> permits = new ArrayList<>();

        String query =
                "SELECT p.* " +
                        "FROM permits p " +
                        "JOIN applications a ON p.app_no = a.app_no " +
                        "WHERE (p.perm_no LIKE ? " +
                        "OR p.app_no LIKE ? " +
                        "OR a.appl_no LIKE ? " +
                        "OR a.gun_no LIKE ?) " +
                        "AND (? IS NULL OR p.issuedt >= ?) " +
                        "AND (? IS NULL OR p.issuedt <= ?) " +
                        "AND (? = '' OR p.permstat = ?) " +
                        "ORDER BY p.issuedt DESC, p.perm_no";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(query)) {

            String searchValue = "%" + keyword + "%";

            stmt.setString(1, searchValue);
            stmt.setString(2, searchValue);
            stmt.setString(3, searchValue);
            stmt.setString(4, searchValue);

            if (issueFrom == null) {
                stmt.setNull(5, Types.DATE);
                stmt.setNull(6, Types.DATE);
            } else {
                stmt.setDate(5, Date.valueOf(issueFrom));
                stmt.setDate(6, Date.valueOf(issueFrom));
            }

            if (issueTo == null) {
                stmt.setNull(7, Types.DATE);
                stmt.setNull(8, Types.DATE);
            } else {
                stmt.setDate(7, Date.valueOf(issueTo));
                stmt.setDate(8, Date.valueOf(issueTo));
            }

            stmt.setString(9, permstat == null ? "" : permstat);
            stmt.setString(10, permstat == null ? "" : permstat);

            try (ResultSet rs = stmt.executeQuery()) {

                while (rs.next()) {
                    permits.add(createPermitFromResultSet(rs));
                }
            }
        }

        return permits;
    }

    // Helper

    private Permit createPermitFromResultSet(ResultSet rs)
            throws SQLException {

        return new Permit(
                rs.getString("perm_no"),
                rs.getString("app_no"),
                rs.getDate("issuedt").toLocalDate(),
                rs.getDate("validfr").toLocalDate(),
                rs.getDate("validto").toLocalDate(),
                rs.getString("permstat")
        );
    }
}{
}
