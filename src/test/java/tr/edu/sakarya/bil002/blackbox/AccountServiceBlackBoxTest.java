package tr.edu.sakarya.bil002.blackbox;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tr.edu.sakarya.bil002.exception.*;
import tr.edu.sakarya.bil002.model.*;
import tr.edu.sakarya.bil002.service.AccountService;
/** Test tasarimi kaynak okunmadan once PDF ve canli kabul vakalarindan olusturuldu. */
@SpringBootTest
class AccountServiceBlackBoxTest {
    @Autowired private AccountService service;
    private Account account(double balance) { return service.createAccount("BIL002 Blackbox","STANDARD",balance); }
    private String no(Account a) { return a.getAccountNumber(); }
    private double balance(Account a) { return service.getAccount(no(a)).getBalance(); }
    private AccountStatus state(Account a) { return service.getAccount(no(a)).getStatus(); }
    // EP-01: R-2.5
    @Test
    void deposit_gecerliMiktar_basarili() {
        var a=account(100); service.deposit(no(a),50d); assertEquals(150,balance(a),.001);
    }

    // EP-02: R-2.2
    @Test @Tag("hata")
    void deposit_sifirMiktar_reddedilmeli() {
        var a=account(100); assertThrows(IllegalArgumentException.class,()->service.deposit(no(a),0d));
    }

    // EP-03: R-2.2, G-4
    @Test
    void deposit_negatifMiktar_reddedilmeli() {
        var a=account(100); assertThrows(IllegalArgumentException.class,()->service.deposit(no(a),-1d)); assertEquals(100,balance(a),.001);
    }

    // EP-04: R-2.3
    @Test
    void deposit_dondurulmusHesap_reddedilmeli() {
        var a=account(100); service.freezeAccount(no(a)); assertThrows(InvalidAccountStateException.class,()->service.deposit(no(a),1d));
    }

    // EP-05: R-2.3
    @Test
    void deposit_kapaliHesap_reddedilmeli() {
        var a=account(0); service.closeAccount(no(a)); assertThrows(InvalidAccountStateException.class,()->service.deposit(no(a),1d));
    }

    // BVA-01: R-2.2
    @Test @Tag("hata")
    void deposit_sifirTL_sinirDegeri() {
        var a=account(100); assertThrows(IllegalArgumentException.class,()->service.deposit(no(a),0d));
    }

    // BVA-02: R-2.2, R-2.5
    @Test
    void deposit_birKurus_minimumGecerli() {
        var a=account(0); service.deposit(no(a),.01); assertEquals(.01,balance(a),.001);
    }

    // BVA-03: R-2.4, §3
    @Test
    void deposit_standartMaksimum_10000TL() {
        var a=account(0); service.deposit(no(a),10000d); assertEquals(10000,balance(a),.001);
    }

    // BVA-04: R-2.4, §3
    @Test
    void deposit_standartMaksimumuAsan_10001TL() {
        var a=account(0); assertThrows(LimitExceededException.class,()->service.deposit(no(a),10000.01)); assertEquals(0,balance(a),.001);
    }

    // BVA-05: R-3.4
    @Test @Tag("hata")
    void withdraw_tamBakiye_cekilebilmeli() {
        var a=account(100); assertDoesNotThrow(()->service.withdraw(no(a),100d)); assertEquals(0,balance(a),.001);
    }

    // BVA-06: R-3.4, G-4
    @Test
    void withdraw_bakiyedenFazla_reddedilmeli() {
        var a=account(100); assertThrows(InsufficientBalanceException.class,()->service.withdraw(no(a),100.01)); assertEquals(100,balance(a),.001);
    }

    // ST-01: §4.2, R-5.2
    @Test
    void hesap_aktiftenDonduruldu() {
        var a=account(100); service.freezeAccount(no(a)); assertEquals(AccountStatus.FROZEN,state(a)); assertEquals(100,balance(a),.001);
    }

    // ST-06: §4.2, R-6.2
    @Test
    void hesap_donduruldutanAktife() {
        var a=account(100); service.freezeAccount(no(a)); service.unfreezeAccount(no(a)); assertEquals(AccountStatus.ACTIVE,state(a)); assertEquals(100,balance(a),.001);
    }

