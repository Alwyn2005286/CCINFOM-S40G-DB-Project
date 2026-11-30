import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

//Report 2: Firearm Application Activity
public class FirearmActivityReport{
    //Report fields
    private LocalDate reportDate;
    private List<FirearmActivity> firearmActivities = new ArrayList<>();

    public FirearmActivityReport() {
        this.reportDate = LocalDate.now();
    }

    public void generateReport() {

        // Retrieve report data from database
        String report_query = "SELECT f.gun_no, f.serialno, f.maker, f.model, f.guntype, a.appl_no" + 
                              "FROM firearms f LEFT JOIN applications a ON f.gun_no = a.gun_no";
                              
        // Display report heading
        try (Connection conn = DBConnection.getConnection()) {
            System.out.println("============== FIREARM APPLICATION ACTIVITY REPORT ==============");
            System.out.println("Date: " + reportDate);

            // Display firearm application activity
            for (FirearmActivity activity : firearmActivities) {
                // Display report information
                System.out.println(activity.getGunNo);
                System.out.println(activity.getSerialNo);
                System.out.println(activity.getMaker);
                System.out.println(activity.getModel);
                System.out.println(activity.getGunType);
            }
        } catch (Exception e) {
            System.out.println("Error generating report.");
            e.printStackTrace();
        }
    }
}