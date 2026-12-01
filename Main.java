import java.util.List;
import java.time.LocalDate;
import java.util.Scanner;
import java.sql.SQLException;


public class Main {

    static final Scanner in = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("=====================================");
        System.out.println(" Gun Permits and Issuance Management");
        System.out.println("=====================================");

        boolean running = true;
        FirearmDAO firearmDAO = new FirearmDAO();
        FirearmActivityReport firearmActivityReport = new FirearmActivityReport();

        PermitDAO permitDAO = new PermitDAO();
        ReceiptDAO receiptDAO = new ReceiptDAO();
        ReceiptPermitReportDAO report4DAO = new ReceiptPermitReportDAO();

        while (running) {
            System.out.println();
            System.out.println("MAIN MENU");
            System.out.println("  1) Applicant Registration and Participation");
            System.out.println("  2) Firearm Registration and Activity");
            System.out.println("  3) Applications, Documentary Submissions and Decision Reporting");
            System.out.println("  4) Permit issuance, supporting receipts, and collection reporting");
            System.out.println("  0) Exit");
            System.out.print("Choice: ");
            String choice = in.nextLine().trim();

            switch (choice) {
                //Member 1 codes
                case "1":
                    System.out.println("Member 1: Applicant Registration and Participation");
                    System.out.println("  1) Register new applicant");
                    System.out.println("  2) Search / view applicants");
                    System.out.println("  3) Edit Applicants");
                    System.out.println("  4) Delete Applicants");
                    System.out.println("  5) Report 1: Applicant Application Participation");
                    System.out.println("  0) Exit");
                    System.out.print("Choice: ");
                    String choice1 = in.nextLine().trim();

                    switch (choice1) {
                        case "1":
                            ApplicantCreateForm.create();
                            break;
                        case "2":
                            ApplicantSearch.search();
                            break;
                        case "3":
                            ApplicantUpdate.update();
                            break;
                        case "4":
                            ApplicantDelete.delete();
                            break;
                        case "5":
                            ApplicantParticipationReport.run();
                            break;
                        case "0":
                            break;
                        default:
                            System.out.println("Invalid choice. Enter 1, 2, 3 or 0.");
                    }

                    break;
                    //Member 2 codes
                case "2":
                    System.out.println("Member 2: Firearm Registry and Activity");
                    System.out.println("  1) Create a Firearm");
                    System.out.println("  2) Read One Firearm");
                    System.out.println("  3) Read All Firearms");
                    System.out.println("  4) Update Firearm");
                    System.out.println("  5) Delete Firearm");
                    System.out.println("  6) Search a Firearm");
                    System.out.println("  7) Report 2: Firearm Activity");
                    System.out.println("  0) Exit");
                    System.out.print("Choice: ");
                    String choice2 = in.nextLine();

                    switch (choice2) {
                        case "1":
                            try {
                                firearmDAO.addFirearm();
                            } catch (Exception e) {
                                System.out.println("Error adding firearm.");
                            }
                            break;
                        case "2":
                            try {
                                System.out.print("Enter Gun No: ");
                                String gunNo = in.nextLine();
                                Firearm f = firearmDAO.getFirearm(gunNo);
                                if (f != null) {
                                    System.out.println("Gun No: " + f.getGunNo());
                                    System.out.println("Serial No: " + f.getSerialNo());
                                    System.out.println("Maker: " + f.getMaker());
                                    System.out.println("Model: " + f.getModel());
                                    System.out.println("Gun Type: " + f.getGunType());
                                    System.out.println("Registration Reference: " + f.getRegRef());
                                    System.out.println("Record Date: " + f.getRecDate());
                                } else {
                                    System.out.println("Firearm not found.");
                                }
                            } catch (Exception e) {
                                System.out.println("Error reading a firearm.");
                            }
                            break;
                        case "3":
                            try {
                                List<Firearm> firearms = firearmDAO.getAllFirearms();
                                for (Firearm f : firearms) {
                                    System.out.println("Gun No: " + f.getGunNo());
                                    System.out.println("Serial No: " + f.getSerialNo());
                                    System.out.println("Maker: " + f.getMaker());
                                    System.out.println("Model: " + f.getModel());
                                    System.out.println("Gun Type:" + f.getGunType());
                                    System.out.println("Registration Reference" + f.getRegRef());
                                    System.out.println("Record Date: " + f.getRecDate());
                                    System.out.println("----------------------");
                                }
                            } catch (SQLException e) {
                                System.out.println("Error retrieving firearms.");
                            }
                            break;
                        case "4":
                            try {
                                firearmDAO.updateFirearm();
                            } catch (Exception e) {
                                System.out.println("Error in updating firearm");
                            }
                            break;
                        case "5":
                            try {
                                firearmDAO.deleteFirearm();
                            } catch (Exception e) {
                                System.out.println("Error in deleting firearm");
                            }
                            break;
                        case "6":
                            try {
                                List<Firearm> firearms = firearmDAO.searchFirearms();

                                for (Firearm f : firearms) {
                                    System.out.println("Gun No: " + f.getGunNo());
                                    System.out.println("Serial No: " + f.getSerialNo());
                                    System.out.println("Maker: " + f.getMaker());
                                    System.out.println("Model: " + f.getModel());
                                    System.out.println("Gun Type: " + f.getGunType());
                                    System.out.println("Registration Reference: " + f.getRegRef());
                                    System.out.println("Record Date: " + f.getRecDate());
                                    System.out.println("-----------------------------");
                                }
                            } catch (SQLException e) {
                                System.out.println("Error searching firearms: " + e.getMessage());
                            }
                            break;
                        case "7":
                            firearmActivityReport.generateReport();
                            break;
                        case "0":
                            break;
                        default:
                            System.out.println("Invalid Choice. Try again.");
                    }

                    break;

                case "3":
                    Member3CLI.run();
                    break;
                    
                case "4":
                    //Member 4 codes

                    boolean member4Running = true;

                    while (member4Running) {
                        System.out.println();
                        System.out.println("Member 4: Permit Issuance, Supporting Receipts, and Collection Reporting");
                        System.out.println("  1) Create Permit");
                        System.out.println("  2) Read Permit");
                        System.out.println("  3) Read All Permits");
                        System.out.println("  4) Update Permit");
                        System.out.println("  5) Delete Permit");
                        System.out.println("  6) Search Permits");
                        System.out.println("  7) Create Receipt");
                        System.out.println("  8) Read Receipt");
                        System.out.println("  9) Read All Receipts");
                        System.out.println(" 10) Update Receipt");
                        System.out.println(" 11) Delete Receipt");
                        System.out.println(" 12) Search Receipts");
                        System.out.println(" 13) Report 4: Receipted Amounts by Application Kind and Payment Method");
                        System.out.println("  0) Back to Main Menu");
                        System.out.print("Choice: ");

                        String choice4 = in.nextLine().trim();

                        switch (choice4) {

                            case "1":
                                try {
                                    System.out.print("Permit No: ");
                                    String permNo = in.nextLine().trim();

                                    System.out.print("Application No: ");
                                    String appNo = in.nextLine().trim();

                                    System.out.print("Issue Date (YYYY-MM-DD): ");
                                    LocalDate issuedt = LocalDate.parse(in.nextLine().trim());

                                    System.out.print("Valid From (YYYY-MM-DD): ");
                                    LocalDate validfr = LocalDate.parse(in.nextLine().trim());

                                    System.out.print("Valid To (YYYY-MM-DD): ");
                                    LocalDate validto = LocalDate.parse(in.nextLine().trim());

                                    System.out.print("Permit Status: ");
                                    String permstat = in.nextLine().trim();

                                    Permit permit = new Permit(
                                            permNo,
                                            appNo,
                                            issuedt,
                                            validfr,
                                            validto,
                                            permstat
                                    );

                                    permitDAO.addPermit(permit);

                                } catch (Exception e) {
                                    System.out.println("Error creating permit.");
                                    e.printStackTrace();
                                }
                                break;

                            case "2":
                                // Read One Permit
                                try {
                                    System.out.print("Enter Permit No: ");
                                    String permNo = in.nextLine().trim();

                                    Permit p = permitDAO.getPermit(permNo);

                                    if (p != null) {
                                        System.out.println();
                                        System.out.println("Permit No: " + p.getPermNo());
                                        System.out.println("Application No: " + p.getAppNo());
                                        System.out.println("Issue Date: " + p.getIssuedt());
                                        System.out.println("Valid From: " + p.getValidfr());
                                        System.out.println("Valid To: " + p.getValidto());
                                        System.out.println("Permit Status: " + p.getPermstat());
                                    } else {
                                        System.out.println("Permit not found.");
                                    }

                                } catch (Exception e) {
                                    System.out.println("Error reading permit.");
                                    e.printStackTrace();
                                }
                                break;

                            case "3":
                                // Read All Permits
                                try {
                                    List<Permit> permits = permitDAO.getAllPermits();

                                    if (permits.isEmpty()) {
                                        System.out.println("No permits found.");
                                    } else {
                                        for (Permit p : permits) {
                                            System.out.println("-----------------------------");
                                            System.out.println("Permit No: " + p.getPermNo());
                                            System.out.println("Application No: " + p.getAppNo());
                                            System.out.println("Issue Date: " + p.getIssuedt());
                                            System.out.println("Valid From: " + p.getValidfr());
                                            System.out.println("Valid To: " + p.getValidto());
                                            System.out.println("Permit Status: " + p.getPermstat());
                                        }
                                        System.out.println("-----------------------------");
                                    }

                                } catch (SQLException e) {
                                    System.out.println("Error retrieving permits.");
                                    e.printStackTrace();
                                }
                                break;

                            case "4":
                                try {
                                    System.out.print("Permit No: ");
                                    String permNo = in.nextLine().trim();

                                    Permit existingPermit = permitDAO.getPermit(permNo);

                                    if (existingPermit == null) {
                                        System.out.println("Permit not found.");
                                        break;
                                    }

                                    System.out.print("Issue Date (YYYY-MM-DD): ");
                                    LocalDate issuedt = LocalDate.parse(in.nextLine().trim());

                                    System.out.print("Valid From (YYYY-MM-DD): ");
                                    LocalDate validfr = LocalDate.parse(in.nextLine().trim());

                                    System.out.print("Valid To (YYYY-MM-DD): ");
                                    LocalDate validto = LocalDate.parse(in.nextLine().trim());

                                    System.out.print("Permit Status: ");
                                    String permstat = in.nextLine().trim();

                                    Permit permit = new Permit(
                                            permNo,
                                            existingPermit.getAppNo(),
                                            issuedt,
                                            validfr,
                                            validto,
                                            permstat
                                    );

                                    permitDAO.updatePermit(permit);


                                } catch (Exception e) {
                                    System.out.println("Error updating permit.");
                                    e.printStackTrace();
                                }
                                break;

                            case "5":
                                try {
                                    System.out.print("Enter Permit No to delete: ");
                                    String permNo = in.nextLine().trim();

                                    permitDAO.deletePermit(permNo);

                                } catch (Exception e) {
                                    System.out.println("Error deleting permit.");
                                    e.printStackTrace();
                                }
                                break;

                            case "6":
                                try {
                                    System.out.print("Enter search keyword: ");
                                    String keyword = in.nextLine().trim();

                                    List<Permit> permits = permitDAO.searchPermits(keyword);

                                    if (permits.isEmpty()) {
                                        System.out.println("No permits found.");
                                    } else {
                                        for (Permit p : permits) {
                                            System.out.println("-----------------------------");
                                            System.out.println("Permit No: " + p.getPermNo());
                                            System.out.println("Application No: " + p.getAppNo());
                                            System.out.println("Issue Date: " + p.getIssuedt());
                                            System.out.println("Valid From: " + p.getValidfr());
                                            System.out.println("Valid To: " + p.getValidto());
                                            System.out.println("Permit Status: " + p.getPermstat());
                                        }
                                    }

                                } catch (SQLException e) {
                                    System.out.println("Error searching permits.");
                                    e.printStackTrace();
                                }
                                break;

                            case "7":
                                try {
                                    System.out.print("Receipt No: ");
                                    String rcptNo = in.nextLine().trim();

                                    System.out.print("Application No: ");
                                    String appNo = in.nextLine().trim();

                                    System.out.print("Payment Date (YYYY-MM-DD): ");
                                    LocalDate payDate = LocalDate.parse(in.nextLine().trim());

                                    System.out.print("Amount: ");
                                    double amount = Double.parseDouble(in.nextLine().trim());

                                    System.out.print("Payment Method (Cash/BankTransfer/Online): ");
                                    String payMode = in.nextLine().trim();

                                    Receipt receipt = new Receipt(
                                            rcptNo,
                                            appNo,
                                            payDate,
                                            amount,
                                            payMode
                                    );

                                    receiptDAO.addReceipt(receipt);

                                } catch (Exception e) {
                                    System.out.println("Error creating receipt.");
                                    e.printStackTrace();
                                }
                                break;

                            case "8":
                                // Read One Receipt
                                try {
                                    System.out.print("Enter Receipt No: ");
                                    String rcptNo = in.nextLine().trim();

                                    Receipt r = receiptDAO.getReceipt(rcptNo);

                                    if (r != null) {
                                        System.out.println();
                                        System.out.println("Receipt No: " + r.getRcptNo());
                                        System.out.println("Application No: " + r.getAppNo());
                                        System.out.println("Payment Date: " + r.getPayDate());
                                        System.out.println("Amount: " + r.getAmount());
                                        System.out.println("Payment Method: " + r.getPayMode());
                                    } else {
                                        System.out.println("Receipt not found.");
                                    }

                                } catch (Exception e) {
                                    System.out.println("Error reading receipt.");
                                    e.printStackTrace();
                                }
                                break;

                            case "9":
                                // Read All Receipts
                                try {
                                    List<Receipt> receipts = receiptDAO.getAllReceipts();

                                    if (receipts.isEmpty()) {
                                        System.out.println("No receipts found.");
                                    } else {
                                        for (Receipt r : receipts) {
                                            System.out.println("-----------------------------");
                                            System.out.println("Receipt No: " + r.getRcptNo());
                                            System.out.println("Application No: " + r.getAppNo());
                                            System.out.println("Payment Date: " + r.getPayDate());
                                            System.out.println("Amount: " + r.getAmount());
                                            System.out.println("Payment Method: " + r.getPayMode());
                                        }
                                    }

                                } catch (SQLException e) {
                                    System.out.println("Error retrieving receipts.");
                                    e.printStackTrace();
                                }
                                break;

                            case "10":
                                try {
                                    System.out.print("Receipt No: ");
                                    String rcptNo = in.nextLine().trim();

                                    System.out.print("Application No: ");
                                    String appNo = in.nextLine().trim();

                                    System.out.print("Payment Date (YYYY-MM-DD): ");
                                    LocalDate payDate = LocalDate.parse(in.nextLine().trim());

                                    System.out.print("Amount: ");
                                    double amount = Double.parseDouble(in.nextLine().trim());

                                    System.out.print("Payment Method (Cash/BankTransfer/Online): ");
                                    String payMode = in.nextLine().trim();

                                    Receipt receipt = new Receipt(
                                            rcptNo,
                                            appNo,
                                            payDate,
                                            amount,
                                            payMode
                                    );

                                    receiptDAO.updateReceipt(receipt);

                                } catch (Exception e) {
                                    System.out.println("Error updating receipt.");
                                    e.printStackTrace();
                                }
                                break;

                            case "11":
                                try {
                                    System.out.print("Enter Receipt No to delete: ");
                                    String rcptNo = in.nextLine().trim();

                                    receiptDAO.deleteReceipt(rcptNo);

                                } catch (Exception e) {
                                    System.out.println("Error deleting receipt.");
                                    e.printStackTrace();
                                }
                                break;

                            case "12":
                                try {
                                    System.out.print("Enter receipt/application/payment method keyword: ");
                                    String keyword = in.nextLine().trim();

                                    List<Receipt> receipts =
                                            receiptDAO.searchReceipts(keyword);

                                    if (receipts.isEmpty()) {
                                        System.out.println("No receipts found.");
                                    } else {
                                        for (Receipt r : receipts) {
                                            System.out.println("-----------------------------");
                                            System.out.println("Receipt No: " + r.getRcptNo());
                                            System.out.println("Application No: " + r.getAppNo());
                                            System.out.println("Payment Date: " + r.getPayDate());
                                            System.out.println("Amount: " + r.getAmount());
                                            System.out.println("Payment Method: " + r.getPayMode());
                                        }
                                    }

                                } catch (SQLException e) {
                                    System.out.println("Error searching receipts.");
                                    e.printStackTrace();
                                }
                                break;

                            case "13":
                                try {
                                    System.out.print("Receipt Date From (YYYY-MM-DD): ");
                                    LocalDate dateFrom =
                                            LocalDate.parse(in.nextLine().trim());

                                    System.out.print("Receipt Date To (YYYY-MM-DD): ");
                                    LocalDate dateTo =
                                            LocalDate.parse(in.nextLine().trim());

                                    System.out.print("Application Kind (New/Renewal/Replacement, blank for all): ");
                                    String appKind = in.nextLine().trim();

                                    System.out.print("Payment Method (Cash/BankTransfer/Online, blank for all): ");
                                    String payMode = in.nextLine().trim();

                                    System.out.print("Locality Code (blank for all): ");
                                    String locCode = in.nextLine().trim();

                                    System.out.print("Minimum Total: ");
                                    double minimumTotal =
                                            Double.parseDouble(in.nextLine().trim());

                                    List<ReceiptPermitReport> report =
                                            report4DAO.generateReport(
                                                    dateFrom,
                                                    dateTo,
                                                    appKind,
                                                    payMode,
                                                    locCode,
                                                    minimumTotal
                                            );

                                    if (report.isEmpty()) {
                                        System.out.println("No report results found.");
                                    } else {
                                        System.out.println();
                                        System.out.println("REPORT 4: Receipted Amounts by Application Kind and Payment Method");
                                        System.out.println("==============================================================");

                                        for (ReceiptPermitReport row : report) {
                                            System.out.println("----------------------------------------");
                                            System.out.println("Application Kind: "
                                                    + row.getAppKind());
                                            System.out.println("Payment Method: "
                                                    + row.getPayMode());
                                            System.out.println("Receipt Count: "
                                                    + row.getReceiptCount());
                                            System.out.println("Distinct Applications: "
                                                    + row.getDistinctApplications());
                                            System.out.println("Total Receipted Pesos: "
                                                    + row.getTotalReceiptedPesos());
                                        }
                                    }

                                } catch (Exception e) {
                                    System.out.println("Error generating Report 4.");
                                    e.printStackTrace();
                                }
                                break;

                            case "0":
                                member4Running = false;
                                break;

                            default:
                                System.out.println("Invalid choice. Try again.");
                        }
                    }
                    break;

                case "0":
                    running = false;
                    break;
            }
        }
        System.out.println("Goodbye.");
    }
}
