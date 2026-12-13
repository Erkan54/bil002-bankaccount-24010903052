package tr.edu.sakarya.bil002.controller;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tr.edu.sakarya.bil002.dto.AccountSummary;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

@RestController
@RequestMapping(value = "/api/accounts", produces = MediaType.APPLICATION_JSON_VALUE)
public class AccountSummaryController {
    private final AccountService accountService;

    public AccountSummaryController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/{accountNumber}/summary")
    public AccountSummary getSummary(@PathVariable String accountNumber) {
        List<Transaction> history = accountService.getTransactionHistory(accountNumber);
        double deposits = history.stream()
                .filter(t -> t.getStatus() == TransactionStatus.SUCCESS && t.getType() == TransactionType.DEPOSIT)
                .mapToDouble(Transaction::getAmount).sum();
        double withdrawals = history.stream()
                .filter(t -> t.getStatus() == TransactionStatus.SUCCESS && t.getType() == TransactionType.WITHDRAWAL)
                .mapToDouble(Transaction::getAmount).sum();
        return new AccountSummary(accountNumber, deposits, withdrawals, history.size());
    }
}
