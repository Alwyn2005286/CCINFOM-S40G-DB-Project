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
        String report_query = "SELECT f.gun_no, f.serialno, f.maker, f.model, f.guntype, " +
                                "COUNT(a.app_no) AS applicationCount, " +
                                "COUNT(DISTINCT a.appl_no) AS applicantCount, " +
                                "MIN(a.appDate) AS earliestDate, " +
                                "MAX(a.appDate) AS latestDate " +
                              "FROM firearms f LEFT JOIN applications a " +
                                               "ON f.gun_no = a.gun_no " +
                              "GROUP BY f.gun_no, f.serialno, f.maker, f.model, f.guntype " +
                              "ORDER BY applicationCount DESC, f.gun_no ";
                              
        // Display report heading
        try (Connection conn = DBConnection.getConnection()) {
            System.out.println("============== FIREARM APPLICATION ACTIVITY REPORT ==============");
            System.out.println("Date: " + reportDate);
            PreparedStatement report = conn.prepareStatement(report_query);
            ResultSet rs = report.executeQuery();

             // Retrieve report data
            while (rs.next()) {
                // Retrieve application dates
                java.sql.Date earliest = rs.getDate("earliestDate");
                java.sql.Date latest = rs.getDate("latestDate");

                // Convert SQL Date to LocalDate
                LocalDate earliestDate = earliest == null ? null : earliest.toLocalDate();
                LocalDate latestDate = latest == null ? null : latest.toLocalDate();

                // Create FirearmActivity object
                FirearmActivity activity = new FirearmActivity(
                    rs.getString("gun_no"),
                    rs.getString("serialno"),
                    rs.getString("maker"),
                    rs.getString("model"),
                    rs.getString("guntype"),
                    rs.getInt("applicationCount"),
                    rs.getInt("applicantCount"),
                    earliestDate,
                    latestDate
                );

                // Add to list
                firearmActivities.add(activity);
            }

            // Display firearm application activity
            for (FirearmActivity activity : firearmActivities) {
                // Display report information
                System.out.println("----------------------------------------");
                System.out.println("Firearm Reference: " + activity.getGunNo());
                System.out.println("Serial Number: " + activity.getSerialNo());
                System.out.println("Maker: " + activity.getMaker());
                System.out.println("Model: " + activity.getModel());
                System.out.println("Category: " + activity.getGunType());
                System.out.println("Applications: " + activity.getAppCount());
                System.out.println("Distinct Applications: " + activity.getDistinctAppCount());
                System.out.println("Earliest Date: " + activity.getEarliestDate());
                System.out.println("Latest Date: " + activity.getLatestDate());
            }
        } catch (Exception e) {
            System.out.println("Error generating report.");
            e.printStackTrace();
        }
    }
}
