package tr.edu.sakarya.bil002.dto;

/** Opening balance is excluded; totals include successful deposits and withdrawals only. */
public record AccountSummary(String accountNumber, double totalDeposited,
                             double totalWithdrawn, long transactionCount) {
}