    // ST-03: §4.2, R-7.3
    @Test
    void hesap_aktiftenKapali() {
        var a=account(0); service.closeAccount(no(a)); assertEquals(AccountStatus.CLOSED,state(a));
    }

    // ST-10: §4.2, R-7.4
    @Test
    void hesap_kapaliHesapYenidenAcilamaz() {
        var a=account(0); service.closeAccount(no(a)); assertThrows(InvalidAccountStateException.class,()->service.unfreezeAccount(no(a))); assertEquals(AccountStatus.CLOSED,state(a));
    }

    // ST-07: §4.2
    @Test
    void hesap_dondurulmusHesapKapatma_bakiyeSifirsa() {
        var a=account(0); service.freezeAccount(no(a)); service.closeAccount(no(a)); assertEquals(AccountStatus.CLOSED,state(a));
    }

    // DT-01: R-4.6, G-5
    @Test
    void transfer_ikisiDeAktif_basarili() {
        var a=account(100); var b=account(0); service.transfer(no(a),no(b),25d); assertEquals(75,balance(a),.001); assertEquals(25,balance(b),.001);
    }

    // DT-02: R-4.3, G-4
    @Test
    void transfer_kaynakDondurulmus_reddedilmeli() {
        var a=account(100); var b=account(0); service.freezeAccount(no(a)); assertThrows(InvalidAccountStateException.class,()->service.transfer(no(a),no(b),1d)); assertEquals(100,balance(a),.001); assertEquals(0,balance(b),.001);
    }

    // DT-03: R-4.3
    @Test @Tag("hata")
    void transfer_hedefDondurulmus_reddedilmeli() {
        var a=account(100); var b=account(0); service.freezeAccount(no(b)); assertThrows(InvalidAccountStateException.class,()->service.transfer(no(a),no(b),1d));
    }

    // DT-04: R-4.4
    @Test @Tag("hata")
    void transfer_ayniHesap_reddedilmeli() {
        var a=account(100); assertThrows(IllegalArgumentException.class,()->service.transfer(no(a),no(a),10d));
    }

    // CREATE-NAME-1: R-1.1
    @Test
    void create_invalidOwner1() {
        assertThrows(IllegalArgumentException.class,()->service.createAccount(null,"STANDARD",0d));
    }

    // CREATE-NAME-2: R-1.1
    @Test
    void create_invalidOwner2() {
        assertThrows(IllegalArgumentException.class,()->service.createAccount("","STANDARD",0d));
    }

    // CREATE-NAME-3: R-1.1
    @Test
    void create_invalidOwner3() {
        assertThrows(IllegalArgumentException.class,()->service.createAccount("   ","STANDARD",0d));
    }

    // CREATE-TYPE-1: R-1.2
    @Test
    void create_invalidType1() {
        assertThrows(IllegalArgumentException.class,()->service.createAccount("Test",null,0d));
    }

    // CREATE-TYPE-2: R-1.2
    @Test
    void create_invalidType2() {
        assertThrows(IllegalArgumentException.class,()->service.createAccount("Test","standard",0d));
    }

    // CREATE-TYPE-3: R-1.2
    @Test
    void create_invalidType3() {
        assertThrows(IllegalArgumentException.class,()->service.createAccount("Test","GOLD",0d));
    }

    // CREATE-NULL: R-1.3, R-1.6, R-1.7
    @Test
    void create_nullBalance() {
        var a=service.createAccount("Test","STANDARD",null); assertEquals(0,a.getBalance(),.001); assertEquals(AccountStatus.ACTIVE,a.getStatus()); assertTrue(service.getTransactionHistory(no(a)).isEmpty());
    }

    // CREATE-NEG: R-1.4
    @Test @Tag("hata")
    void create_negativeBalanceRejected() {
        assertThrows(IllegalArgumentException.class,()->service.createAccount("Test","STANDARD",-.01));
    }

    // CREATE-UNIQUE: R-1.5
    @Test
    void create_uniqueNumber() {
        var a=account(0); var b=account(0); assertTrue(no(a).matches("[1-9][0-9]{9}")); assertNotEquals(no(a),no(b));
    }

