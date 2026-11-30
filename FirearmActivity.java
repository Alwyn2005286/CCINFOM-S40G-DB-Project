
import java.time.LocalDate;

public class FirearmActivity {

    // Attributes
    private String gunNo;
    private String serialNo;
    private String maker;
    private String model;
    private String gunType;

    private int applicationCount;
    private int distinctApplicantCount;
    private LocalDate earliestApplicationDate;
    private LocalDate latestApplicationDate;

    // Constructor
    public FirearmActivity(String gunNo, String serialNo, String maker, String model, String gunType, int applicationCount, 
        int distinctApplicantCount, LocalDate earliestApplicationDate, LocalDate latestApplicationDate) {
            this.gunNo = gunNo;
            this.serialNo = serialNo;
            this.maker = maker;
            this.model = model;
            this.gunType = gunType;
            this.applicationCount = applicationCount;
            this.distinctApplicantCount = distinctApplicantCount;
            this.earliestApplicationDate = earliestApplicationDate;
            this.latestApplicationDate = latestApplicationDate;
        }

    // Getters
    public String getGunNo() {
        return gunNo;
    }

    public String getSerialNo() {
        return serialNo;
    }

    public String getMaker() {
        return maker;
    }

   public String getModel() {
        return model;
    }

    public String getGunType() {
        return gunType;
    }

    public int getAppCount() {
        return applicationCount;
    }

    public int getDistinctAppCount() {
        return distinctApplicantCount;
    }

    public LocalDate getEarliestDate(){
        return earliestApplicationDate;
    }

    public LocalDate getLatestDate() {
        return latestApplicationDate;
    }
}
