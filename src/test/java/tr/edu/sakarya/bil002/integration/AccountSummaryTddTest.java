package tr.edu.sakarya.bil002.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import tr.edu.sakarya.bil002.service.AccountService;

/** TDD yeni sozlesmesi: ilk bakiye haric, basarili yatirma/cekme toplami ve tum kayitlarin sayisi. */
@SpringBootTest
@AutoConfigureMockMvc
class AccountSummaryTddTest {
    @Autowired private MockMvc mvc;
    @Autowired private AccountService accounts;

    @Test
    void summary_newAccountHasZeroTransactionTotals() throws Exception {
        var a = accounts.createAccount("TDD Empty", "STANDARD", 1000d);
        mvc.perform(get("/api/accounts/{no}/summary", a.getAccountNumber()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accountNumber").value(a.getAccountNumber()))
            .andExpect(jsonPath("$.totalDeposited").value(0d))
            .andExpect(jsonPath("$.totalWithdrawn").value(0d))
            .andExpect(jsonPath("$.transactionCount").value(0));
    }

    @Test
    void summary_totalsExcludeInitialBalanceAndTransfers() throws Exception {
        var a = accounts.createAccount("TDD Totals", "STANDARD", 1000d);
        var b = accounts.createAccount("TDD Target", "STANDARD", 0d);
        accounts.deposit(a.getAccountNumber(), 125d);
        accounts.withdraw(a.getAccountNumber(), 20d);
        accounts.transfer(a.getAccountNumber(), b.getAccountNumber(), 50d);
        mvc.perform(get("/api/accounts/{no}/summary", a.getAccountNumber()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalDeposited").value(125d))
            .andExpect(jsonPath("$.totalWithdrawn").value(20d))
            .andExpect(jsonPath("$.transactionCount").value(3));
    }

    @Test
    void summary_unknownAccountReturns404() throws Exception {
        mvc.perform(get("/api/accounts/0000000000/summary"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404));
    }
}
