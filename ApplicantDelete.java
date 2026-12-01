package org.example;

import java.sql.*;

//Delete Erroneous Applicant Record
public class ApplicantDelete {

    public static void delete() {
        System.out.println();
        System.out.println("--- Delete Applicant ---");
        System.out.println("Only an erroneous registration with no applications can be deleted.");

        try {
            String applNo = ApplicantSearch.pickApplicant();
            if (applNo == null) {
                return;
            }

            Applicant a = ApplicantSearch.findByNo(applNo);
            if (a == null) {
                System.out.println("That applicant record no longer exists.");
                return;
            }

            System.out.println();
            System.out.println("Selected applicant " + a.getApplNo() + ":");
            System.out.println("  Name         : " + a.getFullName());
            System.out.println("  Birth date   : " + a.getBirthDate());
            System.out.println("  Address      : " + a.getAddress());
            System.out.println("  Locality     : " + a.getLocCode() + " - " + a.getLocName());
            System.out.println("  Registered on: " + a.getRegDate());

            // Block deletion when applications exist, with a clear reason
            int apps = countApplications(a.getApplNo());
            if (apps > 0) {
                System.out.println();
                System.out.println("Cannot delete: this applicant has " + apps
                        + " application(s) on record.");
                System.out.println("Registrations with application history are kept so that history"
                        + " is not lost.");
                return;
            }

            // Strong confirmation: the user must type the Application No.
            System.out.println();
            System.out.println("This permanently removes the registration and cannot be undone.");
            String typed = ApplicantCreateForm.ask("Type " + a.getApplNo()
                    + " to confirm deletion (or 'cancel'): ");
            if (!typed.equalsIgnoreCase(a.getApplNo())) {
                System.out.println("The reference did not match. Nothing was deleted.");
                return;
            }

            try {
                if (remove(a.getApplNo()) == 1) {
                    System.out.println("Deleted. Applicant " + a.getApplNo() + " was removed.");
                } else {
                    System.out.println("Nothing was deleted: the record was already removed.");
                }
            } catch (SQLException ex) {
                if (ex.getErrorCode() == 1451) {
                    System.out.println("Not deleted: an application now refers to this applicant.");
                } else {
                    throw ex;
                }
            }

        } catch (ApplicantCreateForm.Cancelled c) {
            System.out.println("Cancelled. Nothing was deleted.");
        } catch (SQLException ex) {
            System.out.println("Database error: " + ex.getMessage());
        }
    }

    // Database
    private static int countApplications(String applNo) throws SQLException {
        String sql = "SELECT COUNT(*) FROM applications WHERE appl_no = ?";
        try (Connection con = ApplicantCreateForm.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, applNo);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static int remove(String applNo) throws SQLException {
        String sql = "DELETE FROM applicants WHERE appl_no = ?";
        try (Connection con = ApplicantCreateForm.connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, applNo);
            return ps.executeUpdate();
        }
    }
}