import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

public class Member3CLI {

    private static final ApplicationDAO applicationDAO = new ApplicationDAO();
    private static final SubmissionDAO submissionDAO = new SubmissionDAO();
    private static final DecisionReportDAO decisionReportDAO = new DecisionReportDAO();

    public static void run() {
        boolean inMenu = true;
        while (inMenu) {
            System.out.println();
            System.out.println("Member 3: Applications, Documentary Submissions and Decision Reporting");
            System.out.println("  --- Applications ---");
            System.out.println("  1) Create New Application");
            System.out.println("  2) Search / View Application Details");
            System.out.println("  3) Update Application / Enter Decision");
            System.out.println("  4) Delete Erroneous Application");
            System.out.println("  --- Documentary Submissions ---");
            System.out.println("  5) Add Documentary Submission");
            System.out.println("  6) Search / View Submissions");
            System.out.println("  7) Update / Review Submission");
            System.out.println("  8) Delete Erroneous Submission");
            System.out.println("  --- Reporting ---");
            System.out.println("  9) Report 3: Application Workload by Locality, Kind, and State");
            System.out.println("  0) Back to Main Menu");
            System.out.print("Choice: ");
            String choice = Main.in.nextLine().trim();

            switch (choice) {
                case "1" -> createApplication();
                case "2" -> searchAndViewApplications();
                case "3" -> updateApplication();
                case "4" -> deleteApplication();
                case "5" -> createSubmission();
                case "6" -> searchSubmissions();
                case "7" -> updateSubmission();
                case "8" -> deleteSubmission();
                case "9" -> runReport3();
                case "0" -> inMenu = false;
                default -> System.out.println("Invalid choice. Enter 0 to 9.");
            }
        }
    }

  
    // CREATE APPLICATION

    private static void createApplication() {
        System.out.println("\n--- Create New Application ---");
        try {
            if (!displayExistingApplicants()) {
                System.out.println("Cannot create application: no registered applicants exist.");
                return;
            }
            if (!displayExistingFirearms()) {
                System.out.println("Cannot create application: no registered firearms exist.");
                return;
            }
            if (!displayExistingLocalities()) {
                System.out.println("Cannot create application: no localities exist in the database.");
                return;
            }

            String appNo = readRequiredString("Application Reference (APP_NO): ");
            String applNo = readRequiredString("Applicant Reference (APPL_NO): ");
            String gunNo = readRequiredString("Firearm Reference (GUN_NO): ");
            String locCode = readRequiredString("Application-Time Locality Code (LOCCODE): ");
            LocalDate appDate = readRequiredDate("Application Date (YYYY-MM-DD): ");
            String appKind = promptAppKind(false);

            String proofRef = null;
            LocalDate proofDt = null;
            String prevPerm = null;
            String renWhy = null;
            LocalDate lostDate = null;
            String lossRef = null;

            switch (appKind) {
                case "New" -> {
                    System.out.println("New Application Supporting Facts (do leave blank if pending submission):");
                    proofRef = readOptionalString("  Proof Reference (PROOFREF): ");
                    proofDt = readOptionalDate("  Proof Date (YYYY-MM-DD, optional): ");
                }
                case "Renewal" -> {
                    System.out.println("Renewal Supporting Facts (do leave blank if pending submission):");
                    displayEligiblePrecedingPermits(applNo, gunNo);
                    prevPerm = readOptionalString("  Preceding Permit Reference (PREVPERM): ");
                    renWhy = readOptionalString("  Renewal Reason (RENWHY): ");
                }
                case "Replacement" -> {
                    System.out.println("Lost-Document Replacement Supporting Facts (do leave blank if pending submission):");
                    lostDate = readOptionalDate("  Loss Date (YYYY-MM-DD, optional): ");
                    lossRef = readOptionalString("  Incident/Loss Reference (LOSSREF): ");
                }
            }

            Application app = new Application(
                    appNo, applNo, gunNo, appDate,
                    appKind, "Submitted", null,
                    locCode, proofRef, proofDt,
                    prevPerm, renWhy, lostDate, lossRef
            );

            applicationDAO.createApplication(app);
            System.out.println("Application " + appNo + " created with initial state 'Submitted'.");
        } catch (Exception e) {
            System.out.println("Failed to create application: " + e.getMessage());
        }
    }

   
    // SEARCH / VIEW APPLICATIONS
    