    // BVA-PREMIUM-MAX: R-2.4, §3
    @Test
    void deposit_premiumMaximum() {
        var a=service.createAccount("Premium","PREMIUM",0d); service.deposit(no(a),50000d); assertEquals(50000,balance(a),.001);
    }

    // BVA-PREMIUM-OVER: R-2.4, §3
    @Test
    void deposit_premiumOverMaximum() {
        var a=service.createAccount("Premium","PREMIUM",0d); assertThrows(LimitExceededException.class,()->service.deposit(no(a),50000.01));
    }

    // BVA-WITHDRAW-ZERO: R-3.2
    @Test
    void withdraw_zero() {
        assertThrows(IllegalArgumentException.class,()->service.withdraw(no(account(100)),0d));
    }

    // BVA-WITHDRAW-CENT: R-3.6
    @Test
    void withdraw_oneCent() {
        var a=account(100); service.withdraw(no(a),.01); assertEquals(99.99,balance(a),.001);
    }

    // ST-02: §4.2
    @Test
    void state_activeCannotUnfreeze() {
        var a=account(0); assertThrows(InvalidAccountStateException.class,()->service.unfreezeAccount(no(a)));
    }

    // ST-04: §4.2, R-7.2
    @Test @Tag("hata")
    void state_fundedActiveCannotClose() {
        var a=account(1); assertThrows(InvalidAccountStateException.class,()->service.closeAccount(no(a)));
    }

    // ST-05: §4.2, R-5.1
    @Test @Tag("hata")
    void state_frozenCannotFreezeAgain() {
        var a=account(0); service.freezeAccount(no(a)); assertThrows(InvalidAccountStateException.class,()->service.freezeAccount(no(a)));
    }

    // ST-08: §4.2, R-7.2
    @Test @Tag("hata")
    void state_fundedFrozenCannotClose() {
        var a=account(1); service.freezeAccount(no(a)); assertThrows(InvalidAccountStateException.class,()->service.closeAccount(no(a)));
    }

    // ST-09: §4.2
    @Test
    void state_closedCannotFreeze() {
        var a=account(0); service.closeAccount(no(a)); assertThrows(InvalidAccountStateException.class,()->service.freezeAccount(no(a)));
    }

    // ST-11: §4.2
    @Test
    void state_closedCannotClose() {
        var a=account(0); service.closeAccount(no(a)); assertThrows(InvalidAccountStateException.class,()->service.closeAccount(no(a)));
    }

    // DT-05: R-4.5
    @Test
    void transfer_exactBalance() {
        var a=account(100); var b=account(0); service.transfer(no(a),no(b),100d); assertEquals(0,balance(a),.001); assertEquals(100,balance(b),.001);
    }

    // DT-06: R-4.5, G-4
    @Test
    void transfer_insufficientBalance() {
        var a=account(100); var b=account(0); assertThrows(InsufficientBalanceException.class,()->service.transfer(no(a),no(b),100.01)); assertEquals(100,balance(a),.001); assertEquals(0,balance(b),.001);
    }

    // DT-07: R-4.3
    @Test @Tag("hata")
    void transfer_closedTarget() {
        var a=account(100); var b=account(0); service.closeAccount(no(b)); assertThrows(InvalidAccountStateException.class,()->service.transfer(no(a),no(b),1d));
    }

    // DT-08: R-4.8
    @Test
    void transfer_separateFromWithdrawalLimit() {
        var a=account(20000); var b=account(0); service.withdraw(no(a),4999d); service.transfer(no(a),no(b),6000d); assertDoesNotThrow(()->service.withdraw(no(a),1d)); assertEquals(9000,balance(a),.001);
    }

    // EP-FAILED: R-2.7, §6
    @Test @Tag("hata")
    void history_failedDeposit() {
        var a=account(100); assertThrows(IllegalArgumentException.class,()->service.deposit(no(a),-1d)); assertEquals(1,service.getTransactionHistory(no(a)).size());
    }

    // EP-FROZEN-WITHDRAW: R-3.3, G-4
    @Test @Tag("hata")
    void withdraw_frozenRejected() {
        var a=account(100); service.freezeAccount(no(a)); assertThrows(InvalidAccountStateException.class,()->service.withdraw(no(a),1d));
    }
}
