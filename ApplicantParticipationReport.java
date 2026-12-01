package org.example;

import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;


public class ApplicantParticipationReport {

    // Application Kinds
    private static final String[] appKind = {"New", "Renewal", "Replacement"};

    //One Report Row
    private static class Row {
        final Applicant applicant = new Applicant();
        int applicationCount;
        int firearmCount;
    }

    public static void run() {
        System.out.println();
        System.out.println("Applicant Application Participation Report");
        System.out.println("(type 'cancel' to stop. Leave filters blank for any.)");

        try {
            List<String[]> localities = ApplicantCreateForm.loadLocalities();

            LocalDate first = askDate("First application date (YYYY-MM-DD)", null);
            LocalDate last  = askDate("Last application date (YYYY-MM-DD)", first);

            String ref = ApplicantCreateForm.askOptional("Applicant No. (blank = any)", 16);
            if (ref != null) {
                ref = ref.toUpperCase();
            }
            String family  = ApplicantCreateForm.askOptional("Last name (blank = any)", 80);
            String locCode = ApplicantSearch.askOptionalLocality(localities);
            String kind    = askKind();
            int minimum    = askMinimum();

            printHeader(first, last, ref, family, locCode, kind, minimum);

            List<Row> rows = query(first, last, ref, family, locCode, kind, minimum);
            if (rows.isEmpty()) {
                System.out.println("No applicants matched the selections.");
                return;
            }

            //Prints Applicant No., Last Name, Given Name, Current Locality, Applications, Owned Firearms
            System.out.printf("%-10s %-18s %-16s %-26s %12s %17s%n",
                    "Applicant", "Last name", "Given name", "Current locality",
                    "Applications", "Owned Firearms");
            for (Row r : rows) {
                Applicant a = r.applicant;
                System.out.printf("%-10s %-16s %-16s %-26s %12d %17d%n",
                        a.getApplNo(), a.getLastName(), a.getFirstName(),
                        a.getLocCode() + " - " + a.getLocName(),
                        r.applicationCount, r.firearmCount);
            }
            System.out.println();
            System.out.println(rows.size() + " applicant(s) listed.");
        } catch (ApplicantCreateForm.Cancelled c) {
            System.out.println("Cancelled.");
        } catch (SQLException ex) {
            System.out.println("Database error: " + ex.getMessage());
        }
    }

    // Input
    private static LocalDate askDate(String label, LocalDate notBefore) {
        while (true) {
            String s = ApplicantCreateForm.ask(label + ": ");
            try {
                LocalDate d = LocalDate.parse(s);
                if (notBefore != null && d.isBefore(notBefore)) {
                    System.out.println("  The last date cannot be earlier than the first date ("
                            + notBefore + ").");
                } else {
                    return d;
                }
            } catch (DateTimeParseException ex) {
                System.out.println("  Invalid date. Use the format yyyy-MM-dd, e.g. 2024-06-30.");
            }
        }
    }

    //Ask for the Application Kind (New, Renewal, Replacement)
    private static String askKind() {
        System.out.println("Application kind (Leave blank for all options):");
        for (int i = 0; i < appKind.length; i++) {
            System.out.println("  " + (i + 1) + ") " + appKind[i]);
        }
        while (true) {
            String s = ApplicantCreateForm.ask("Input Number: ");
            if (s.isEmpty()) {
                return null;
            }
            try {
                int n = Integer.parseInt(s);
                if (n >= 1 && n <= appKind.length) {
                    return appKind[n - 1];
                }
            } catch (NumberFormatException ignored) { }
            System.out.println("  Enter a number from 1 to 3, or leave blank.");
        }
    }

    //Minimum Application Count of the Applicants.
    private static int askMinimum() {
        while (true) {
            String s = ApplicantCreateForm.ask("Minimum application count (Leaving blank means it is equal to 0: ");
            if (s.isEmpty()) {
                return 0;
            }
            try {
                int n = Integer.parseInt(s);
                if (n >= 0) {
                    return n;
                }
            } catch (NumberFormatException ignored) { }
            System.out.println("  Enter a number that is 0 or greater.");
        }
    }

    // Output
    private static void printHeader(LocalDate first, LocalDate last, String ref, String family,
                                    String locCode, String kind, int minimum) {
        System.out.println();
        System.out.println("=== Report 1: Applicant Application Participation ===");
        System.out.println("Application dates: " + first + " to " + last);
        System.out.println("Applicants included: registered on or before " + last);
        System.out.println("Filters: reference=" + (ref == null ? "any" : ref)
                + ", last name=" + (family == null ? "any" : family)
                + ", locality=" + (locCode == null ? "any" : locCode)
                + ", kind=" + (kind == null ? "all" : kind));
        System.out.println("Minimum application count: " + minimum);
        System.out.println();
    }

    // Query
    private static List<Row> query(LocalDate first, LocalDate last, String ref,
                                        String family, String locCode, String kind,
                                        int minimum) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT a.appl_no, a.lastname, a.frstname, a.loccode, l.locname, "
                        + "COUNT(p.app_no) AS app_count, COUNT(DISTINCT p.gun_no) AS gun_count "
                        + "FROM applicants a "
                        + "JOIN localities l ON l.loccode = a.loccode "
                        + "LEFT JOIN applications p ON p.appl_no = a.appl_no "
                        + "AND p.appdate BETWEEN ? AND ?");
        List<Object> params = new ArrayList<>();
        params.add(Date.valueOf(first));
        params.add(Date.valueOf(last));

        if (kind != null) {
            sql.append(" AND p.appkind = ?");
            params.add(kind);
        }

        sql.append(" WHERE a.regdate <= ?");
        params.add(Date.valueOf(last));

        if (ref != null) {
            sql.append(" AND a.appl_no = ?");
            params.add(ref);
        }
        if (family != null) {
            sql.append(" AND a.lastname LIKE ?");
            params.add("%" + family + "%");
        }
        if (locCode != null) {
            sql.append(" AND a.loccode = ?");
            params.add(locCode);
        }

        sql.append(" GROUP BY a.appl_no, a.lastname, a.frstname, a.loccode, l.locname"
                + " HAVING COUNT(p.app_no) >= ?"
                + " ORDER BY app_count DESC, a.appl_no");
        params.add(minimum);

        List<Row> rows = new ArrayList<>();
        try (Connection con = ApplicantCreateForm.connect();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Row r = new Row();
                    r.applicant.setApplNo(rs.getString("appl_no"));
                    r.applicant.setLastName(rs.getString("lastname"));
                    r.applicant.setFirstName(rs.getString("frstname"));
                    r.applicant.setLocCode(rs.getString("loccode"));
                    r.applicant.setLocName(rs.getString("locname"));
                    r.applicationCount = rs.getInt("app_count");
                    r.firearmCount = rs.getInt("gun_count");
                    rows.add(r);
                }
            }
        }
        return rows;
    }
}