    private static void searchAndViewApplications() {
        System.out.println("\n--- Search / View Applications (Press Enter to skip any filter) ---");
        try {
            String appNo = readOptionalString("Application Reference (partial/exact APP_NO): ");
            String applNo = readOptionalString("Applicant Reference (exact APPL_NO): ");
            String gunNo = readOptionalString("Firearm Reference (exact GUN_NO): ");
            LocalDate dateFrom = readOptionalDate("Application Date From (YYYY-MM-DD): ");
            LocalDate dateTo = readOptionalDate("Application Date To (YYYY-MM-DD): ");
            String appKind = promptAppKind(true);
            String locCode = readOptionalString("Application-Time Locality Code (LOCCODE): ");
            String appStat = promptAppStat(true);

            List<ApplicationDAO.ApplicationDetail> results = applicationDAO.searchApplications(
                    appNo, applNo, gunNo, dateFrom, dateTo, appKind, locCode, appStat
            );

            if (results.isEmpty()) {
                System.out.println("No applications matched your search criteria.");
                return;
            }

            System.out.println("\nMatching Applications (ordered by newest APPDATE, then APP_NO):");
            System.out.printf("%-12s | %-10s | %-22s | %-10s | %-10s | %-11s | %-8s | %-12s | %-10s%n",
                    "APP_NO", "APPL_NO", "APPLICANT", "GUN_NO", "APPDATE", "KIND", "LOCCODE", "STATE", "DECDATE");
            System.out.println("-".repeat(122));

            for (ApplicationDAO.ApplicationDetail d : results) {
                Application a = d.application;
                System.out.printf("%-12s | %-10s | %-22s | %-10s | %-10s | %-11s | %-8s | %-12s | %-10s%n",
                        a.getAppNo(),
                        a.getApplNo(),
                        truncate(d.applicantName, 22),
                        a.getGunNo(),
                        a.getAppDate(),
                        a.getAppKind(),
                        a.getLocCode(),
                        a.getAppStat(),
                        a.getDecDate() != null ? a.getDecDate().toString() : "N/A");
            }

            String selectedAppNo = readOptionalString("\nEnter APP_NO to view full details (or press Enter to return): ");
            if (selectedAppNo != null) {
                viewSingleApplicationContext(selectedAppNo);
            }
        } catch (Exception e) {
            System.out.println("Error searching applications: " + e.getMessage());
        }
    }

