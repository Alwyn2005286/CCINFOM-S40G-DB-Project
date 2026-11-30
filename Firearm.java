import java.time.LocalDate;

/**
 * Represents one firearm-reference record in the FIREARMS table.
 *
 * This class stores the information for one record. It does not perform
 * database operations; those will belong in a separate DAO class.
 */
public class Firearm {
    private String gunNo;
    private String serialNo;
    private String maker;
    private String model;
    private String gunType;
    private String regRef;
    private LocalDate recDate;

    //Constructor
    public Firearm(String gunNo, String serialNo, String maker, String model, String gunType, String regRef, LocalDate recDate) {
        this.gunNo = gunNo;
        this.serialNo = serialNo;
        this.maker = maker;
        this.model = model;
        this.gunType = gunType;
        this.regRef = regRef;
        this.recDate = recDate;
    }

    //Getters: return the current value of each field.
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

    public String getRegRef() {
        return regRef;
    }

    public LocalDate getRecDate() {
        return recDate;
    }

    // Setters: change the value of a field when an update is permitted.
    // GUN_NO isn't given a setter because it's the identifier
    // the record and should remain unchanged during ordinary edits.

    public void setSerialNo(String serialNo) {
        this.serialNo = serialNo;
    }

    public void setMaker(String maker) {
        this.maker = maker;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public void setGunType(String gunType) {
        this.gunType = gunType;
    }

    public void setRegRef(String regRef) {
        this.regRef = regRef;
    }

    public void setRecDate(LocalDate recDate) {
        this.recDate = recDate;
    }
}
