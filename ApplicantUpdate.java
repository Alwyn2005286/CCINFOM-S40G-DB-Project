package org.example;

import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Objects;

//Edit Applicant Records
public class ApplicantUpdate {

    public static void update() {
        System.out.println();
        System.out.println("Update Applicant");

        try {
            String applNo = ApplicantSearch.pickApplicant();
            if (applNo == null) {
                return;
            }

            List<String[]> localities = ApplicantCreateForm.loadLocalities();
            Applicant old = ApplicantSearch.findByNo(applNo);
            if (old == null) {
                System.out.println("That applicant record no longer exists.");
                return;
            }

            System.out.println();
            System.out.println("Editing " + applNo + ". Press Enter to keep a value.");
            System.out.println("Any Applications made prior to the edit will retain the old locality.");
            System.out.println();

            // edit starts as a copy of old, then the setters apply the edits
            Applicant edit = copyOf(old);
            edit.setLastName(editRequired("Last name", old.getLastName(), 80));
            edit.setFirstName(editRequired("Given name", old.getFirstName(), 80));
            edit.setMidName(editOptional("Middle name", old.getMidName(), 80));
            edit.setBirthDate(editBirth(old.getBirthDate()));
            edit.setAddress(editRequired("Current address", old.getAddress(), 200));
            String[] loc = editLocality(localities, old.getLocCode(), old.getLocName());
            edit.setLocCode(loc[0]);
            edit.setLocName(loc[1]);
            edit.setPhone(editOptional("Phone", old.getPhone(), 30));

            if (!hasChanges(old, edit)) {
                System.out.println();
                System.out.println("Nothing was changed.");
                return;
            }

            // Shows only what changes
            System.out.println();
            System.out.println("Changes to be saved:");
            showChange("Last name", old.getLastName(), edit.getLastName());
            showChange("Given name", old.getFirstName(), edit.getFirstName());
            showChange("Middle name", old.getMidName(), edit.getMidName());
            showChange("Birth date", old.getBirthDate(), edit.getBirthDate());
            showChange("Address", old.getAddress(), edit.getAddress());
            showChange("Locality", old.getLocCode() + " - " + old.getLocName(),
                    edit.getLocCode() + " - " + edit.getLocName());
            showChange("Phone", old.getPhone(), edit.getPhone());

            if (!ApplicantCreateForm.askYesNo("Save these changes?")) {
                System.out.println("Not saved.");
                return;
            }

            if (save(old, edit) == 1) {
                System.out.println("Saved. Applicant " + applNo + " was updated.");
            } else {
                // Someone else changed or removed the record after it was loaded
                System.out.println("Not saved: this applicant was changed or removed by someone");
                System.out.println("Please try again.");
            }

        } catch (ApplicantCreateForm.Cancelled c) {
            System.out.println("Cancelled. Nothing was saved.");
        } catch (SQLException ex) {
            System.out.println("Database error: " + ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Edit prompts: Enter keeps the current value
    // ------------------------------------------------------------------
    private static String editRequired(String label, String current, int max) {
        while (true) {
            String s = ApplicantCreateForm.ask(label + " [" + current + "]: ");
            if (s.isEmpty()) {
                return current;
            }
            if (s.length() > max) {
                System.out.println("  Must be at most " + max + " characters.");
            } else {
                return s;
            }
        }
    }

    //Enter keeps the value, "-" clears it (stored as blank).
    private static String editOptional(String label, String current, int max) {
        while (true) {
            String s = ApplicantCreateForm.ask(label + " [" + show(current)
                    + "] (Just type Enter in order to keep current info and Type '-' to set the info to null): ");
            if (s.isEmpty()) {
                return current;
            }
            if (s.equals("-")) {
                return null;
            }
            if (s.length() > max) {
                System.out.println("  Must be at most " + max + " characters.");
            } else {
                return s;
            }
        }
    }

    private static LocalDate editBirth(LocalDate current) {
        while (true) {
            String s = ApplicantCreateForm.ask("Birth date [" + current + "] (YYYY-MM-DD): ");
            if (s.isEmpty()) {
                return current;
            }
            try {
                LocalDate d = LocalDate.parse(s);
                if (!d.isBefore(LocalDate.now())) {
                    System.out.println("  Birth date must be in the past.");
                } else {
                    return d;
                }
            } catch (DateTimeParseException ex) {
                System.out.println("  Invalid date. Use the format YYYY-MM-DD, e.g. 2004-04-22.");
            }
        }
    }

    //Edit Locality.
    private static String[] editLocality(List<String[]> localities, String curCode, String curName) {
        System.out.println("Locality codes:");
        for (String[] l : localities) {
            System.out.println("  " + l[0] + "  (" + l[1] + ")");
        }
        while (true) {
            String code = ApplicantCreateForm.ask("Locality code [" + curCode + " - " + curName
                    + "] Press Enter to keep current: ");
            if (code.isEmpty()) {
                return new String[]{curCode, curName};
            }
            for (String[] l : localities) {
                if (l[0].equalsIgnoreCase(code)) {
                    System.out.println("  -> " + l[0] + " - " + l[1]);
                    return new String[]{l[0], l[1]};
                }
            }
            System.out.println("  Unknown code. Enter one of the codes listed above.");
        }
    }


    //Make a copy of the record to be edited.
    private static Applicant copyOf(Applicant a) {
        return new Applicant(a.getApplNo(), a.getLastName(), a.getFirstName(), a.getMidName(),
                a.getBirthDate(), a.getAddress(), a.getLocCode(), a.getLocName(),
                a.getPhone(), a.getRegDate());
    }

    //Compares the Copy of the record to the Edited to log the changes.
    private static boolean hasChanges(Applicant a, Applicant b) {
        return !(Objects.equals(a.getLastName(), b.getLastName())
                && Objects.equals(a.getFirstName(), b.getFirstName())
                && Objects.equals(a.getMidName(), b.getMidName())
                && Objects.equals(a.getBirthDate(), b.getBirthDate())
                && Objects.equals(a.getAddress(), b.getAddress())
                && Objects.equals(a.getLocCode(), b.getLocCode())
                && Objects.equals(a.getLocName(), b.getLocName())
                && Objects.equals(a.getPhone(), b.getPhone()));
    }

    //Show which fields were changed.
    private static void showChange(String label, Object oldValue, Object newValue) {
        if (!Objects.equals(oldValue, newValue)) {
            System.out.println("  " + String.format("%-12s", label) + ": "
                    + show(oldValue) + "  ->  " + show(newValue));
        }
    }

    //Show field values.
    private static String show(Object value) {
        return value == null ? "(none)" : value.toString();
    }

    // Database
    private static int save(Applicant old, Applicant edit) throws SQLException {
        String sql = "UPDATE applicants SET lastname = ?, frstname = ?, midname = ?, "
                + "birthdt = ?, address = ?, loccode = ?, phone = ? "
                + "WHERE appl_no = ? "
                + "AND lastname <=> ? AND frstname <=> ? AND midname <=> ? "
                + "AND birthdt <=> ? AND address <=> ? AND loccode <=> ? "
                + "AND phone <=> ?";
        try (Connection con = ApplicantCreateForm.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            // new values for fields
            ps.setString(1, edit.getLastName());
            ps.setString(2, edit.getFirstName());
            ps.setString(3, edit.getMidName());
            ps.setDate(4, Date.valueOf(edit.getBirthDate()));
            ps.setString(5, edit.getAddress());
            ps.setString(6, edit.getLocCode());
            ps.setString(7, edit.getLocName());
            ps.setString(8, edit.getPhone());

            // which record, fields, and the values it must still have
            ps.setString(9, old.getApplNo());
            ps.setString(10, old.getLastName());
            ps.setString(11, old.getFirstName());
            ps.setString(12, old.getMidName());
            ps.setDate(13, Date.valueOf(old.getBirthDate()));
            ps.setString(14, old.getAddress());
            ps.setString(15, old.getLocCode());
            ps.setString(16, old.getLocName());
            ps.setString(17, old.getPhone());
            return ps.executeUpdate();
        }
    }
}