    private static void viewSingleApplicationContext(String appNo) throws SQLException {
        ApplicationDAO.ApplicationDetail detail = applicationDAO.getApplicationWithReadOnlyContext(appNo);
        if (detail == null) {
            System.out.println("No application found with reference: " + appNo);
            return;
        }

        Application a = detail.application;
        System.out.println("\n=== Application Details: " + a.getAppNo() + " ===");
        System.out.println("Applicant:   " + a.getApplNo() + " (" + detail.applicantName + ")");
        System.out.println("Firearm:     " + a.getGunNo() + " (" + detail.firearmSummary + ")");
        System.out.println("App Date:    " + a.getAppDate());
        System.out.println("Kind:        " + a.getAppKind());
        System.out.println("Locality:    " + a.getLocCode() + " - " + detail.locName + " (Application-time)");
        System.out.println("State:       " + a.getAppStat());
        System.out.println("Decision Dt: " + (a.getDecDate() != null ? a.getDecDate() : "(Blank)"));

        switch (a.getAppKind()) {
            case "New" -> {
                System.out.println("Proof Ref:   " + valueOrBlank(a.getProofRef()));
                System.out.println("Proof Date:  " + (a.getProofDt() != null ? a.getProofDt() : "(Blank)"));
            }
            case "Renewal" -> {
                System.out.println("Prev Permit: " + valueOrBlank(a.getPrevPerm()));
                System.out.println("Reason:      " + valueOrBlank(a.getRenWhy()));
            }
            case "Replacement" -> {
                System.out.println("Lost Date:   " + (a.getLostDate() != null ? a.getLostDate() : "(Blank)"));
                System.out.println("Loss Ref:    " + valueOrBlank(a.getLossRef()));
            }
        }

        List<Submission> subs = submissionDAO.searchSubmissions(a.getAppNo(), null, null, null, null, null, null);
        System.out.println("\n--- Documentary Submissions (" + subs.size() + ") ---");
        if (subs.isEmpty()) {
            System.out.println("  None recorded.");
        } else {
            for (Submission s : subs) {
                System.out.printf("  Seq #%d | %-12s | Ref: %-15s | Recv: %s | Review: %-15s | RevDt: %-10s | Remarks: %s%n",
                        s.getDocSeq(),
                        s.getDocCat(),
                        valueOrBlank(s.getDocRef()),
                        s.getRecvDate(),
                        s.getReview(),
                        s.getRevDate() != null ? s.getRevDate().toString() : "N/A",
                        valueOrBlank(s.getRemarks()));
            }
        }

        System.out.println("\n--- Read-Only Payment Receipts (" + detail.payments.size() + ") ---");
        if (detail.payments.isEmpty()) {
            System.out.println("  No receipts recorded.");
        } else {
            for (ApplicationDAO.PaymentInfo p : detail.payments) {
                System.out.printf("  Receipt: %-12s | Date: %s | Amount: PHP %.2f | Mode: %s%n",
                        p.rcptNo, p.payDate, p.amount, p.payMode);
            }
        }

        System.out.println("\n--- Read-Only Issued Permit ---");
        if (detail.permit == null) {
            System.out.println("  No permit issued for this application.");
        } else {
            System.out.printf("  Permit: %-12s | Issued: %s | Valid: %s to %s | Stored State: %s%n",
                    detail.permit.permNo, detail.permit.issueDt, detail.permit.validFr,
                    detail.permit.validTo, detail.permit.permStat);
        }
    }

   
    // UPDATE APPLICATION / ENTER DECISION
    private static void updateApplication() {
        System.out.println("\n--- Update Application / Enter Decision ---");
        try {
            String appNo = readRequiredString("Enter Application Reference (APP_NO) to edit: ");
            ApplicationDAO.ApplicationDetail detail = applicationDAO.getApplicationWithReadOnlyContext(appNo);
            if (detail == null) {
                System.out.println("Application not found: " + appNo);
                return;
            }

            Application original = detail.application;
            Application updated = copyApplication(original);

            System.out.println("Loaded " + original.getAppNo() + " [" + original.getAppKind() + " | " + original.getAppStat() + "]");
            System.out.println("Press Enter to keep current value, or type '-' to clear an optional field.");

            String newApplNo = readOptionalString("Applicant Reference [" + original.getApplNo() + "]: ");
            if (newApplNo != null) updated.setApplNo(newApplNo);

            String newGunNo = readOptionalString("Firearm Reference [" + original.getGunNo() + "]: ");
            if (newGunNo != null) updated.setGunNo(newGunNo);

            LocalDate newAppDate = readOptionalDate("Application Date [" + original.getAppDate() + "]: ");
            if (newAppDate != null) updated.setAppDate(newAppDate);

            String newLocCode = readOptionalString("Locality Code [" + original.getLocCode() + "]: ");
            if (newLocCode != null) updated.setLocCode(newLocCode);

            System.out.print("Change Application Kind? (y/N) [Current: " + original.getAppKind() + "]: ");
            if (Main.in.nextLine().trim().equalsIgnoreCase("y")) {
                String newKind = promptAppKind(false);
                updated.setAppKind(newKind);
                // Clear fields from other workflows when switching kind
                updated.setProofRef(null);
                updated.setProofDt(null);
                updated.setPrevPerm(null);
                updated.setRenWhy(null);
                updated.setLostDate(null);
                updated.setLossRef(null);
            }

            switch (updated.getAppKind()) {
                case "New" -> {
                    updated.setProofRef(editNullableString("Proof Reference", updated.getProofRef()));
                    updated.setProofDt(editNullableDate("Proof Date (YYYY-MM-DD)", updated.getProofDt()));
                }
                case "Renewal" -> {
                    displayEligiblePrecedingPermits(updated.getApplNo(), updated.getGunNo());
                    updated.setPrevPerm(editNullableString("Preceding Permit", updated.getPrevPerm()));
                    updated.setRenWhy(editNullableString("Renewal Reason", updated.getRenWhy()));
                }
                case "Replacement" -> {
                    updated.setLostDate(editNullableDate("Loss Date (YYYY-MM-DD)", updated.getLostDate()));
                    updated.setLossRef(editNullableString("Incident/Loss Reference", updated.getLossRef()));
                }
            }

            System.out.print("Change Application State / Enter Decision? (y/N) [Current: " + original.getAppStat() + "]: ");
            if (Main.in.nextLine().trim().equalsIgnoreCase("y")) {
                String newStat = promptAppStat(false);
                updated.setAppStat(newStat);
                if ("Approved".equals(newStat) || "Rejected".equals(newStat)) {
                    LocalDate dec = readOptionalDate("Decision Date (YYYY-MM-DD) [" + updated.getDecDate() + "]: ");
                    if (dec != null) updated.setDecDate(dec);
                } else {
                    updated.setDecDate(null);
                }
            } else if ("Approved".equals(updated.getAppStat()) || "Rejected".equals(updated.getAppStat())) {
                updated.setDecDate(editNullableDate("Decision Date (YYYY-MM-DD)", updated.getDecDate()));
            }

            applicationDAO.updateApplication(original, updated);
            System.out.println("Application " + appNo + " updated successfully.");
        } catch (Exception e) {
            System.out.println("Update blocked: " + e.getMessage());
        }
    }

    
    // DELETE APPLICATION

