package tr.edu.sakarya.bil002.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import tr.edu.sakarya.bil002.dto.AccountSummary;
import tr.edu.sakarya.bil002.service.AccountService;
import tr.edu.sakarya.bil002.service.TransactionService;

@RestController
@RequestMapping(value = "/api/accounts", produces = MediaType.APPLICATION_JSON_VALUE)
public class AccountSummaryController {
    private final AccountService accountService;
    private final TransactionService transactionService;

    public AccountSummaryController(AccountService accountService, TransactionService transactionService) {
        this.accountService = accountService;
        this.transactionService = transactionService;
    }

    @GetMapping("/{accountNumber}/summary")
    public AccountSummary getSummary(@PathVariable String accountNumber) {
        accountService.getAccount(accountNumber);
        return transactionService.getSummary(accountNumber);
    }
}
