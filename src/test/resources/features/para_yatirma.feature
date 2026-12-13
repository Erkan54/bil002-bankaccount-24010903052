Feature: Para yatirma
  # R-2.2, R-2.4, R-2.5
  Scenario Outline: Gecerli tutarlar bakiyeye eklenir
    Given a STANDARD account has 100 TL
    When the customer deposits <amount> TL
    Then the operation succeeds
    And the first account balance is <balance> TL
    Examples:
      | amount | balance |
      | 0.01   | 100.01  |
      | 10000  | 10100   |

  @hata
  Scenario: H-02 Sifir TL yatirma reddedilir
    Given a STANDARD account has 100 TL
    When the customer deposits 0 TL
    Then the operation is rejected as invalid input

  @hata
  Scenario: H-03 Reddedilen yatirma FAILED olarak kaydedilir
    Given a STANDARD account has 100 TL
    When the customer deposits -1 TL
    Then the operation is rejected as invalid input
    And a failed deposit is present in the history