    private static void deleteApplication() {
        System.out.println("\n--- Delete Erroneous Application ---");
        System.out.println("Note: Deletion is only permitted for verified erroneous entries with no submissions, receipts, or permits.");
        try {
            String appNo = readRequiredString("Enter Application Reference (APP_NO) to delete: ");
            System.out.print("Confirm this record is a verified erroneous entry (type YES to delete): ");
            if (!"YES".equals(Main.in.nextLine().trim())) {
                System.out.println("Deletion cancelled.");
                return;
            }
            applicationDAO.deleteApplication(appNo);
            System.out.println("Application " + appNo + " deleted.");
        } catch (Exception e) {
            System.out.println("Deletion blocked: " + e.getMessage());
        }
    }

   
    // CREATE DOCUMENTARY SUBMISSION

    private static void createSubmission() {
        System.out.println("\n--- Add Documentary Submission ---");
        try {
            if (!displayApplicationsSummary()) {
                System.out.println("Cannot add submission: no applications exist.");
                return;
            }

            String appNo = readRequiredString("Application Reference (APP_NO): ");
            String docCat = promptDocCat(false);
            String docRef = readOptionalString("Document Reference (DOCREF, optional): ");
            LocalDate recvDate = readRequiredDate("Receipt Date (YYYY-MM-DD): ");
            String review = promptReview(false);

            LocalDate revDate = null;
            if (!"Pending".equals(review)) {
                revDate = readRequiredDate("Review Date (YYYY-MM-DD): ");
            }

            String remarks = "NeedsCorrection".equals(review)
                    ? readRequiredString("Correction Remarks (required for NeedsCorrection): ")
                    : readOptionalString("Remarks (optional): ");

            Submission sub = new Submission(appNo, 0, docCat, docRef, recvDate, review, revDate, remarks);
            int allocatedSeq = submissionDAO.createSubmission(sub);
            System.out.println("Submission recorded under " + appNo + " as Sequence #" + allocatedSeq + ".");
        } catch (Exception e) {
            System.out.println("Failed to add submission: " + e.getMessage());
        }
    }

    
    // SEARCH / VIEW SUBMISSION
    private static void searchSubmissions() {
        System.out.println("\n--- Search / View Documentary Submissions (Press Enter to skip any filter) ---");
        try {
            String appNo = readOptionalString("Application Reference (exact APP_NO): ");
            Integer docSeq = readOptionalInt("Document Sequence (DOCSEQ): ");
            String docCat = promptDocCat(true);
            String docRef = readOptionalString("Document Reference (partial DOCREF): ");
            LocalDate recvFrom = readOptionalDate("Receipt Date From (YYYY-MM-DD): ");
            LocalDate recvTo = readOptionalDate("Receipt Date To (YYYY-MM-DD): ");
            String review = promptReview(true);

            List<Submission> list = submissionDAO.searchSubmissions(
                    appNo, docSeq, docCat, docRef, recvFrom, recvTo, review
            );

            if (list.isEmpty()) {
                System.out.println("No submissions matched your search criteria.");
                return;
            }

            System.out.println("\nSubmissions (ordered by APP_NO, then DOCSEQ):");
            for (Submission s : list) {
                System.out.printf("App: %-12s | Seq: %-3d | Cat: %-12s | Ref: %-15s | Recv: %s | Review: %-15s | RevDt: %-10s | Remarks: %s%n",
                        s.getAppNo(),
                        s.getDocSeq(),
                        s.getDocCat(),
                        valueOrBlank(s.getDocRef()),
                        s.getRecvDate(),
                        s.getReview(),
                        s.getRevDate() != null ? s.getRevDate().toString() : "N/A",
                        valueOrBlank(s.getRemarks()));
            }
        } catch (Exception e) {
            System.out.println("Error searching submissions: " + e.getMessage());
        }
    }

    
    // UPDATE / REVIEW SUBMISSION
  
