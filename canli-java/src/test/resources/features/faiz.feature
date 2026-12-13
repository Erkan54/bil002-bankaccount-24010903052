Feature: Aylik faiz
  # R-8.2, R-8.3, R-8.4
  @hata
  Scenario Outline: H-11 Faiz kurusa yuvarlanarak bakiyeye eklenir
    Given a <type> account has 1000 TL
    When monthly interest is applied
    Then the operation succeeds
    And the first account balance is <balance> TL
    Examples:
      | type     | balance |
      | STANDARD | 1002.50 |
      | PREMIUM  | 1004.17 |

  Scenario: Sifir bakiyenin faizi sifirdir
    Given a STANDARD account has 0 TL
    When monthly interest is applied
    Then the operation succeeds
    And the first account balance is 0 TL
