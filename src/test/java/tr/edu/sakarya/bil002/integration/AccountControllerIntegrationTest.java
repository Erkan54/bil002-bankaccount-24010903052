package tr.edu.sakarya.bil002.integration;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.service.AccountService;

@SpringBootTest
@AutoConfigureMockMvc
class AccountControllerIntegrationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private AccountService service;
    private Account account(double balance) { return service.createAccount("MockMvc Test","STANDARD",balance); }
    @Test @Tag("hata") void getAccount_bulunamayan_404Donmeli() throws Exception {
        mockMvc.perform(get("/api/accounts/0000000000")).andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404)); // H-12
    }
    @Test void createAccount_gecerliIstek_201Donmeli() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
            .content("{\"ownerName\":\"MockMvc\",\"accountType\":\"STANDARD\",\"initialBalance\":100}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.balance").value(100d))
            .andExpect(jsonPath("$.status").value("ACTIVE")).andExpect(jsonPath("$.accountNumber").isString());
    }
    @Test void createAccount_invalidOwner400() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
            .content("{\"ownerName\":\" \",\"accountType\":\"STANDARD\"}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.timestamp").exists()).andExpect(jsonPath("$.error").value("Bad Request"))
            .andExpect(jsonPath("$.message").isString()).andExpect(jsonPath("$.path").value("/api/accounts"));
    }
    @Test @Tag("hata") void createAccount_negativeBalance400() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
            .content("{\"ownerName\":\"MockMvc\",\"accountType\":\"STANDARD\",\"initialBalance\":-0.01}"))
            .andExpect(status().isBadRequest()); // H-01
    }
    @Test void malformedJson400() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content("{broken"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
    }
    @Test void listAndGetAccounts_checkJsonAndUnsupportedFormat() throws Exception {
        var a=account(100);
        mockMvc.perform(get("/api/accounts").accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk()).andExpect(jsonPath("$").isArray());
        // No query parameters are required. Request a format this JSON API cannot serve.
        mockMvc.perform(get("/api/accounts").accept(MediaType.APPLICATION_XML))
            .andExpect(status().isNotAcceptable());
        mockMvc.perform(get("/api/accounts/{no}",a.getAccountNumber())).andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON)).andExpect(jsonPath("$.balance").value(100d));
    }
    @Test void deposit_aktifHesap_200Donmeli() throws Exception {
        var a=account(100);mockMvc.perform(post("/api/accounts/{no}/deposit",a.getAccountNumber())
            .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":0.01}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(100.01));
    }
    @Test void missingAmount400() throws Exception {
        var a=account(100);mockMvc.perform(post("/api/accounts/{no}/deposit",a.getAccountNumber())
            .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
    }
    @Test @Tag("hata") void zeroDeposit400() throws Exception {
        var a=account(100);mockMvc.perform(post("/api/accounts/{no}/deposit",a.getAccountNumber())
            .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":0}"))
            .andExpect(status().isBadRequest()); // H-02
    }
    @Test void excessiveDeposit422() throws Exception {
        var a=account(100);mockMvc.perform(post("/api/accounts/{no}/deposit",a.getAccountNumber())
            .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":10000.01}"))
            .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.status").value(422));
    }
    @Test void frozenDeposit409() throws Exception {
        var a=account(100);service.freezeAccount(a.getAccountNumber());mockMvc.perform(post("/api/accounts/{no}/deposit",a.getAccountNumber())
            .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":1}"))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
    }
    @Test void withdrawal200() throws Exception {
        var a=account(100);mockMvc.perform(post("/api/accounts/{no}/withdraw",a.getAccountNumber())
            .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":1}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(99d));
    }
    @Test void zeroWithdrawal400() throws Exception {
        var a=account(100);mockMvc.perform(post("/api/accounts/{no}/withdraw",a.getAccountNumber())
            .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":0}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
    }
    @Test void excessiveWithdrawal422() throws Exception {
        var a=account(100);mockMvc.perform(post("/api/accounts/{no}/withdraw",a.getAccountNumber())
            .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":100.01}"))
            .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.status").value(422));
    }
    @Test @Tag("hata") void exactWithdrawal200() throws Exception {
        var a=account(100);mockMvc.perform(post("/api/accounts/{no}/withdraw",a.getAccountNumber())
            .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":100}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(0d)); // H-04
    }
    @Test void freeze200() throws Exception {
        var a=account(100);mockMvc.perform(post("/api/accounts/{no}/freeze",a.getAccountNumber()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("FROZEN"));
    }
    @Test @Tag("hata") void secondFreeze409() throws Exception {
        var a=account(0);service.freezeAccount(a.getAccountNumber());mockMvc.perform(post("/api/accounts/{no}/freeze",a.getAccountNumber()))
            .andExpect(status().isConflict()); // H-07
    }
    @Test void unfreeze200() throws Exception {
        var a=account(0);service.freezeAccount(a.getAccountNumber());mockMvc.perform(post("/api/accounts/{no}/unfreeze",a.getAccountNumber()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
    }
    @Test void activeUnfreeze409() throws Exception {
        var a=account(0);mockMvc.perform(post("/api/accounts/{no}/unfreeze",a.getAccountNumber()))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
    }
    @Test void close200() throws Exception {
        var a=account(0);mockMvc.perform(post("/api/accounts/{no}/close",a.getAccountNumber()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"));
    }
    @Test @Tag("hata") void fundedClose409() throws Exception {
        var a=account(1);mockMvc.perform(post("/api/accounts/{no}/close",a.getAccountNumber()))
            .andExpect(status().isConflict()); // H-06
    }
    @Test void interest200() throws Exception {
        var a=account(12000);mockMvc.perform(post("/api/accounts/{no}/interest",a.getAccountNumber()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(12030d));
    }
    @Test void frozenInterest409() throws Exception {
        var a=account(100);service.freezeAccount(a.getAccountNumber());mockMvc.perform(post("/api/accounts/{no}/interest",a.getAccountNumber()))
            .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
    }
    @Test void historyEndpoints200() throws Exception {
        var a=account(100);service.deposit(a.getAccountNumber(),1d);
        for(String p:new String[]{"/api/accounts/{no}/transactions","/api/transactions/{no}"}) {
            mockMvc.perform(get(p,a.getAccountNumber())).andExpect(status().isOk()).andExpect(jsonPath("$[0].type").value("DEPOSIT"))
                .andExpect(jsonPath("$[0].status").value("SUCCESS")).andExpect(jsonPath("$[0].balanceAfter").value(101d));
        }
    }
    @ParameterizedTest @ValueSource(strings={"/api/accounts/0000000000/transactions","/api/transactions/0000000000"})
    void missingHistory404(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
    }
    @ParameterizedTest @ValueSource(strings={"deposit","withdraw","freeze","unfreeze","close","interest"})
    void missingActionAccount404(String action) throws Exception {
        mockMvc.perform(post("/api/accounts/0000000000/"+action).contentType(MediaType.APPLICATION_JSON).content("{\"amount\":1}"))
            .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
    }
    private String transferBody(String a,String b,double amount) {
        return "{\"fromAccount\":\""+a+"\",\"toAccount\":\""+b+"\",\"amount\":"+amount+"}";
    }
    @Test void transfer200() throws Exception {
        var a=account(100);var b=account(0);mockMvc.perform(post("/api/transactions/transfer").contentType(MediaType.APPLICATION_JSON)
            .content(transferBody(a.getAccountNumber(),b.getAccountNumber(),25)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.amount").value(25d))
            .andExpect(jsonPath("$.fromAccount").value(a.getAccountNumber())).andExpect(jsonPath("$.toAccount").value(b.getAccountNumber()));
    }
    @Test void invalidTransfer400() throws Exception {
        mockMvc.perform(post("/api/transactions/transfer").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
    }
    @Test void missingTransferTarget404() throws Exception {
        var a=account(100);mockMvc.perform(post("/api/transactions/transfer").contentType(MediaType.APPLICATION_JSON)
            .content(transferBody(a.getAccountNumber(),"0000000000",1)))
            .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
    }
    @Test @Tag("hata") void selfTransfer400() throws Exception {
        var a=account(100);mockMvc.perform(post("/api/transactions/transfer").contentType(MediaType.APPLICATION_JSON)
            .content(transferBody(a.getAccountNumber(),a.getAccountNumber(),1)))
            .andExpect(status().isBadRequest()); // H-10
    }
}
