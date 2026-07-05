package entity;

import java.time.LocalDate;

/**
 * @author Tan Zheng Yang
 * Description: Entity class representing a fine issued to a library member.
 * This class stores all the details of a fine, such as why it was issued and its status.
 */
public class Fine {

    // Properties (variables) that define a fine
    private String fineId;        // Unique ID for the fine (e.g., F001)
    private String memberId;      // The library member who has to pay this fine
    private String transactionId; // The loan transaction that caused this fine (if applicable)
    private double amount;        // Total money owed as a fine
    private String reason;        // Reason for the fine (e.g., Late Return, Damaged Book)
    private LocalDate issueDate;  // Date when the fine was given
    private LocalDate paymentDate;// Date when the fine was successfully paid
    private String status;        // Status of the fine ("Unpaid", "Paid", "Partial", "Waived")
    private String issuedBy;      // Who assigned this fine (System or Librarian ID)

    /**
     * Constructor to create a new Fine with specific details.
     */
    public Fine(String fineId, String memberId, String transactionId, double amount,
            String reason, LocalDate issueDate, LocalDate paymentDate, String status, String issuedBy) {
        this.fineId = fineId;
        this.memberId = memberId;
        this.transactionId = transactionId;
        this.amount = amount;
        this.reason = reason;
        this.issueDate = issueDate;
        this.paymentDate = paymentDate;
        this.status = status;
        this.issuedBy = issuedBy;
    }

    public String getFineId() {
        return fineId;
    }

    public String getMemberId() {
        return memberId;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public double getAmount() {
        return amount;
    }

    public String getReason() {
        return reason;
    }

    public LocalDate getIssueDate() {
        return issueDate;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public String getStatus() {
        return status;
    }

    public String getIssuedBy() {
        return issuedBy;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public void setPaymentDate(LocalDate paymentDate) {
        this.paymentDate = paymentDate;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    @Override
    public String toString() {
        return String.format("%-15s %-12s %-18s RM%8.2f   %-12s %-12s %-12s %-10s",
                fineId, memberId, (transactionId.isEmpty() ? "N/A" : transactionId), amount, reason,
                formatDate(issueDate), formatDate(paymentDate), status);
    }

    private String formatDate(LocalDate date) {
        if (date == null)
            return "N/A";
        return String.format("%02d/%02d/%04d", date.getDayOfMonth(), date.getMonthValue(), date.getYear());
    }
}