    private static void updateSubmission() {
        System.out.println("\n--- Update / Review Documentary Submission ---");
        try {
            String appNo = readRequiredString("Application Reference (APP_NO): ");
            int docSeq = readRequiredInt("Document Sequence (DOCSEQ): ");

            List<Submission> matches = submissionDAO.searchSubmissions(appNo, docSeq, null, null, null, null, null);
            if (matches.isEmpty()) {
                System.out.println("Submission not found for " + appNo + " sequence #" + docSeq + ".");
                return;
            }

            Submission original = matches.get(0);
            Submission updated = copySubmission(original);

            System.out.println("Loaded Seq #" + original.getDocSeq() + " [" + original.getDocCat() + " | " + original.getReview() + "]");
            System.out.println("Press Enter to keep current value, or type '-' to clear an optional field.");

            System.out.print("Change Document Category? (y/N) [Current: " + original.getDocCat() + "]: ");
            if (Main.in.nextLine().trim().equalsIgnoreCase("y")) {
                updated.setDocCat(promptDocCat(false));
            }

            updated.setDocRef(editNullableString("Document Reference", updated.getDocRef()));

            LocalDate newRecv = readOptionalDate("Receipt Date [" + original.getRecvDate() + "]: ");
            if (newRecv != null) updated.setRecvDate(newRecv);

            System.out.print("Change Review Result? (y/N) [Current: " + original.getReview() + "]: ");
            if (Main.in.nextLine().trim().equalsIgnoreCase("y")) {
                String newReview = promptReview(false);
                updated.setReview(newReview);
                if ("Pending".equals(newReview)) {
                    updated.setRevDate(null);
                } else {
                    LocalDate rev = readOptionalDate("Review Date (YYYY-MM-DD) [" + updated.getRevDate() + "]: ");
                    if (rev != null) updated.setRevDate(rev);
                }
            } else if (!"Pending".equals(updated.getReview())) {
                updated.setRevDate(editNullableDate("Review Date (YYYY-MM-DD)", updated.getRevDate()));
            }

            updated.setRemarks(editNullableString("Remarks", updated.getRemarks()));

            submissionDAO.updateSubmission(original, updated);
            System.out.println("Submission " + appNo + " #" + docSeq + " updated successfully.");
        } catch (Exception e) {
            System.out.println("Submission update blocked: " + e.getMessage());
        }
    }

    
    // DELETE SUBMISSION
   
    private static void deleteSubmission() {
        System.out.println("\n--- Delete Erroneous Submission ---");
        try {
            String appNo = readRequiredString("Application Reference (APP_NO): ");
            int docSeq = readRequiredInt("Document Sequence (DOCSEQ): ");

            System.out.print("Confirm this submission is a verified erroneous entry (type YES to delete): ");
            if (!"YES".equals(Main.in.nextLine().trim())) {
                System.out.println("Deletion cancelled.");
                return;
            }

            submissionDAO.deleteSubmission(appNo, docSeq);
            System.out.println("Submission " + appNo + " #" + docSeq + " deleted.");
        } catch (Exception e) {
            System.out.println("Deletion blocked: " + e.getMessage());
        }
    }

    
    // REPORT 3 APPLICATION WORKLOAD BY LOCALITY, KIND, AND STATE
   
