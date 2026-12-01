package org.example;

import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class ApplicantSearch {

    private static final int Max_Rows = 50;

    static final String SELECT_APPLICANT =
            "SELECT a.appl_no, a.lastname, a.frstname, a.midname, a.birthdt, a.address, a.loccode, l.locname, a.phone, a.regdate "
                    + "FROM applicants a JOIN localities l ON l.loccode = a.loccode";

    public static void search() {
        System.out.println();
        System.out.println("Search Applicants");
        try {
            String applNo = pickApplicant();
            if (applNo != null) {
                showDetails(applNo);
            }
        } catch (ApplicantCreateForm.Cancelled c) {
            System.out.println("Cancelled.");
        } catch (SQLException ex) {
            System.out.println("Database error: " + ex.getMessage());
        }
    }

    static String pickApplicant() throws SQLException {
        System.out.println("(leave a filter blank to skip it. Type 'cancel' to stop)");

        List<String[]> localities = ApplicantCreateForm.loadLocalities();

        String ref      = ApplicantCreateForm.askOptional("Applicant No (e.g. AP-00012)", 16);
        String name     = ApplicantCreateForm.askOptional("Last or Given name", 80);
        LocalDate birth = askOptionalDate("Birth date (YYYY-MM-DD)");
        String phone    = ApplicantCreateForm.askOptional("Phone", 30);
        String locCode  = askOptionalLocality(localities);

        List<Applicant> rows = find(ref == null ? null : ref.toUpperCase(),
                name, birth, phone, locCode);

        // No matches
        if (rows.isEmpty()) {
            System.out.println();
            System.out.println("No applicants matched these filters.");
            return null;
        }

        boolean truncated = rows.size() > Max_Rows;
        if (truncated) {
            rows = rows.subList(0, Max_Rows);
        }
        printList(rows);
        if (truncated) {
            System.out.println("Showing the first " + Max_Rows
                    + " matches.");
        }

        // Select one row
        while (true) {
            String s = ApplicantCreateForm.ask(
                    "Enter a Entry number to select an applicant (0 to go back): ");
            try {
                int n = Integer.parseInt(s);
                if (n == 0) {
                    return null;
                }
                if (n >= 1 && n <= rows.size()) {
                    return rows.get(n - 1).getApplNo();
                }
            } catch (NumberFormatException ignored) { }
            System.out.println("  Enter a Entry number from 0 to " + rows.size() + ".");
        }
    }

    //Optional Filters
    private static LocalDate askOptionalDate(String label) {
        while (true) {
            String s = ApplicantCreateForm.ask(label + ": ");
            if (s.isEmpty()) {
                return  null;
            }
            try {
                return LocalDate.parse(s);
            } catch (DateTimeParseException ex){
                System.out.println(" Invalid Date. Use YYYY-MM-DD, ex. 2004-04-22 or just leave blank");
            }
        }
    }

    static String askOptionalLocality(List<String[]> localities) {
        System.out.println("Locality Codes:");
        for (String[] l : localities) {
            System.out.println(" " + l[0] + " (" + l[1] + ")");
        }
        while (true) {
            String code = ApplicantCreateForm.ask("Current locality code. Leave blank for any locality");
            if (code.isEmpty()) {
                return null;
            }

            for (String[] l : localities) {
                if (l[0].equalsIgnoreCase(code)) {
                    return l[0];
                }
            }
            System.out.println(" Unknown code. Enter one of the listed above or leave blank.");
        }
    }

    //Database

    static Applicant fromRow(ResultSet rs) throws SQLException {
        Applicant a = new Applicant();
        a.setApplNo(rs.getString("appl_no"));
        a.setLastName(rs.getString("lastname"));
        a.setFirstName(rs.getString("frstname"));
        a.setMidName(rs.getString("midname"));
        a.setBirthDate(rs.getDate("birthdt").toLocalDate());
        a.setAddress(rs.getString("address"));
        a.setLocCode(rs.getString("loccode"));
        a.setLocName(rs.getString("locname"));
        a.setPhone(rs.getString("phone"));
        a.setRegDate(rs.getDate("regdate").toLocalDate());
        return a;
    }

    // Find Applicant by Applicant No. Return null if does not exist.
    static Applicant findByNo(String applNo) throws SQLException {
        String sql = SELECT_APPLICANT + " WHERE appl_no = ?";
        try (Connection con = ApplicantCreateForm.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, applNo);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? fromRow(rs) : null;
            }
        }
    }

    private static List<Applicant> find(String applNo, String name, LocalDate birth,
                                        String phone, String locCode) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT_APPLICANT + " WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (applNo != null) {
            sql.append(" AND appl_no = ?");
            params.add(applNo);
        }
        if (name != null) {
            sql.append(" AND (lastname LIKE ? OR frstname LIKE ?)");
            params.add("%" + name + "%");
            params.add("%" + name + "%");
        }
        if (birth != null) {
            sql.append(" AND birthdt = ?");
            params.add(Date.valueOf(birth));
        }
        if (phone != null) {
            sql.append(" AND phone LIKE ?");
            params.add("%" + phone + "%");
        }
        if (locCode != null) {
            sql.append(" AND loccode = ?");
            params.add(locCode);
        }
        sql.append(" ORDER BY lastname, frstname, appl_no LIMIT ").append(Max_Rows + 1);

        List<Applicant> rows = new ArrayList<>();
        try (Connection con = ApplicantCreateForm.connect();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(fromRow(rs));
                }
            }
        }
        return rows;
    }

    private static void printList(List<Applicant> rows) {
        String[] headers = {"#", "Applicant No.", "Last name", "Given name",
                "Birth date", "Locality", "Registered"};

        List<String[]> table = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            Applicant a = rows.get(i);
            table.add(new String[]{String.valueOf(i + 1), a.getApplNo(), a.getLastName(),
                    a.getFirstName(), a.getBirthDate().toString(),
                    a.getLocCode() + " - " + a.getLocName(), a.getRegDate().toString()});
        }

        int[] width = new int[headers.length];
        for (int c = 0; c < headers.length; c++) {
            width[c] = headers[c].length();
            for (String[] row : table) {
                width[c] = Math.max(width[c], row[c].length());
            }
        }

        System.out.println();
        printRow(headers, width);
        int total = 2 * (headers.length - 1);
        for (int w : width) {
            total += w;
        }
        System.out.println("-".repeat(total));
        for (String[] row : table) {
            printRow(row, width);
        }
        System.out.println();
    }

    private static void printRow(String[] cells, int[] width) {
        StringBuilder sb = new StringBuilder();
        for (int c = 0; c < cells.length; c++) {
            sb.append(String.format("%-" + width[c] + "s", cells[c]));
            if (c < cells.length - 1) {
                sb.append("  ");
            }
        }
        System.out.println(sb);
    }

    //Shows details of one saved profile
    private static void showDetails(String applNo) throws SQLException {
        Applicant a = findByNo(applNo);
        if (a == null) {
            System.out.println("That applicant record no longer exists.");
            return;
        }

        System.out.println();
        System.out.println("--- Applicant " + a.getApplNo() + " ---");
        System.out.println("  Name         : " + a.getFullName());
        System.out.println("  Birth date   : " + a.getBirthDate());
        System.out.println("  Address      : " + a.getAddress());
        System.out.println("  Locality     : " + a.getLocCode() + " - " + a.getLocName());
        System.out.println("  Phone        : " + (a.getPhone() == null ? "(none)" : a.getPhone()));
        System.out.println("  Registered on: " + a.getRegDate());

        // Application references for this applicant (read only)
        String appSql = "SELECT app_no, appdate, appkind, appstat FROM applications "
                + "WHERE appl_no = ? ORDER BY appdate DESC, app_no";
        try (Connection con = ApplicantCreateForm.connect();
             PreparedStatement ps = con.prepareStatement(appSql)) {
            ps.setString(1, applNo);
            try (ResultSet rs = ps.executeQuery()) {
                System.out.println();
                System.out.println("  Applications:");
                boolean any = false;
                while (rs.next()) {
                    any = true;
                    System.out.printf("    %-12s %s  %-12s %s%n", rs.getString("app_no"),
                            rs.getDate("appdate"), rs.getString("appkind"),
                            rs.getString("appstat"));
                }
                if (!any) {
                    System.out.println("    No applications are recorded for this applicant.");
                }
            }
        }
    }
}
