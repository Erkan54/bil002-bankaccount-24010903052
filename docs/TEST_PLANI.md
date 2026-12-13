# Yerel kara kutu test planı ve gerçekleşen sonuçlar

45 metot: 33 geçti, 12 hata etiketiyle mevcut kusurları yakaladı. En az 20 farklı senaryo koşulu karşılandı. İki sıfır yatırma testi aynı sınırı EP/BVA teknikleriyle ele alır; kalan 43 metot farklı durumları kapsar. §4.2 tablosundaki 11 durum geçişi test edilmiştir.

| Test ID | Gereksinim | Teknik | Metot | Gerçek sonuç |
|---|---|---|---|---|
| EP-01 | R-2.5 | EP | AccountServiceBlackBoxTest.deposit_gecerliMiktar_basarili | Geçti |
| EP-02 | R-2.2 | EP | AccountServiceBlackBoxTest.deposit_sifirMiktar_reddedilmeli | H-02 |
| EP-03 | R-2.2, G-4 | EP | AccountServiceBlackBoxTest.deposit_negatifMiktar_reddedilmeli | Geçti |
| EP-04 | R-2.3 | EP | AccountServiceBlackBoxTest.deposit_dondurulmusHesap_reddedilmeli | Geçti |
| EP-05 | R-2.3 | EP | AccountServiceBlackBoxTest.deposit_kapaliHesap_reddedilmeli | Geçti |
| BVA-01 | R-2.2 | BVA | AccountServiceBlackBoxTest.deposit_sifirTL_sinirDegeri | H-02 |
| BVA-02 | R-2.2, R-2.5 | BVA | AccountServiceBlackBoxTest.deposit_birKurus_minimumGecerli | Geçti |
| BVA-03 | R-2.4, §3 | BVA | AccountServiceBlackBoxTest.deposit_standartMaksimum_10000TL | Geçti |
| BVA-04 | R-2.4, §3 | BVA | AccountServiceBlackBoxTest.deposit_standartMaksimumuAsan_10001TL | Geçti |
| BVA-05 | R-3.4 | BVA | AccountServiceBlackBoxTest.withdraw_tamBakiye_cekilebilmeli | H-04 |
| BVA-06 | R-3.4, G-4 | BVA | AccountServiceBlackBoxTest.withdraw_bakiyedenFazla_reddedilmeli | Geçti |
| ST-01 | §4.2, R-5.2 | Durum gecisi | AccountServiceBlackBoxTest.hesap_aktiftenDonduruldu | Geçti |
| ST-06 | §4.2, R-6.2 | Durum gecisi | AccountServiceBlackBoxTest.hesap_donduruldutanAktife | Geçti |
| ST-03 | §4.2, R-7.3 | Durum gecisi | AccountServiceBlackBoxTest.hesap_aktiftenKapali | Geçti |
| ST-10 | §4.2, R-7.4 | Durum gecisi | AccountServiceBlackBoxTest.hesap_kapaliHesapYenidenAcilamaz | Geçti |
| ST-07 | §4.2 | Durum gecisi | AccountServiceBlackBoxTest.hesap_dondurulmusHesapKapatma_bakiyeSifirsa | Geçti |
| DT-01 | R-4.6, G-5 | Karar tablosu | AccountServiceBlackBoxTest.transfer_ikisiDeAktif_basarili | Geçti |
| DT-02 | R-4.3, G-4 | Karar tablosu | AccountServiceBlackBoxTest.transfer_kaynakDondurulmus_reddedilmeli | Geçti |
| DT-03 | R-4.3 | Karar tablosu | AccountServiceBlackBoxTest.transfer_hedefDondurulmus_reddedilmeli | H-09 |
| DT-04 | R-4.4 | Karar tablosu | AccountServiceBlackBoxTest.transfer_ayniHesap_reddedilmeli | H-10 |
| CREATE-NAME-1 | R-1.1 | EP | AccountServiceBlackBoxTest.create_invalidOwner1 | Geçti |
| CREATE-NAME-2 | R-1.1 | EP | AccountServiceBlackBoxTest.create_invalidOwner2 | Geçti |
| CREATE-NAME-3 | R-1.1 | EP | AccountServiceBlackBoxTest.create_invalidOwner3 | Geçti |
| CREATE-TYPE-1 | R-1.2 | EP | AccountServiceBlackBoxTest.create_invalidType1 | Geçti |
| CREATE-TYPE-2 | R-1.2 | EP | AccountServiceBlackBoxTest.create_invalidType2 | Geçti |
| CREATE-TYPE-3 | R-1.2 | EP | AccountServiceBlackBoxTest.create_invalidType3 | Geçti |
| CREATE-NULL | R-1.3, R-1.6, R-1.7 | EP | AccountServiceBlackBoxTest.create_nullBalance | Geçti |
| CREATE-NEG | R-1.4 | BVA | AccountServiceBlackBoxTest.create_negativeBalanceRejected | H-01 |
| CREATE-UNIQUE | R-1.5 | EP | AccountServiceBlackBoxTest.create_uniqueNumber | Geçti |
| BVA-PREMIUM-MAX | R-2.4, §3 | BVA | AccountServiceBlackBoxTest.deposit_premiumMaximum | Geçti |
| BVA-PREMIUM-OVER | R-2.4, §3 | BVA | AccountServiceBlackBoxTest.deposit_premiumOverMaximum | Geçti |
| BVA-WITHDRAW-ZERO | R-3.2 | BVA | AccountServiceBlackBoxTest.withdraw_zero | Geçti |
| BVA-WITHDRAW-CENT | R-3.6 | BVA | AccountServiceBlackBoxTest.withdraw_oneCent | Geçti |
| ST-02 | §4.2 | Durum gecisi | AccountServiceBlackBoxTest.state_activeCannotUnfreeze | Geçti |
| ST-04 | §4.2, R-7.2 | Durum gecisi | AccountServiceBlackBoxTest.state_fundedActiveCannotClose | H-06 |
| ST-05 | §4.2, R-5.1 | Durum gecisi | AccountServiceBlackBoxTest.state_frozenCannotFreezeAgain | H-07 |
| ST-08 | §4.2, R-7.2 | Durum gecisi | AccountServiceBlackBoxTest.state_fundedFrozenCannotClose | H-06 |
| ST-09 | §4.2 | Durum gecisi | AccountServiceBlackBoxTest.state_closedCannotFreeze | Geçti |
| ST-11 | §4.2 | Durum gecisi | AccountServiceBlackBoxTest.state_closedCannotClose | Geçti |
| DT-05 | R-4.5 | BVA | AccountServiceBlackBoxTest.transfer_exactBalance | Geçti |
| DT-06 | R-4.5, G-4 | Karar tablosu | AccountServiceBlackBoxTest.transfer_insufficientBalance | Geçti |
| DT-07 | R-4.3 | Karar tablosu | AccountServiceBlackBoxTest.transfer_closedTarget | H-09 |
| DT-08 | R-4.8 | Karar tablosu | AccountServiceBlackBoxTest.transfer_separateFromWithdrawalLimit | Geçti |
| EP-FAILED | R-2.7, §6 | EP | AccountServiceBlackBoxTest.history_failedDeposit | H-03 |
| EP-FROZEN-WITHDRAW | R-3.3, G-4 | EP | AccountServiceBlackBoxTest.withdraw_frozenRejected | H-08 |

Beklenen değerler assertionlarda; gerçek çıktı docs/yerel/ XML ve log dosyalarındadır. 89 canlı kabul vakasının beklenen/gerçekleşen ayrıntıları ve tüm JSON gövdeleri docs/canli/sonuclar.json içindedir.