    private static void runReport3() {
        System.out.println("\n--- Report 3: Application Workload by Locality, Kind, and State ---");
        try {
            LocalDate firstDate = readRequiredDate("Start Application Date (inclusive, YYYY-MM-DD): ");
            LocalDate lastDate = readRequiredDate("End Application Date (inclusive, YYYY-MM-DD): ");
            String locCode = readOptionalString("Filter Locality Code (blank = all): ");
            String appKind = promptAppKind(true);
            String appStat = promptAppStat(true);
            int minGroupCount = readNonNegativeInt("Minimum Group Application Count (default 0): ");

            DecisionReportDAO.Report3Output out = decisionReportDAO.getApplicationWorkloadReport(
                    firstDate, lastDate, locCode, appKind, appStat, minGroupCount
            );

            System.out.println("\n=================================================================================");
            System.out.println(out.title);
            System.out.println("Owner: " + out.owner + " | Date Basis: " + out.dateBasis);
            System.out.println("Selected Dates: " + out.firstDate + " to " + out.lastDate + " (inclusive)");
            System.out.println("Filters -> Locality: " + out.filterLocCode
                    + " | Kind: " + out.filterAppKind
                    + " | State: " + out.filterAppStat
                    + " | Min Count: " + out.minGroupCount);
            System.out.println("=================================================================================");

            if (out.rows.isEmpty()) {
                System.out.println(out.message);
            } else {
                System.out.printf("%-8s | %-22s | %-11s | %-12s | %-6s | %-10s | %-10s%n",
                        "LOCCODE", "LOCNAME", "KIND", "STATE", "APPS", "APPLICANTS", "FIREARMS");
                System.out.println("-".repeat(92));
                for (DecisionReportDAO.WorkloadRow r : out.rows) {
                    System.out.printf("%-8s | %-22s | %-11s | %-12s | %-6d | %-10d | %-10d%n",
                            r.locCode,
                            truncate(r.locName, 22),
                            r.appKind,
                            r.appStat,
                            r.applicationCount,
                            r.distinctApplicants,
                            r.distinctFirearms);
                }
                System.out.println("-".repeat(92));
                System.out.println(out.message);
            }
            System.out.println(out.disclaimer);
        } catch (Exception e) {
            System.out.println("Error generating Report 3: " + e.getMessage());
        }
    }

    
    // PERMITTED CATEGORY MENU HELPERS
    private static String promptAppKind(boolean allowBlank) {
        while (true) {
            System.out.println("Select Application Kind (1 = New, 2 = Renewal, 3 = Replacement"
                    + (allowBlank ? ", Enter = All" : "") + "): ");
            System.out.print("Kind Choice: ");
            String in = Main.in.nextLine().trim();
            if (allowBlank && in.isEmpty()) return null;
            switch (in) {
                case "1" -> { return "New"; }
                case "2" -> { return "Renewal"; }
                case "3" -> { return "Replacement"; }
                default -> System.out.println("Invalid selection. Enter 1, 2, or 3.");
            }
        }
    }

    private static String promptAppStat(boolean allowBlank) {
        while (true) {
            System.out.println("Select Application State (1 = Submitted, 2 = UnderReview, 3 = Approved, 4 = Rejected, 5 = Withdrawn"
                    + (allowBlank ? ", Enter = All" : "") + "): ");
            System.out.print("State Choice: ");
            String in = Main.in.nextLine().trim();
            if (allowBlank && in.isEmpty()) return null;
            switch (in) {
                case "1" -> { return "Submitted"; }
                case "2" -> { return "UnderReview"; }
                case "3" -> { return "Approved"; }
                case "4" -> { return "Rejected"; }
                case "5" -> { return "Withdrawn"; }
                default -> System.out.println("Invalid selection. Enter 1 to 5.");
            }
        }
    }

