package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import com.google.gson.*;
import io.cucumber.java.Before;
import io.cucumber.java.en.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import java.util.Map;

public class BankSteps {
    private String base, number, target;
    private int code;
    private JsonElement response;
    private final Gson json = new Gson();
    private static final HttpClient HTTP=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Before public void configure() throws Exception {
        base=System.getenv("BANK_BASE_URL");
        String config=System.getProperty("bank.config");
        if(config!=null) base=JsonParser.parseString(Files.readString(Path.of(config))).getAsJsonObject().get("baseUrl").getAsString();
        assumeTrue(base!=null && !base.isBlank(),"Canli BDD icin BANK_BASE_URL veya -Dbank.config gerekli");
        base=base.replaceAll("/+$","");
    }
    private void call(String method,String path,Object body) throws Exception {
        var req=HttpRequest.newBuilder(URI.create(base+path)).timeout(Duration.ofSeconds(25))
            .header("Content-Type","application/json").header("User-Agent","Mozilla/5.0")
            .method(method,body==null?HttpRequest.BodyPublishers.noBody():HttpRequest.BodyPublishers.ofString(json.toJson(body))).build();
        var r=HTTP.send(req,HttpResponse.BodyHandlers.ofString()); code=r.statusCode();
        response=r.body().isBlank()?JsonNull.INSTANCE:JsonParser.parseString(r.body());
    }
    private String create(double balance,String kind) throws Exception {
        call("POST","/api/accounts",Map.of("ownerName","BIL002 BDD","accountType",kind,"initialBalance",balance));
        assertEquals(201,code,"Baslangic hesabi acilmali");
        return response.getAsJsonObject().get("accountNumber").getAsString();
    }
    private void action(String n,String op,Double amount) throws Exception {
        call("POST","/api/accounts/"+n+"/"+op,amount==null?null:Map.of("amount",amount));
    }
    private double balance(String n) throws Exception {
        call("GET","/api/accounts/"+n,null);assertEquals(200,code);
        return response.getAsJsonObject().get("balance").getAsDouble();
    }
    @Given("a {word} account has {double} TL")
    public void account(String kind,double balance) throws Exception {number=create(balance,kind);}
    @Given("another account holds {double} TL")
    public void second(double balance) throws Exception {target=create(balance,"STANDARD");}
    @Given("the first account is frozen")
    public void frozen() throws Exception {action(number,"freeze",null);assertEquals(200,code);}
    @Given("the second account is frozen")
    public void targetFrozen() throws Exception {action(target,"freeze",null);assertEquals(200,code);}
    @When("the customer deposits {double} TL")
    public void deposit(double amount) throws Exception {action(number,"deposit",amount);}
    @When("the customer withdraws {double} TL")
    public void withdraw(double amount) throws Exception {action(number,"withdraw",amount);}
    @When("the customer transfers {double} TL to the second account")
    public void transfer(double amount) throws Exception {
        call("POST","/api/transactions/transfer",Map.of("fromAccount",number,"toAccount",target,"amount",amount));
    }
    @When("the customer transfers {double} TL to the same account")
    public void self(double amount) throws Exception {
        call("POST","/api/transactions/transfer",Map.of("fromAccount",number,"toAccount",number,"amount",amount));
    }
    @When("the customer freezes the account")
    public void freeze() throws Exception {action(number,"freeze",null);}
    @When("the customer unfreezes the account")
    public void unfreeze() throws Exception {action(number,"unfreeze",null);}
    @When("the customer closes the account")
    public void close() throws Exception {action(number,"close",null);}
    @When("monthly interest is applied")
    public void interest() throws Exception {action(number,"interest",null);}
    @Then("the operation succeeds")
    public void success(){assertEquals(200,code);}
    @Then("the operation is rejected as invalid input")
    public void invalid(){assertEquals(400,code);}
    @Then("the operation is rejected due to account state")
    public void conflict(){assertEquals(409,code);}
    @Then("the first account balance is {double} TL")
    public void firstBalance(double expected) throws Exception {assertEquals(expected,balance(number),.001);}
    @Then("the second account balance is {double} TL")
    public void secondBalance(double expected) throws Exception {assertEquals(expected,balance(target),.001);}
    @Then("the first account state is {word}")
    public void state(String expected) throws Exception {
        call("GET","/api/accounts/"+number,null); assertEquals(200,code);
        assertEquals(expected,response.getAsJsonObject().get("status").getAsString());
    }
    @Then("a failed deposit is present in the history")
    public void failedHistory() throws Exception {
        call("GET","/api/accounts/"+number+"/transactions",null);assertEquals(200,code);
        var h=response.getAsJsonArray();assertEquals(1,h.size());
        assertEquals("FAILED",h.get(0).getAsJsonObject().get("status").getAsString());
        assertEquals("DEPOSIT",h.get(0).getAsJsonObject().get("type").getAsString());
    }
}
