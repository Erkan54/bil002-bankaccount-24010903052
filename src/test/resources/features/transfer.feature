Feature: Hesaplar arasi transfer
  # R-4.3, R-4.4, R-4.6, G-5
  Scenario: Farkli aktif hesaplarda toplam para korunur
    Given a STANDARD account has 100 TL
    And another account holds 0 TL
    When the customer transfers 25 TL to the second account
    Then the operation succeeds
    And the first account balance is 75 TL
    And the second account balance is 25 TL

  @hata
  Scenario: H-09 Donuk hedefe transfer reddedilir
    Given a STANDARD account has 100 TL
    And another account holds 0 TL
    And the second account is frozen
    When the customer transfers 1 TL to the second account
    Then the operation is rejected due to account state

  @hata
  Scenario: H-10 Ayni hesaba transfer reddedilir
    Given a STANDARD account has 100 TL
    When the customer transfers 10 TL to the same account
    Then the operation is rejected as invalid input