    private static String promptDocCat(boolean allowBlank) {
        while (true) {
            System.out.println("Select Document Category (1 = Identity, 2 = Registration, 3 = Acquisition, 4 = PriorPermit, 5 = Incident, 6 = Other"
                    + (allowBlank ? ", Enter = All" : "") + "): ");
            System.out.print("Category Choice: ");
            String in = Main.in.nextLine().trim();
            if (allowBlank && in.isEmpty()) return null;
            switch (in) {
                case "1" -> { return "Identity"; }
                case "2" -> { return "Registration"; }
                case "3" -> { return "Acquisition"; }
                case "4" -> { return "PriorPermit"; }
                case "5" -> { return "Incident"; }
                case "6" -> { return "Other"; }
                default -> System.out.println("Invalid selection. Enter 1 to 6.");
            }
        }
    }

    private static String promptReview(boolean allowBlank) {
        while (true) {
            System.out.println("Select Review Result (1 = Pending, 2 = Accepted, 3 = NeedsCorrection"
                    + (allowBlank ? ", Enter = All" : "") + "): ");
            System.out.print("Review Choice: ");
            String in = Main.in.nextLine().trim();
            if (allowBlank && in.isEmpty()) return null;
            switch (in) {
                case "1" -> { return "Pending"; }
                case "2" -> { return "Accepted"; }
                case "3" -> { return "NeedsCorrection"; }
                default -> System.out.println("Invalid selection. Enter 1, 2, or 3.");
            }
        }
    }

    // =========================================================================
    // RELATED-RECORD DISPLAY HELPERS
    // =========================================================================
    private static boolean displayExistingApplicants() throws SQLException {
        String sql = "SELECT appl_no, lastname, frstname, birthdt FROM applicants ORDER BY lastname, frstname, appl_no";
        try (Connection conn = openConn();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            boolean any = false;
            System.out.println("\nRegistered Applicants:");
            while (rs.next()) {
                any = true;
                System.out.printf("  %-10s | %s, %s (Born: %s)%n",
                        rs.getString("appl_no"), rs.getString("lastname"),
                        rs.getString("frstname"), rs.getDate("birthdt"));
            }
            return any;
        }
    }

    private static boolean displayExistingFirearms() throws SQLException {
        String sql = "SELECT gun_no, maker, model, serialno, guntype FROM firearms ORDER BY maker, model, serialno, gun_no";
        try (Connection conn = openConn();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            boolean any = false;
            System.out.println("\nRegistered Firearms:");
            while (rs.next()) {
                any = true;
                System.out.printf("  %-10s | %s %s | Serial: %s | Type: %s%n",
                        rs.getString("gun_no"), rs.getString("maker"),
                        rs.getString("model"), rs.getString("serialno"), rs.getString("guntype"));
            }
            return any;
        }
    }

    private static boolean displayExistingLocalities() throws SQLException {
        String sql = "SELECT loccode, locname FROM localities ORDER BY loccode";
        try (Connection conn = openConn();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            boolean any = false;
            System.out.println("\nRecognized Localities:");
            while (rs.next()) {
                any = true;
                System.out.printf("  %-8s | %s%n", rs.getString("loccode"), rs.getString("locname"));
            }
            return any;
        }
    }

