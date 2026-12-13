Feature: Para cekme
  # R-3.4, R-3.6
  Scenario Outline: Gecerli cekim bakiyeden dusulur
    Given a STANDARD account has 100 TL
    When the customer withdraws <amount> TL
    Then the operation succeeds
    And the first account balance is <balance> TL
    Examples:
      | amount | balance |
      | 0.01   | 99.99   |
      | 99.99  | 0.01    |

  @hata
  Scenario: H-04 Bakiyenin tamami cekilebilir
    Given a STANDARD account has 100 TL
    When the customer withdraws 100 TL
    Then the operation succeeds
    And the first account balance is 0 TL
