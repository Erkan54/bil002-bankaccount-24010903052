Feature: Hesap durumu
  # §4.2, R-5.2, R-6.1, R-7.2, R-3.3
  Scenario: Dondurma bakiyeyi korur
    Given a STANDARD account has 100 TL
    When the customer freezes the account
    Then the operation succeeds
    And the first account state is FROZEN
    And the first account balance is 100 TL

  Scenario: Aktif hesapta dondurma kaldirma reddedilir
    Given a STANDARD account has 0 TL
    When the customer unfreezes the account
    Then the operation is rejected due to account state

  @hata
  Scenario: H-06 Bakiyeli hesap kapatilamaz
    Given a STANDARD account has 1 TL
    When the customer closes the account
    Then the operation is rejected due to account state

  @hata
  Scenario: H-08 Donuk hesaptan para cekilemez
    Given a STANDARD account has 100 TL
    And the first account is frozen
    When the customer withdraws 1 TL
    Then the operation is rejected due to account state
