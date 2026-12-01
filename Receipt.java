import java.time.LocalDate;

/**
 * Represents one receipt/payment record in the PAYMENTS table.
 */
public class Receipt {

    private String rcptNo;
    private String appNo;
    private LocalDate payDate;
    private double amount;
    private String payMode;

    // Constructor
    public Receipt(String rcptNo, String appNo,
                   LocalDate payDate, double amount,
                   String payMode) {

        this.rcptNo = rcptNo;
        this.appNo = appNo;
        this.payDate = payDate;
        this.amount = amount;
        this.payMode = payMode;
    }

    // Getters
    public String getRcptNo() {
        return rcptNo;
    }

    public String getAppNo() {
        return appNo;
    }

    public LocalDate getPayDate() {
        return payDate;
    }

    public double getAmount() {
        return amount;
    }

    public String getPayMode() {
        return payMode;
    }

    // Setters
    // RCPT_NO and APP_NO remain unchanged.

    public void setPayDate(LocalDate payDate) {
        this.payDate = payDate;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public void setPayMode(String payMode) {
        this.payMode = payMode;
    }
}
