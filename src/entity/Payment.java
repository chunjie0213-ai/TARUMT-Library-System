package entity;

import java.time.LocalDate;

/**
 * @author Tan Chun Jie
 * Description: Entity class representing a payment transaction for a specific fine.
 * This class stores all the details about a payment made by a library member.
 */
public class Payment {

    // Properties (variables) that hold the information for a single payment
    private String paymentId;       // The unique ID for this payment (e.g., P001)
    private String fineId;          // The ID of the fine that is being paid
    private double amountPaid;      // The amount of money paid
    private LocalDate paymentDate;  // The date when the payment was made
    private String paymentMethod;   // How the payment was made (e.g., Cash, Card)
    private String processedBy;     // The staff who processed this payment

    /**
     * Constructor to create a new Payment object.
     * It sets up the payment with all the necessary details.
     */
    public Payment(String paymentId, String fineId, double amountPaid, 
                   LocalDate paymentDate, String paymentMethod, String processedBy) {
        this.paymentId = paymentId;
        this.fineId = fineId;
        this.amountPaid = amountPaid;
        this.paymentDate = paymentDate;
        this.paymentMethod = paymentMethod;
        this.processedBy = processedBy;
    }

    public String getPaymentId() { return paymentId; }
    public String getFineId() { return fineId; }
    public double getAmountPaid() { return amountPaid; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getProcessedBy() { return processedBy; }

    @Override
    public String toString() {
        return String.format("%-18s %-15s RM%8.2f   %-12s %-15s %-15s",
                paymentId, fineId, amountPaid, formatDate(paymentDate), 
                paymentMethod, processedBy);
    }

    private String formatDate(LocalDate date) {
        if (date == null) return "N/A";
        return String.format("%02d/%02d/%04d", date.getDayOfMonth(), date.getMonthValue(), date.getYear());
    }
}
