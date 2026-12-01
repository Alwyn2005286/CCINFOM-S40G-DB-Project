import java.time.LocalDate;

/**
 * Represents one application record in the APPLICATIONS table.
 this will only store information for one record, not do database operations.
 */
public class Application {
    private String appNo;
    private String applNo;
    private String gunNo;
    private LocalDate appDate;
    private String appKind;
    private String appStat;
    private LocalDate decDate;
    private String locCode;
    private String locName;
    private String proofRef;
    private LocalDate proofDt;
    private String prevPerm;
    private String renWhy;
    private LocalDate lostDate;
    private String lossRef;

    // Constructor
    public Application(String appNo, String applNo, String gunNo, LocalDate appDate,
                       String appKind, String appStat, LocalDate decDate,
                       String locCode, String locName, String proofRef, LocalDate proofDt,
                       String prevPerm, String renWhy, LocalDate lostDate, String lossRef) {
        this.appNo = appNo;
        this.applNo = applNo;
        this.gunNo = gunNo;
        this.appDate = appDate;
        this.appKind = appKind;
        this.appStat = appStat;
        this.decDate = decDate;
        this.locCode = locCode;
        this.locName = locName;
        this.proofRef = proofRef;
        this.proofDt = proofDt;
        this.prevPerm = prevPerm;
        this.renWhy = renWhy;
        this.lostDate = lostDate;
        this.lossRef = lossRef;
    }

    // getters that return the current value of each field.
    public String getAppNo() {
        return appNo;
    }

    public String getApplNo() {
        return applNo;
    }

    public String getGunNo() {
        return gunNo;
    }

    public LocalDate getAppDate() {
        return appDate;
    }

    public String getAppKind() {
        return appKind;
    }

    public String getAppStat() {
        return appStat;
    }

    public LocalDate getDecDate() {
        return decDate;
    }

    public String getLocCode() {
        return locCode;
    }

    public String getLocName() {
        return locName;
    }

    public String getProofRef() {
        return proofRef;
    }

    public LocalDate getProofDt() {
        return proofDt;
    }

    public String getPrevPerm() {
        return prevPerm;
    }

    public String getRenWhy() {
        return renWhy;
    }

    public LocalDate getLostDate() {
        return lostDate;
    }

    public String getLossRef() {
        return lossRef;
    }

    // setters that change the value of a field when an update is permitted.
    // APP_NO isn't given a setter because it's the identifier
    // of the record and should remain unchanged during ordinary edits.
  
    public void setApplNo(String applNo) {
        this.applNo = applNo;
    }

    public void setGunNo(String gunNo) {
        this.gunNo = gunNo;
    }

    public void setAppDate(LocalDate appDate) {
        this.appDate = appDate;
    }

    public void setAppKind(String appKind) {
        this.appKind = appKind;
    }

    public void setAppStat(String appStat) {
        this.appStat = appStat;
    }

    public void setDecDate(LocalDate decDate) {
        this.decDate = decDate;
    }

    public void setLocCode(String locCode) {
        this.locCode = locCode;
    }

    public void setLocName(String locName) {
        this.locName = locName;
    }

    public void setProofRef(String proofRef) {
        this.proofRef = proofRef;
    }

    public void setProofDt(LocalDate proofDt) {
        this.proofDt = proofDt;
    }

    public void setPrevPerm(String prevPerm) {
        this.prevPerm = prevPerm;
    }

    public void setRenWhy(String renWhy) {
        this.renWhy = renWhy;
    }

    public void setLostDate(LocalDate lostDate) {
        this.lostDate = lostDate;
    }

    public void setLossRef(String lossRef) {
        this.lossRef = lossRef;
    }
}
