package tr.edu.sakarya.bil002.whitebox;
import static org.junit.jupiter.api.Assertions.*;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tr.edu.sakarya.bil002.exception.*;
import tr.edu.sakarya.bil002.model.*;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.*;

@SpringBootTest
class AccountServiceWhiteBoxTest {
    @Autowired private AccountService service;
    @Autowired private TransactionService transactions;
    @Autowired private TransactionRepository repository;
    private Account account(String kind,double balance) { return service.createAccount("BIL002 Whitebox",kind,balance); }
    @Test @Tag("hata") void calculateInterest_standartHesap_dogruFaiz() {
        var a=account("STANDARD",1000); service.calculateInterest(a.getAccountNumber());
        assertEquals(1002.5,service.getAccount(a.getAccountNumber()).getBalance(),.001); // H-11
    }
    @Test @Tag("hata") void calculateInterest_premiumHesap_dogruFaiz() {
        var a=account("PREMIUM",1000); service.calculateInterest(a.getAccountNumber());
        assertEquals(1004.17,service.getAccount(a.getAccountNumber()).getBalance(),.001); // H-11
    }
    @Test void withdraw_gunlukLimitKontrol_standart() {
        var a=account("STANDARD",20000); service.withdraw(a.getAccountNumber(),5000d);
        assertThrows(LimitExceededException.class,()->service.withdraw(a.getAccountNumber(),.01));
        assertEquals(15000,service.getAccount(a.getAccountNumber()).getBalance(),.001);
    }
    @Test @Tag("hata") void withdraw_gunlukLimitKontrol_premium() {
        var a=account("PREMIUM",100000); assertDoesNotThrow(()->service.withdraw(a.getAccountNumber(),20000d)); // H-05
    }
    @Test void premiumBelowAndOverLimitBranches() {
        var a=account("PREMIUM",100000); service.withdraw(a.getAccountNumber(),19999d);
        assertThrows(LimitExceededException.class,()->service.withdraw(a.getAccountNumber(),2d));
        assertEquals(80001,service.getAccount(a.getAccountNumber()).getBalance(),.001);
    }
    @Test void nullAndNegativeAmountsRejectBeforeMutation() {
        var a=account("STANDARD",100);
        assertThrows(IllegalArgumentException.class,()->service.deposit(a.getAccountNumber(),null));
        assertThrows(IllegalArgumentException.class,()->service.withdraw(a.getAccountNumber(),null));
        assertThrows(IllegalArgumentException.class,()->service.withdraw(a.getAccountNumber(),-1d));
        assertThrows(IllegalArgumentException.class,()->service.transfer(a.getAccountNumber(),"0000000000",null));
        assertThrows(IllegalArgumentException.class,()->service.transfer(a.getAccountNumber(),"0000000000",0d));
        assertEquals(100,service.getAccount(a.getAccountNumber()).getBalance(),.001);
    }
    @Test void missingAccountAndOptionalBranches() {
        assertTrue(service.findAccount("0000000000").isEmpty());
        assertThrows(AccountNotFoundException.class,()->service.getAccount("0000000000"));
        assertThrows(AccountNotFoundException.class,()->service.getTransactionHistory("0000000000"));
        var a=account("STANDARD",0); assertTrue(service.findAccount(a.getAccountNumber()).isPresent());
        assertTrue(service.getAllAccounts().stream().anyMatch(x->x.getAccountNumber().equals(a.getAccountNumber())));
    }
    @Test void frozenAndClosedInterestReject() {
        var a=account("STANDARD",0); service.freezeAccount(a.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,()->service.calculateInterest(a.getAccountNumber()));
        service.closeAccount(a.getAccountNumber());
        assertThrows(InvalidAccountStateException.class,()->service.calculateInterest(a.getAccountNumber()));
    }
    private Transaction record(String number,TransactionType type,TransactionStatus status,double amount,LocalDateTime time) {
        var t=new Transaction(number,type,amount,10000d,"Whitebox fixture",status); t.setTimestamp(time); return repository.save(t);
    }
    @Test void dailyTotalExcludesFailedAndTransfers() {
        var a=account("STANDARD",10000); String n=a.getAccountNumber(); LocalDateTime now=LocalDateTime.now();
        record(n,TransactionType.WITHDRAWAL,TransactionStatus.FAILED,5000,now);
        record(n,TransactionType.TRANSFER,TransactionStatus.SUCCESS,6000,now);
        record(n,TransactionType.DEPOSIT,TransactionStatus.SUCCESS,100,now);
        record(n,TransactionType.WITHDRAWAL,TransactionStatus.SUCCESS,25,now);
        assertEquals(25,transactions.getDailyWithdrawalTotal(n),.001);
    }
    @Test @Tag("hata") void previousDayWithdrawalsDoNotUseTodaysLimit() {
        // H-14: R-3.5 / G-6; sunucu yerel gunu. Zaman beklemek yerine gecmis fixture kurulur.
        var a=account("STANDARD",10000); String n=a.getAccountNumber();
        record(n,TransactionType.WITHDRAWAL,TransactionStatus.SUCCESS,5000,LocalDateTime.now().minusDays(1));
        assertEquals(0,transactions.getDailyWithdrawalTotal(n),.001);
    }
    @Test @Tag("hata") void previousDayDoesNotBlockNewWithdrawal() {
        var a=account("STANDARD",10000); String n=a.getAccountNumber();
        record(n,TransactionType.WITHDRAWAL,TransactionStatus.SUCCESS,5000,LocalDateTime.now().minusDays(1));
        assertDoesNotThrow(()->service.withdraw(n,1d)); // H-14
        assertEquals(9999,service.getAccount(n).getBalance(),.001);
    }
    @Test void historySameTimestampUsesDescendingId() {
        var a=account("STANDARD",0); String n=a.getAccountNumber(); LocalDateTime time=LocalDateTime.now().minusMinutes(1);
        var first=record(n,TransactionType.DEPOSIT,TransactionStatus.SUCCESS,1,time);
        var last=record(n,TransactionType.DEPOSIT,TransactionStatus.SUCCESS,2,time);
        var h=transactions.getHistory(n); assertEquals(2,h.size());
        assertEquals(last.getId(),h.get(0).getId()); assertEquals(first.getId(),h.get(1).getId());
    }
}
