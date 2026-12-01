package org.example;

import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class ApplicantCreateForm {

    private static final String URL = "jdbc:mysql://localhost:3306/g11_gunpermit";
    private static final String USER = "root";
    private static final String PASS = "p@ssword";

    static final Scanner in = new Scanner(System.in);

    static class Cancelled extends RuntimeException { }

    public static void main(String[] args) {
        create();
    }

    //Applicant Creation/Registration.
    public static void create(){
        System.out.println();
        System.out.println("Register a New Applicant");
        System.out.println("(Type 'cancel' at any prompt to stop)");

        try {
            List<String[]> localities = loadLocalities();

            Applicant applicant = new Applicant();
            applicant.setLastName(askRequired("Family name", 80));
            applicant.setFirstName(askRequired("Given name", 80));
            applicant.setMidName(askOptional("Middle name (leave blank if none)", 80));
            applicant.setBirthDate(askBirthDate());
            applicant.setAddress(askRequired("Current address", 200));

            String[] loc        = askLocality(localities);
            applicant.setLocCode(loc[0]);
            applicant.setLocName(loc[1]);

            applicant.setPhone(askOptional("Phone (leave blank if none)", 30));
            applicant.setRegDate(LocalDate.now()); //Sets to today's date.

            List<Applicant> matches = possibleMatches(applicant);
            if (!matches.isEmpty()) {
                System.out.println();
                System.out.println("Possible existing registrations:");
                for (Applicant m : matches) {
                    System.out.println("  " + m.getApplNo() + "  " + m.getFullName()
                            + "  born " + m.getBirthDate() + "  " + m.getAddress()
                            + "  (" + m.getLocCode() + ")");
                }
                System.out.println("This may be the same person.");
                if (!askYesNo("Register as a NEW applicant anyway?")) {
                    System.out.println("Not saved.");
                    return;
                }
            }

            //Registration Review & Confirmation
            System.out.println();
            System.out.println("Review Registration:");
            System.out.println("  Name         : " + applicant.getFullName());
            System.out.println("  Birth date   : " + applicant.getBirthDate());
            System.out.println("  Address      : " + applicant.getAddress());
            System.out.println("  Locality     : " + applicant.getLocCode() + " - " + applicant.getLocName());
            System.out.println("  Phone        : " + (applicant.getPhone() == null ? "(none)" : applicant.getPhone()));
            System.out.println("  Registered on: " + applicant.getRegDate());
            if (!askYesNo("Register Applicant?")) {
                System.out.println("Not saved.");
                return;
            }

            save(applicant);
            System.out.println("Saved. Applicant reference: " + applicant.getApplNo());

        } catch (Cancelled c) {
            System.out.println("Registration Cancelled");
        } catch (IllegalStateException ex) {
            System.out.println("Not saved: " + ex.getMessage());
        } catch (SQLException ex){
            if (ex.getErrorCode() == 1062) {
                System.out.println("Not saved: database already has this reference no.");
            } else if (ex.getErrorCode() == 1452) {
                System.out.println("Not saved: the selected locality no longer exists.");
            } else {
                System.out.println("Database error: " + ex.getMessage());
            }
        }
    }

    static String ask(String prompt) {
        System.out.println(prompt);
        String s = in.nextLine().trim();
        if (s.equalsIgnoreCase("cancel")) {
            throw new Cancelled();
        }
        return s;
    }


    private static String askRequired(String label, int max){
        while (true){
            String s = ask(label + ": ");
            if (s.isEmpty()) {
                System.out.println(" " + label + " is required");
            } else if (s.length() > max) {
                System.out.println(" " + label + " cannot be longer than " + max + " characters.");
            } else {
                return s;
            }
        }
    }

    static String askOptional(String label, int max) {
        while (true) {
            String s = ask(label + ": ");
            if (s.isEmpty()) {
                return null;
            }

            if (s.length() > max) {
                System.out.println(label + " cannot be longer than " + max + " characters.");
            } else {
                return s;
            }
        }
    }

    private static LocalDate askBirthDate() {
        while (true){
            String s = ask("Birth date (YYYY-MM-DD): ");

            try {
                LocalDate d = LocalDate.parse(s);
                if (!d.isBefore(LocalDate.now())) {
                    System.out.println("Invalid date.");
                } else {
                    return d;
                }
            } catch (DateTimeParseException ex) {
                System.out.println(" Invalid Date. Use the format YYYY-MM-DD, ex. 2004-04-22");
            }
        }
    }

    private static int askChoice(String label, int max) {
        while (true) {
            String s = ask(label + " (1-" + max + "): ");
            try {
                int n = Integer.parseInt(s);
                if (n >= 1 && n <= max) {
                    return n;
                }
            } catch (NumberFormatException ignored) { }
            System.out.println(" Enter a number from 1 to " + max + ".");
        }
    }

    //List of valid locality codes
    private static String[] askLocality(List<String[]> localities) {
        System.out.println("Available locality codes:"); //Show list of localities
        for (String[] l : localities) {
            System.out.println("  " + l[0] + "  (" + l[1] + ")");
        }
        while (true) {
            String code = ask("Current locality code: ");
            for (String[] l : localities) {
                if (l[0].equalsIgnoreCase(code)) {
                    System.out.println("  -> " + l[0] + " - " + l[1]);
                    return l;
                }
            }
            System.out.println("  Unknown code. Enter one of the codes listed above.");
        }
    }

    static boolean askYesNo(String question) {
        while (true) {
            String s = ask(question + " (y/n): ");
            if (s.equalsIgnoreCase("y")) return true;
            if (s.equalsIgnoreCase("n")) return false;
            System.out.println(" Please enter y or n.");
        }
    }

    //Database Connection
    static Connection connect() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }

    //Locality Codes and Names within the Database
    static List<String[]> loadLocalities() throws SQLException {
        String sql = "SELECT loccode, locname FROM localities ORDER BY loccode";
        List<String[]> list = new ArrayList<>();
        List<String> seen = new ArrayList<>();
        try (Connection con = connect();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String code = rs.getString(1);
                if (!seen.contains(code)) {
                    seen.add(code);
                    list.add(new String[]{code, rs.getString(2)});
                }
            }
        }
        return list;
    }

    //Check for name matches.
    private static List<Applicant> possibleMatches(Applicant a) throws SQLException {
        String sql = ApplicantSearch.SELECT_APPLICANT
                + " WHERE (a.lastname = ? AND a.frstname = ?) OR (a.birthdt = ? AND a.lastname = ?) "
                + "ORDER BY a.lastname, a.frstname, a.appl_no LIMIT 10";
        List<Applicant> matches = new ArrayList<>();
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, a.getLastName());
            ps.setString(2, a.getFirstName());
            ps.setDate(3, Date.valueOf(a.getBirthDate()));
            ps.setString(4, a.getLastName());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    matches.add(ApplicantSearch.fromRow(rs));
                }
            }
        }
        return matches;
    }

    private static void save(Applicant a) throws SQLException {
        try (Connection con = connect()) {
            con.setAutoCommit(false);
            try {
                String conflict = findLocalityConflict(con, a.getLocCode(), a.getLocName());
                if (conflict != null) {
                    throw new IllegalStateException("locality code " + a.getLocCode()
                            + " is already stored with the name \"" + conflict
                            + "\". Fix the inconsistent name first.");
                }

                String applNo = nextApplNo(con);

                String sql = "INSERT INTO applicants (appl_no, lastname, frstname, midname, "
                        + "birthdt, address, loccode, phone, regdate) "
                        + "VALUES (?,?,?,?,?,?,?,?,?)";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setString(1, applNo);
                    ps.setString(2, a.getLastName());
                    ps.setString(3, a.getFirstName());
                    ps.setString(4, a.getMidName());
                    ps.setDate(5, Date.valueOf(a.getBirthDate()));
                    ps.setString(6, a.getAddress());
                    ps.setString(7, a.getLocCode());
                    ps.setString(8, a.getPhone());
                    ps.setDate(9, Date.valueOf(a.getRegDate()));
                    ps.executeUpdate();
                }
                con.commit();
                a.setApplNo(applNo);
            } catch (SQLException | RuntimeException ex) {
                con.rollback();
                throw ex;
            }
        }
    }

    //Next given Application no.
    private static String nextApplNo(Connection con) throws SQLException {
        String sql = "SELECT MAX(CAST(SUBSTRING(appl_no, 4) AS UNSIGNED)) "
                + "FROM applicants WHERE appl_no REGEXP '^AP-[0-9]+$' FOR UPDATE";
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return String.format("AP-%05d", rs.getInt(1) + 1);
        }
    }

    //So that locality code doesn't repeat in the selection
    private static String findLocalityConflict(Connection con, String code, String name)
            throws SQLException {
        String sql = "SELECT locname FROM applicants WHERE loccode = ? AND locname <> ? LIMIT 1";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setString(2, name);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }
}
