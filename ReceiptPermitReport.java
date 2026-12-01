public class ReceiptPermitReport {

    private String appKind;
    private String payMode;
    private int receiptCount;
    private int distinctApplications;
    private double totalReceiptedPesos;

    public ReceiptPermitReport(String appKind,
                               String payMode,
                               int receiptCount,
                               int distinctApplications,
                               double totalReceiptedPesos) {

        this.appKind = appKind;
        this.payMode = payMode;
        this.receiptCount = receiptCount;
        this.distinctApplications = distinctApplications;
        this.totalReceiptedPesos = totalReceiptedPesos;
    }

    public String getAppKind() {
        return appKind;
    }

    public String getPayMode() {
        return payMode;
    }

    public int getReceiptCount() {
        return receiptCount;
    }

    public int getDistinctApplications() {
        return distinctApplications;
    }

    public double getTotalReceiptedPesos() {
        return totalReceiptedPesos;
    }
}
