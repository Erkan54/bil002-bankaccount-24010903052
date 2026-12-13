package tr.edu.sakarya.bil002.bdd;
import static org.junit.jupiter.api.Assertions.*;
import io.cucumber.java.en.*;
import org.springframework.beans.factory.annotation.Autowired;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.model.*;
import tr.edu.sakarya.bil002.service.AccountService;
/** Is dilindeki senaryolar Spring servisleriyle yerelde calisir; HTTP baglantisi gerektirmez. */
public class BankSteps {
    @Autowired private AccountService service;
    private Account first,second;
    private RuntimeException error;
    private void run(Runnable action) { error=null; try { action.run(); } catch(RuntimeException e) { error=e; } }
    @Given("a {word} account has {double} TL") public void account(String kind,double balance) {
        first=service.createAccount("BIL002 BDD",kind,balance);
    }
    @Given("another account holds {double} TL") public void second(double balance) {
        second=service.createAccount("BIL002 BDD Target","STANDARD",balance);
    }
    @Given("the first account is frozen") public void frozen() { service.freezeAccount(first.getAccountNumber()); }
    @Given("the second account is frozen") public void targetFrozen() { service.freezeAccount(second.getAccountNumber()); }
    @When("the customer deposits {double} TL") public void deposit(double amount) { run(()->service.deposit(first.getAccountNumber(),amount)); }
    @When("the customer withdraws {double} TL") public void withdraw(double amount) { run(()->service.withdraw(first.getAccountNumber(),amount)); }
    @When("the customer transfers {double} TL to the second account") public void transfer(double amount) { run(()->service.transfer(first.getAccountNumber(),second.getAccountNumber(),amount)); }
    @When("the customer transfers {double} TL to the same account") public void self(double amount) { run(()->service.transfer(first.getAccountNumber(),first.getAccountNumber(),amount)); }
    @When("the customer freezes the account") public void freeze() { run(()->service.freezeAccount(first.getAccountNumber())); }
    @When("the customer unfreezes the account") public void unfreeze() { run(()->service.unfreezeAccount(first.getAccountNumber())); }
    @When("the customer closes the account") public void close() { run(()->service.closeAccount(first.getAccountNumber())); }
    @When("monthly interest is applied") public void interest() { run(()->service.calculateInterest(first.getAccountNumber())); }
    @Then("the operation succeeds") public void success() { assertNull(error); }
    @Then("the operation is rejected as invalid input") public void invalid() { assertInstanceOf(IllegalArgumentException.class,error); }
    @Then("the operation is rejected due to account state") public void conflict() { assertInstanceOf(InvalidAccountStateException.class,error); }
    @Then("the first account balance is {double} TL") public void firstBalance(double expected) { assertEquals(expected,service.getAccount(first.getAccountNumber()).getBalance(),.001); }
    @Then("the second account balance is {double} TL") public void secondBalance(double expected) { assertEquals(expected,service.getAccount(second.getAccountNumber()).getBalance(),.001); }
    @Then("the first account state is {word}") public void state(String expected) { assertEquals(AccountStatus.valueOf(expected),service.getAccount(first.getAccountNumber()).getStatus()); }
    @Then("a failed deposit is present in the history") public void failedHistory() {
        var history=service.getTransactionHistory(first.getAccountNumber()); assertEquals(1,history.size());
        assertEquals(TransactionStatus.FAILED,history.get(0).getStatus()); assertEquals(TransactionType.DEPOSIT,history.get(0).getType());
    }
}
