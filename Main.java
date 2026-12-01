package org.example;

/**
 * Command-line main menu for Member 1. Run this class to start the program.
 */
public class Main {

    public static void main(String[] args) {
        System.out.println("=====================================");
        System.out.println(" Gun Permits and Issuance Management");
        System.out.println("=====================================");

        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("MAIN MENU");
            System.out.println("  1) Register new applicant");
            System.out.println("  2) Search / view applicants");
            System.out.println("  3) Edit Applicants");
            System.out.println("  4) Delete Applicants");
            System.out.println("  5) Report 1: Applicant Application Participation");
            System.out.println("  0) Exit");
            System.out.print("Choice: ");
            String choice = ApplicantCreateForm.in.nextLine().trim();

            switch (choice) {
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
                    running = false;
                    break;
                default:
                    System.out.println("Invalid choice. Enter 1, 2, 3 or 0.");
            }
        }
        System.out.println("Goodbye.");
    }
}