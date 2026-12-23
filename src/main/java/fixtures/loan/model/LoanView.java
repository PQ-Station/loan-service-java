package fixtures.loan.model;

import java.math.BigDecimal;

/** What a page may show: the loan, the national id masked, and the computed payment. */
public record LoanView(Loan loan, String maskedNationalId, BigDecimal monthlyPayment) {
    // JSP EL reads bean-style getters, not record accessors.
    public Loan getLoan() { return loan; }
    public String getMaskedNationalId() { return maskedNationalId; }
    public BigDecimal getMonthlyPayment() { return monthlyPayment; }
}
