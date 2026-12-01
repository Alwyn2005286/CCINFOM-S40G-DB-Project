import java.time.LocalDate;

/**
 * Represents one documentary-submission record in the SUBMISSIONS table.
 *
 * This class stores the information for one record. It does not perform
 * database operations; those will belong in a separate DAO class.
 */
public class Submission {
    private String appNo;
    private int docSeq;
    private String docCat;
    private String docRef;
    private LocalDate recvDate;
    private String review;
    private LocalDate revDate;
    private String remarks;

    // Constructor
    public Submission(String appNo, int docSeq, String docCat, String docRef,
                      LocalDate recvDate, String review, LocalDate revDate, String remarks) {
        this.appNo = appNo;
        this.docSeq = docSeq;
        this.docCat = docCat;
        this.docRef = docRef;
        this.recvDate = recvDate;
        this.review = review;
        this.revDate = revDate;
        this.remarks = remarks;
    }

    // Getters: return the current value of each field.
    public String getAppNo() {
        return appNo;
    }

    public int getDocSeq() {
        return docSeq;
    }

    public String getDocCat() {
        return docCat;
    }

    public String getDocRef() {
        return docRef;
    }

    public LocalDate getRecvDate() {
        return recvDate;
    }

    public String getReview() {
        return review;
    }

    public LocalDate getRevDate() {
        return revDate;
    }

    public String getRemarks() {
        return remarks;
    }

    // Setters: change the value of a field when an update is permitted.
    // APP_NO and DOC_SEQ aren't given setters because they form the composite
    // identifier of the record and should remain unchanged during ordinary edits.
    public void setDocCat(String docCat) {
        this.docCat = docCat;
    }

    public void setDocRef(String docRef) {
        this.docRef = docRef;
    }

    public void setRecvDate(LocalDate recvDate) {
        this.recvDate = recvDate;
    }

    public void setReview(String review) {
        this.review = review;
    }

    public void setRevDate(LocalDate revDate) {
        this.revDate = revDate;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }
}
