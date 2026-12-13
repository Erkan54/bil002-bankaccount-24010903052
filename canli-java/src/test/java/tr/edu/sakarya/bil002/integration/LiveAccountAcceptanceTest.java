package tr.edu.sakarya.bil002.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import com.google.gson.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.time.Duration;
import org.junit.jupiter.api.*;

/** Gercek HTTP kabul testi; MockMvc veya kaynak kod testinin yerine gecmez. */
@Tag("canli")
class LiveAccountAcceptanceTest {
    private static final Gson JSON = new Gson();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private static String base;
    record Response(int code, JsonElement body) {
        JsonObject object() { return body.getAsJsonObject(); }
    }

    @BeforeAll
    static void configure() throws Exception {
        base = System.getenv("BANK_BASE_URL");
        String config = System.getProperty("bank.config");
        if (config != null) base = JsonParser.parseString(Files.readString(Path.of(config))).getAsJsonObject().get("baseUrl").getAsString();
        assumeTrue(base != null && !base.isBlank(), "Canli test icin BANK_BASE_URL veya -Dbank.config gerekli");
        base = base.replaceAll("/+$", "");
    }

    private Response call(String method, String path, Object body) throws Exception {
        HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(base + path)).timeout(Duration.ofSeconds(25))
            .header("User-Agent", "Mozilla/5.0").header("Content-Type", "application/json");
        req.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(JSON.toJson(body)));
        HttpResponse<String> r = HTTP.send(req.build(), HttpResponse.BodyHandlers.ofString());
        JsonElement parsed = r.body().isBlank() ? JsonNull.INSTANCE : JsonParser.parseString(r.body());
        return new Response(r.statusCode(), parsed);
    }
    private java.util.Map<String,Object> fields(Object... values) {
        var map = new java.util.LinkedHashMap<String,Object>();
        for (int i=0; i<values.length; i+=2) map.put((String) values[i], values[i+1]);
        return map;
    }
    private String account(double balance, String kind) throws Exception {
        Response r = call("POST", "/api/accounts", fields("ownerName", "BIL002 Java", "accountType", kind, "initialBalance", balance));
        assertEquals(201, r.code(), "Baslangic hesabi acilamadi");
        return r.object().get("accountNumber").getAsString();
    }
    private String account(double balance) throws Exception { return account(balance, "STANDARD"); }
    private Response action(String n, String action, Double amount) throws Exception {
        return call("POST", "/api/accounts/"+n+"/"+action, amount == null ? null : fields("amount", amount));
    }
    private JsonObject get(String n) throws Exception {
        Response r=call("GET", "/api/accounts/"+n, null); assertEquals(200, r.code()); return r.object();
    }
    private double balance(String n) throws Exception { return get(n).get("balance").getAsDouble(); }
    private JsonArray history(String n) throws Exception {
        Response r=call("GET", "/api/accounts/"+n+"/transactions", null); assertEquals(200,r.code()); return r.body().getAsJsonArray();
    }
    private Response transfer(String from, String to, double amount) throws Exception {
        return call("POST", "/api/transactions/transfer", fields("fromAccount",from,"toAccount",to,"amount",amount));
    }

    @Test void r11_blankOwnerRejected() throws Exception {
        assertEquals(400,call("POST","/api/accounts",fields("ownerName"," ","accountType","STANDARD")).code());
    }
    @Test void r12_lowercaseTypeRejected() throws Exception {
        assertEquals(400,call("POST","/api/accounts",fields("ownerName","Test","accountType","standard")).code());
    }
    @Test void r13_omittedBalanceDefaultsToZero() throws Exception {
        Response r=call("POST","/api/accounts",fields("ownerName","Test","accountType","STANDARD"));
        assertEquals(201,r.code()); assertEquals(0,r.object().get("balance").getAsDouble(),.001);
    }
    @Test @Tag("hata") void h01_negativeInitialBalanceRejected() throws Exception {
        // R-1.4, H-01
        assertEquals(400,call("POST","/api/accounts",fields("ownerName","Test","accountType","STANDARD","initialBalance",-.01)).code());
    }
    @Test void r15_accountNumberFormatAndUniqueness() throws Exception {
        String a=account(0), b=account(0); assertTrue(a.matches("[1-9][0-9]{9}")); assertNotEquals(a,b);
    }
    @Test void r16_newAccountActive() throws Exception {
        assertEquals("ACTIVE",get(account(0)).get("status").getAsString());
    }
    @Test void r17_creationDoesNotAddTransaction() throws Exception { assertEquals(0,history(account(0)).size()); }
    @Test void r24_standardInclusiveDepositLimit() throws Exception {
        String n=account(0); assertEquals(200,action(n,"deposit",10000d).code()); assertEquals(10000,balance(n),.001);
    }
    @Test void r24_premiumInclusiveDepositLimit() throws Exception {
        String n=account(0,"PREMIUM"); assertEquals(200,action(n,"deposit",50000d).code()); assertEquals(50000,balance(n),.001);
    }
    @Test void r24_overDepositLimitPreservesBalance() throws Exception {
        String n=account(100); assertEquals(422,action(n,"deposit",10000.01).code()); assertEquals(100,balance(n),.001);
    }
    @Test @Tag("hata") void h02_zeroDepositRejected() throws Exception {
        // R-2.2, H-02
        assertEquals(400,action(account(100),"deposit",0d).code());
    }
    @Test @Tag("hata") void h03_rejectedDepositRecordedAsFailed() throws Exception {
        // R-2.7, §6, H-03
        String n=account(100); assertEquals(400,action(n,"deposit",-1d).code());
        JsonArray h=history(n); assertEquals(1,h.size()); assertEquals("FAILED",h.get(0).getAsJsonObject().get("status").getAsString());
    }
    @Test void r36_positiveWithdrawalSubtracts() throws Exception {
        String n=account(100); assertEquals(200,action(n,"withdraw",1d).code()); assertEquals(99,balance(n),.001);
    }
    @Test void r34_overBalanceRejected() throws Exception {
        String n=account(100); assertEquals(422,action(n,"withdraw",100.01).code()); assertEquals(100,balance(n),.001);
    }
    @Test @Tag("hata") void h04_exactBalanceCanBeWithdrawn() throws Exception {
        // R-3.4, H-04
        String n=account(100); assertEquals(200,action(n,"withdraw",100d).code()); assertEquals(0,balance(n),.001);
    }
    @Test void r35_standardDailyLimitInclusive() throws Exception {
        String n=account(20000); assertEquals(200,action(n,"withdraw",5000d).code()); assertEquals(15000,balance(n),.001);
    }
    @Test @Tag("hata") void h05_premiumDailyLimitInclusive() throws Exception {
        // R-3.5, §3, H-05
        String n=account(100000,"PREMIUM"); assertEquals(200,action(n,"withdraw",20000d).code()); assertEquals(80000,balance(n),.001);
    }
    @Test void r35_accumulatedStandardLimit() throws Exception {
        String n=account(20000); assertEquals(200,action(n,"withdraw",4999d).code());
        assertEquals(200,action(n,"withdraw",1d).code()); assertEquals(422,action(n,"withdraw",.01).code());
        assertEquals(15000,balance(n),.001);
    }
    @Test void r52_freezePreservesBalance() throws Exception {
        String n=account(100); assertEquals(200,action(n,"freeze",null).code());
        assertEquals("FROZEN",get(n).get("status").getAsString()); assertEquals(100,balance(n),.001);
    }
    @Test @Tag("hata") void h07_alreadyFrozenCannotFreezeAgain() throws Exception {
        // R-5.1, §4.2, H-07
        String n=account(0); assertEquals(200,action(n,"freeze",null).code()); assertEquals(409,action(n,"freeze",null).code());
    }
    @Test void r62_unfreezeFrozenAccount() throws Exception {
        String n=account(100); action(n,"freeze",null); assertEquals(200,action(n,"unfreeze",null).code());
        assertEquals("ACTIVE",get(n).get("status").getAsString()); assertEquals(100,balance(n),.001);
    }
    @Test void r61_activeCannotUnfreeze() throws Exception { assertEquals(409,action(account(0),"unfreeze",null).code()); }
    @Test void r73_closeZeroBalanceAccount() throws Exception {
        String n=account(0); assertEquals(200,action(n,"close",null).code()); assertEquals("CLOSED",get(n).get("status").getAsString());
    }
    @Test @Tag("hata") void h06_fundedAccountCannotClose() throws Exception {
        // R-7.2, H-06
        String n=account(1); assertEquals(409,action(n,"close",null).code()); assertEquals("ACTIVE",get(n).get("status").getAsString());
    }
    @Test void r74_closedCannotReopen() throws Exception {
        String n=account(0); action(n,"close",null); assertEquals(409,action(n,"unfreeze",null).code());
    }
    @Test @Tag("hata") void h08_frozenWithdrawalRejected() throws Exception {
        // R-3.3, H-08
        String n=account(100); action(n,"freeze",null); assertEquals(409,action(n,"withdraw",1d).code()); assertEquals(100,balance(n),.001);
    }
    @Test @Tag("hata") void h08_closedWithdrawalReturnsConflict() throws Exception {
        // R-3.3, §7, H-08
        String n=account(0); action(n,"close",null); assertEquals(409,action(n,"withdraw",1d).code());
    }
    @Test void r23_frozenDepositRejected() throws Exception {
        String n=account(100); action(n,"freeze",null); assertEquals(409,action(n,"deposit",1d).code()); assertEquals(100,balance(n),.001);
    }
    @Test void r46_transferBalancesAndRecords() throws Exception {
        String a=account(100),b=account(0); assertEquals(200,transfer(a,b,25).code());
        assertEquals(75,balance(a),.001); assertEquals(25,balance(b),.001);
        assertEquals("TRANSFER",history(a).get(0).getAsJsonObject().get("type").getAsString()); assertEquals(1,history(b).size());
    }
    @Test void r43_frozenSourceRejected() throws Exception {
        String a=account(100),b=account(0); action(a,"freeze",null); assertEquals(409,transfer(a,b,1).code());
        assertEquals(100,balance(a),.001); assertEquals(0,balance(b),.001);
    }
    @Test @Tag("hata") void h09_frozenTargetRejected() throws Exception {
        // R-4.3, H-09
        String a=account(100),b=account(0); action(b,"freeze",null); assertEquals(409,transfer(a,b,1).code());
    }
    @Test @Tag("hata") void h09_closedTargetRejected() throws Exception {
        // R-4.3, H-09
        String a=account(100),b=account(0); action(b,"close",null); assertEquals(409,transfer(a,b,1).code());
    }
    @Test @Tag("hata") void h10_selfTransferRejected() throws Exception {
        // R-4.4, H-10
        String n=account(100); assertEquals(400,transfer(n,n,10).code()); assertEquals(100,balance(n),.001);
    }
    @Test void r42_missingTransferTargetPreservesSource() throws Exception {
        String n=account(100); assertEquals(404,transfer(n,"0000000000",25).code()); assertEquals(100,balance(n),.001);
    }
    @Test @Tag("hata") void h11_standardInterestIncludesCents() throws Exception {
        // R-8.3, H-11
        String n=account(1000); assertEquals(200,action(n,"interest",null).code()); assertEquals(1002.5,balance(n),.001);
    }
    @Test @Tag("hata") void h11_premiumInterestRoundedHalfUp() throws Exception {
        // R-8.3, H-11
        String n=account(1000,"PREMIUM"); action(n,"interest",null); assertEquals(1004.17,balance(n),.001);
    }
    @Test @Tag("hata") void h11_halfCentRoundsUp() throws Exception {
        // R-8.3, H-11
        String n=account(2); action(n,"interest",null); assertEquals(2.01,balance(n),.001);
    }
    @Test void r85_zeroInterestStillRecorded() throws Exception {
        String n=account(0); assertEquals(200,action(n,"interest",null).code()); assertEquals(0,balance(n),.001);
        assertEquals("INTEREST",history(n).get(0).getAsJsonObject().get("type").getAsString());
    }
    @Test void r93_successfulHistoryNewestFirst() throws Exception {
        String n=account(100); action(n,"deposit",1d); action(n,"withdraw",2d);
        JsonArray h=history(n); assertEquals(2,h.size()); assertEquals(2,h.get(0).getAsJsonObject().get("amount").getAsDouble(),.001);
    }
    @Test @Tag("hata") void h03_failedWithdrawalRecorded() throws Exception {
        // R-3.8, H-03
        String n=account(100); assertEquals(422,action(n,"withdraw",1000d).code()); assertEquals(1,history(n).size());
    }
    @Test @Tag("hata") void h12_missingAccountReturns404() throws Exception {
        // R-10.2, G-3, H-12
        Response r=call("GET","/api/accounts/0000000000",null); assertEquals(404,r.code()); assertFalse(r.body().isJsonNull());
    }
    @Test void r91_missingHistoryReturns404() throws Exception {
        assertEquals(404,call("GET","/api/accounts/0000000000/transactions",null).code());
    }
}