    private static void displayEligiblePrecedingPermits(String applNo, String gunNo) throws SQLException {
        String sql = """
            SELECT p.perm_no, p.app_no, p.issuedt, p.validfr, p.validto, p.permstat
            FROM permits p
            JOIN applications a ON p.app_no = a.app_no
            WHERE a.appl_no = ? AND a.gun_no = ?
            ORDER BY p.issuedt DESC, p.perm_no ASC
            """;
        try (Connection conn = openConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, applNo.trim());
            ps.setString(2, gunNo.trim());
            try (ResultSet rs = ps.executeQuery()) {
                boolean any = false;
                System.out.println("  Eligible Preceding Permits for Applicant " + applNo + " & Firearm " + gunNo + ":");
                while (rs.next()) {
                    any = true;
                    System.out.printf("    %-12s | From App: %-10s | Issued: %s | Valid: %s to %s | State: %s%n",
                            rs.getString("perm_no"), rs.getString("app_no"),
                            rs.getDate("issuedt"), rs.getDate("validfr"),
                            rs.getDate("validto"), rs.getString("permstat"));
                }
                if (!any) {
                    System.out.println("    (None found for this applicant and firearm pair)");
                }
            }
        }
    }

    private static boolean displayApplicationsSummary() throws SQLException {
        String sql = "SELECT app_no, appl_no, gun_no, appkind, appstat, appdate FROM applications ORDER BY appdate DESC, app_no ASC";
        try (Connection conn = openConn();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            boolean any = false;
            System.out.println("\nExisting Applications:");
            while (rs.next()) {
                any = true;
                System.out.printf("  %-12s | Appl: %-10s | Gun: %-10s | %-11s | %-12s | Date: %s%n",
                        rs.getString("app_no"), rs.getString("appl_no"), rs.getString("gun_no"),
                        rs.getString("appkind"), rs.getString("appstat"), rs.getDate("appdate"));
            }
            return any;
        }
    }

    private static Connection openConn() throws SQLException {
        Connection conn = DBConnection.getConnection();
        if (conn == null) {
            throw new SQLException("Database connection failed (DBConnection returned null).");
        }
        return conn;
    }

   
    // INPUT SNAPSHOT UTILITIES
  
    private static String readRequiredString(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = Main.in.nextLine().trim();
            if (!s.isEmpty()) return s;
            System.out.println("This field is required.");
        }
    }

    private static String readOptionalString(String prompt) {
        System.out.print(prompt);
        String s = Main.in.nextLine().trim();
        return s.isEmpty() ? null : s;
    }

    private static LocalDate readRequiredDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = Main.in.nextLine().trim();
            try {
                return LocalDate.parse(s);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Use YYYY-MM-DD.");
            }
        }
    }

    private static LocalDate readOptionalDate(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = Main.in.nextLine().trim();
            if (s.isEmpty()) return null;
            try {
                return LocalDate.parse(s);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Use YYYY-MM-DD or press Enter to leave blank.");
            }
        }
    }

    private static int readRequiredInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = Main.in.nextLine().trim();
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException e) {
                System.out.println("Invalid whole number.");
            }
        }
    }

    private static Integer readOptionalInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = Main.in.nextLine().trim();
            if (s.isEmpty()) return null;
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException e) {
                System.out.println("Invalid whole number or press Enter to skip.");
            }
        }
    }

    private static int readNonNegativeInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String s = Main.in.nextLine().trim();
            if (s.isEmpty()) return 0;
            try {
                int v = Integer.parseInt(s);
                if (v >= 0) return v;
                System.out.println("Value must be 0 or greater.");
            } catch (NumberFormatException e) {
                System.out.println("Invalid whole number.");
            }
        }
    }

    private static String editNullableString(String label, String current) {
        System.out.print(label + " [" + valueOrBlank(current) + "]: ");
        String s = Main.in.nextLine().trim();
        if (s.isEmpty()) return current;
        if ("-".equals(s)) return null;
        return s;
    }

    private static LocalDate editNullableDate(String label, LocalDate current) {
        while (true) {
            System.out.print(label + " [" + (current != null ? current : "(Blank)") + "]: ");
            String s = Main.in.nextLine().trim();
            if (s.isEmpty()) return current;
            if ("-".equals(s)) return null;
            try {
                return LocalDate.parse(s);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Use YYYY-MM-DD, '-' to clear, or Enter to keep.");
            }
        }
    }

    private static Application copyApplication(Application a) {
        return new Application(
                a.getAppNo(), a.getApplNo(), a.getGunNo(), a.getAppDate(),
                a.getAppKind(), a.getAppStat(), a.getDecDate(), a.getLocCode(),
                a.getProofRef(), a.getProofDt(), a.getPrevPerm(), a.getRenWhy(),
                a.getLostDate(), a.getLossRef()
        );
    }

    private static Submission copySubmission(Submission s) {
        return new Submission(
                s.getAppNo(), s.getDocSeq(), s.getDocCat(), s.getDocRef(),
                s.getRecvDate(), s.getReview(), s.getRevDate(), s.getRemarks()
        );
    }

    private static String valueOrBlank(String s) {
        return (s == null || s.isBlank()) ? "(Blank)" : s;
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }
}
