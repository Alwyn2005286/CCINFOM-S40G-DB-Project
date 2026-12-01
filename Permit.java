import java.time.LocalDate;

/**
 * Represents one permit record in the PERMITS table.
 *
 * This class stores the permit information only.
 * Database operations are handled by PermitDAO.
 */
public class Permit {
    private String permNo;
    private String appNo;
    private LocalDate issuedt;
    private LocalDate validfr;
    private LocalDate validto;
    private String permstat;

    // Constructor
    public Permit(String permNo, String appNo, LocalDate issuedt,
                  LocalDate validfr, LocalDate validto, String permstat) {
        this.permNo = permNo;
        this.appNo = appNo;
        this.issuedt = issuedt;
        this.validfr = validfr;
        this.validto = validto;
        this.permstat = permstat;
    }

    // Getters
    public String getPermNo() {
        return permNo;
    }

    public String getAppNo() {
        return appNo;
    }

    public LocalDate getIssuedt() {
        return issuedt;
    }

    public LocalDate getValidfr() {
        return validfr;
    }

    public LocalDate getValidto() {
        return validto;
    }

    public String getPermstat() {
        return permstat;
    }

    // Setters
    // PERM_NO and APP_NO are identifying references, so they are not changed during ordinary updates.

    public void setIssuedt(LocalDate issuedt) {
        this.issuedt = issuedt;
    }

    public void setValidfr(LocalDate validfr) {
        this.validfr = validfr;
    }

    public void setValidto(LocalDate validto) {
        this.validto = validto;
    }

    public void setPermstat(String permstat) {
        this.permstat = permstat;
    }
}
