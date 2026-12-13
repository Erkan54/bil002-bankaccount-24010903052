# BIL 002 Dönem Projesi Test Raporu

Öğrenci Adı: **Ahmet Nurullah Erkan**  
Öğrenci No: **24010903052**  
Tarih: 13 Aralık 2026 (Europe/Istanbul)  
Kısım 1 Repo URL: GitHub yayını bekleniyor (yerel repo hazır)  
Kısım 2 Repo URL: GitHub yayını bekleniyor (ayrı yerel repo hazır)

Kaynak: [Hocanın resmî şablonu](https://github.com/mykucukkara/bankaccount-api), başlangıç commit'i `f0e9cbd`. PDF'teki son teslim **18 Aralık 2026 Cuma** esas alındı. Şablon README/rehberindeki 20 Aralık ifadesiyle fark vardır; kullanıcıdan gelen PDF'teki daha erken tarih takip edildi. Gereksinimler ve mevcut CI dosyası değiştirilmedi.

**Doğrulanmış sonuç:** Yerelde 83 normal test geçti; 33 hata testi kasıtlı hataları yakalayarak kırmızı kaldı. Checkstyle 0 ihlal. Service paketinde 56/56 dal, 129/129 satır ve 676/676 instruction kapsandı. Canlı serviste 89 kabul senaryosu ve JMeter ölçümü yapıldı. Selenium 14/14 başarılıdır. Toplam 14 farklı davranış bulgusu raporlandı. GitHub'a yayım, uzaktaki Actions sonucu ve BYS teslimi henüz yapılmadı. Token kanıtlardan temizlendi.

# Kısım 1 — BankAccount API Testleri

## 1. Statik test sonuçları

`mvn -B checkstyle:check` Java 17 ile çalıştırıldı: **0 ihlal, BUILD SUCCESS**. Mevcut Checkstyle yapılandırması değiştirilmedi. SonarQube kurulmadı; statik kod incelemesi ve Checkstyle kullanıldı. Kaynak incelemesindeki mantıksal bulguların tamamı davranış testleriyle doğrulandı.

| Araç | Dosya / kural | Sonuç | Yorum |
|---|---|---|---|
| Checkstyle 10.17.0 | Şablondaki adlandırma, import, girinti ve biçim kuralları | 0 ihlal | Yapılandırma korunarak çalıştırıldı |
| Kod incelemesi + beyaz kutu | TransactionService.getDailyWithdrawalTotal, R-3.5/G-6 | H-14 | Tarih süzgeci yok; dünün fixture'ı bugünkü toplamda göründü |
| Kod incelemesi + BVA | AccountService.calculateInterest, R-8.3 | H-11 | Tamsayı işlemleri kuruş kaybını açıklıyor; beklenen/gerçekleşen testle kanıtlandı |

Kanıtlar: [Checkstyle XML](yerel/checkstyle-result.xml), [komut günlüğü](yerel/checkstyle.log).

## 2. Kara kutu test vakaları

PDF'teki gereksinimlerden, kaynak kod görülmeden tasarlanan 89 canlı API senaryosu çalıştırıldı. **60 PASS, 29 FAIL, 0 ERROR**; 316 HTTP isteği ve 806 doğrulama kaydı oluştu. 58 doğrulama başarısızdır; aynı davranış birden çok assertion ve senaryoyu etkileyebilir. Bu yüzden 29 başarısız senaryo, 29 ayrı hata olarak raporlanmadı. Canlıda 12 fonksiyonel ve 1 eşzamanlılık davranışı; ek yerel beyaz kutuda 1 tarih davranışı olmak üzere 14 bulgu kaydedildi.

### 2.1 Denklik sınıfları

Ad: null/boş/boşluk/geçerli; tür: STANDARD/PREMIUM/geçersiz; bakiye: negatif/sıfır/pozitif; hesap: mevcut/olmayan; durum: ACTIVE/FROZEN/CLOSED sınıfları denenmiştir. CREATE ve STATE vakaları aşağıdaki tabloya ve ham kanıta bağlanır.

### 2.2 Sınır değer analizi

Yatırma: -0.01, 0, 0.01; STANDARD 9999.99/10000/10000.01; PREMIUM 49999.99/50000/50000.01. Çekme: -0.01/0/0.01 ve 99.99/100/100.01. Günlük limit: STANDARD 4999.99/5000/5000.01; PREMIUM 19999.99/20000/20000.01. Faiz: yarım kuruş için 2 TL STANDARD bakiye. Beklenen ve gerçekleşen her değer [JSON kanıtındaki](canli/sonuclar.json) `checks.expected/actual` alanlarında saklanır.

### 2.3 Karar tablosu

| Kaynak | Hedef | Aynı hesap | Tutar / bakiye | Beklenen | Gerçekleşen | Test |
|---|---|---|---|---|---|---|
| ACTIVE | ACTIVE | Hayır | 25 / 100 | 200; 75 ve 25 | Uygun | TRANSFER-01 |
| ACTIVE | ACTIVE | Hayır | 100 / 100 | 200; 0 ve 100 | Uygun | TRANSFER-02 |
| ACTIVE | ACTIVE | Hayır | 100.01 / 100 | 422; bakiye korunur | Uygun | TRANSFER-03 |
| ACTIVE | ACTIVE | Hayır | 0 veya -0.01 | 400 | Uygun | TRANSFER-04/05 |
| FROZEN | ACTIVE | Hayır | 1 / 100 | 409 | Uygun | TRANSFER-06 |
| ACTIVE | FROZEN | Hayır | 1 / 100 | 409 | 200; 99 ve 1 | TRANSFER-07 |
| CLOSED | ACTIVE | Hayır | 1 / 0 | 409 | Uygun | TRANSFER-08 |
| ACTIVE | CLOSED | Hayır | 1 / 100 | 409 | 200; 99 ve 1 | TRANSFER-09 |
| ACTIVE | ACTIVE | Evet | 10 / 100 | 400 | 200 | TRANSFER-SELF |

### 2.4 Durum geçiş tablosu

§4.2'nin 11 satırı ST-01–ST-11 ile çalıştırıldı. ST-04 ve ST-08 bakiyeli hesabı kapatma; ST-05 tekrar dondurma hatalarını gösterir. Diğer sekiz geçiş gereksinime uygundur. Her durum testi işlem sonrası durumu, bakiyeyi ve durum değişikliğinin transaction kaydı üretmemesini kontrol eder.

### Tüm canlı testlerin sonuçları

| Test ID | Gereksinim | Teknik | Senaryo | Sonuç |
|---|---|---|---|---|
| CREATE-INVALID-01 | R-1.1 | EP | Hesap acma: ownerName=None | PASS |
| CREATE-INVALID-02 | R-1.1 | EP | Hesap acma: ownerName='' | PASS |
| CREATE-INVALID-03 | R-1.1 | EP | Hesap acma: ownerName='   ' | PASS |
| CREATE-INVALID-04 | R-1.2 | EP | Hesap acma: accountType=None | PASS |
| CREATE-INVALID-05 | R-1.2 | EP | Hesap acma: accountType='standard' | PASS |
| CREATE-INVALID-06 | R-1.2 | EP | Hesap acma: accountType='GOLD' | PASS |
| CREATE-INVALID-07 | R-1.4 | EP | Hesap acma: initialBalance=-0.01 | FAIL |
| CREATE-VALID-01 | R-1.3, R-1.4, R-1.5, R-1.6, R-1.7 | BVA | Gecerli hesap ve numara/baslangic gecmisi | PASS |
| CREATE-VALID-02 | R-1.3, R-1.4, R-1.5, R-1.6, R-1.7 | BVA | Gecerli hesap ve numara/baslangic gecmisi | PASS |
| CREATE-VALID-03 | R-1.3, R-1.4, R-1.5, R-1.6, R-1.7 | BVA | Gecerli hesap ve numara/baslangic gecmisi | PASS |
| CREATE-VALID-04 | R-1.3, R-1.4, R-1.5, R-1.6, R-1.7 | BVA | Gecerli hesap ve numara/baslangic gecmisi | PASS |
| CREATE-VALID-05 | R-1.3, R-1.4, R-1.5, R-1.6, R-1.7 | BVA | Gecerli hesap ve numara/baslangic gecmisi | PASS |
| CREATE-UNIQUE | R-1.5 | EP | Ardisik hesap numaralari benzersiz | PASS |
| DEPOSIT-STANDARD-01 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | STANDARD yatirma -0.01 | FAIL |
| DEPOSIT-STANDARD-02 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | STANDARD yatirma 0 | FAIL |
| DEPOSIT-STANDARD-03 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | STANDARD yatirma 0.01 | PASS |
| DEPOSIT-STANDARD-04 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | STANDARD yatirma 9999.99 | PASS |
| DEPOSIT-STANDARD-05 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | STANDARD yatirma 10000 | PASS |
| DEPOSIT-STANDARD-06 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | STANDARD yatirma 10000.01 | FAIL |
| DEPOSIT-PREMIUM-01 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | PREMIUM yatirma -0.01 | FAIL |
| DEPOSIT-PREMIUM-02 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | PREMIUM yatirma 0 | FAIL |
| DEPOSIT-PREMIUM-03 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | PREMIUM yatirma 0.01 | PASS |
| DEPOSIT-PREMIUM-04 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | PREMIUM yatirma 49999.99 | PASS |
| DEPOSIT-PREMIUM-05 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | PREMIUM yatirma 50000 | PASS |
| DEPOSIT-PREMIUM-06 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | PREMIUM yatirma 50000.01 | FAIL |
| WITHDRAW-AMOUNT-01 | R-3.2, R-3.4, R-3.6, R-3.7, R-3.8, G-4 | BVA | 100 TL bakiyeden -0.01 cekim | FAIL |
| WITHDRAW-AMOUNT-02 | R-3.2, R-3.4, R-3.6, R-3.7, R-3.8, G-4 | BVA | 100 TL bakiyeden 0 cekim | FAIL |
| WITHDRAW-AMOUNT-03 | R-3.2, R-3.4, R-3.6, R-3.7, R-3.8, G-4 | BVA | 100 TL bakiyeden 0.01 cekim | PASS |
| WITHDRAW-AMOUNT-04 | R-3.2, R-3.4, R-3.6, R-3.7, R-3.8, G-4 | BVA | 100 TL bakiyeden 99.99 cekim | PASS |
| WITHDRAW-AMOUNT-05 | R-3.2, R-3.4, R-3.6, R-3.7, R-3.8, G-4 | BVA | 100 TL bakiyeden 100 cekim | FAIL |
| WITHDRAW-AMOUNT-06 | R-3.2, R-3.4, R-3.6, R-3.7, R-3.8, G-4 | BVA | 100 TL bakiyeden 100.01 cekim | FAIL |
| DAILY-STANDARD-01 | R-3.5, §3 | BVA | STANDARD gunluk limit tek cekim: 4999.99 | PASS |
| DAILY-STANDARD-02 | R-3.5, §3 | BVA | STANDARD gunluk limit tek cekim: 5000 | PASS |
| DAILY-STANDARD-03 | R-3.5, §3 | BVA | STANDARD gunluk limit tek cekim: 5000.01 | PASS |
| DAILY-STANDARD-ACCUMULATED | R-3.5, §3 | BVA | STANDARD gunluk limit cok islemde toplamla denetlenir | PASS |
| DAILY-PREMIUM-01 | R-3.5, §3 | BVA | PREMIUM gunluk limit tek cekim: 19999.99 | PASS |
| DAILY-PREMIUM-02 | R-3.5, §3 | BVA | PREMIUM gunluk limit tek cekim: 20000 | FAIL |
| DAILY-PREMIUM-03 | R-3.5, §3 | BVA | PREMIUM gunluk limit tek cekim: 20000.01 | PASS |
| DAILY-PREMIUM-ACCUMULATED | R-3.5, §3 | BVA | PREMIUM gunluk limit cok islemde toplamla denetlenir | FAIL |
| ST-01 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum gecisi | ACTIVE + freeze, bakiye 0 | PASS |
| ST-02 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum gecisi | ACTIVE + unfreeze, bakiye 0 | PASS |
| ST-03 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum gecisi | ACTIVE + close, bakiye 0 | PASS |
| ST-04 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum gecisi | ACTIVE + close, bakiye 1 | FAIL |
| ST-05 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum gecisi | FROZEN + freeze, bakiye 0 | FAIL |
| ST-06 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum gecisi | FROZEN + unfreeze, bakiye 0 | PASS |
| ST-07 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum gecisi | FROZEN + close, bakiye 0 | PASS |
| ST-08 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum gecisi | FROZEN + close, bakiye 1 | FAIL |
| ST-09 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum gecisi | CLOSED + freeze, bakiye 0 | PASS |
| ST-10 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum gecisi | CLOSED + unfreeze, bakiye 0 | PASS |
| ST-11 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum gecisi | CLOSED + close, bakiye 0 | PASS |
| STATE-FROZEN-deposit | R-2.3, §6, G-4 | Karar tablosu | FROZEN hesapta deposit reddedilir | FAIL |
| STATE-FROZEN-withdraw | R-3.3, §6, G-4 | Karar tablosu | FROZEN hesapta withdraw reddedilir | FAIL |
| STATE-FROZEN-interest | R-8.1, §6, G-4 | Karar tablosu | FROZEN hesapta interest reddedilir | PASS |
| STATE-CLOSED-deposit | R-2.3, §6, G-4 | Karar tablosu | CLOSED hesapta deposit reddedilir | FAIL |
| STATE-CLOSED-withdraw | R-3.3, §6, G-4 | Karar tablosu | CLOSED hesapta withdraw reddedilir | FAIL |
| STATE-CLOSED-interest | R-8.1, §6, G-4 | Karar tablosu | CLOSED hesapta interest reddedilir | PASS |
| TRANSFER-01 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | ACTIVE → ACTIVE, tutar 25, kaynak bakiye 100 | PASS |
| TRANSFER-02 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | ACTIVE → ACTIVE, tutar 100, kaynak bakiye 100 | PASS |
| TRANSFER-03 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | ACTIVE → ACTIVE, tutar 100.01, kaynak bakiye 100 | PASS |
| TRANSFER-04 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | ACTIVE → ACTIVE, tutar 0, kaynak bakiye 100 | PASS |
| TRANSFER-05 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | ACTIVE → ACTIVE, tutar -0.01, kaynak bakiye 100 | PASS |
| TRANSFER-06 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | FROZEN → ACTIVE, tutar 1, kaynak bakiye 100 | PASS |
| TRANSFER-07 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | ACTIVE → FROZEN, tutar 1, kaynak bakiye 100 | FAIL |
| TRANSFER-08 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | CLOSED → ACTIVE, tutar 1, kaynak bakiye 0 | PASS |
| TRANSFER-09 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | ACTIVE → CLOSED, tutar 1, kaynak bakiye 100 | FAIL |
| TRANSFER-SELF | R-4.4, G-4 | Karar tablosu | Ayni hesaba transfer reddedilir | FAIL |
| TRANSFER-LIMIT | R-4.8, §3 | EP | Transfer cekim limitine dahil edilmez | PASS |
| INTEREST-01 | R-8.2, R-8.3, R-8.4, R-8.5 | BVA | STANDARD 1000 TL aylik faiz 2.5 | FAIL |
| INTEREST-02 | R-8.2, R-8.3, R-8.4, R-8.5 | BVA | PREMIUM 1000 TL aylik faiz 4.17 | FAIL |
| INTEREST-03 | R-8.2, R-8.3, R-8.4, R-8.5 | BVA | STANDARD 12000 TL aylik faiz 30 | PASS |
| INTEREST-04 | R-8.2, R-8.3, R-8.4, R-8.5 | BVA | PREMIUM 2500.5 TL aylik faiz 10.42 | FAIL |
| INTEREST-05 | R-8.2, R-8.3, R-8.4, R-8.5 | BVA | STANDARD 0 TL aylik faiz 0 | PASS |
| INTEREST-06 | R-8.2, R-8.3, R-8.4, R-8.5 | BVA | STANDARD 2 TL aylik faiz 0.01 | FAIL |
| HISTORY-ORDER | R-9.2, R-9.3 | EP | Gecmiste basarili/basarisiz tum kayitlar, en yeni once | FAIL |
| HISTORY-ACTIVE | R-9.4 | EP | ACTIVE hesapta bos gecmis sorgulanir | PASS |
| HISTORY-FROZEN | R-9.4 | EP | FROZEN hesapta bos gecmis sorgulanir | PASS |
| HISTORY-CLOSED | R-9.4 | EP | CLOSED hesapta bos gecmis sorgulanir | PASS |
| MISSING-01 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap: /api/accounts/0000000000 | FAIL |
| MISSING-02 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap: /api/accounts/0000000000/transactions | PASS |
| MISSING-03 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap: /api/transactions/0000000000 | PASS |
| MISSING-04 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap: /api/accounts/0000000000/deposit | PASS |
| MISSING-05 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap: /api/accounts/0000000000/withdraw | PASS |
| MISSING-06 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap: /api/accounts/0000000000/freeze | PASS |
| MISSING-07 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap: /api/accounts/0000000000/unfreeze | PASS |
| MISSING-08 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap: /api/accounts/0000000000/close | PASS |
| MISSING-09 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap: /api/accounts/0000000000/interest | PASS |
| MISSING-TRANSFER | R-4.2, G-5 | API | Olmayan transfer hedefi bakiyeyi degistirmez | PASS |
| API-MALFORMED | §7 | API | Bozuk JSON reddedilir | PASS |
| API-MISSING-AMOUNT | §7, G-4 | API | Eksik amount alani | PASS |

Tam beklenen/gerçekleşen değerler ve HTTP gövdeleri: [sonuclar.json](canli/sonuclar.json). Java karşılıkları [LiveAccountAcceptanceTest](../canli-java/src/test/java/tr/edu/sakarya/bil002/integration/LiveAccountAcceptanceTest.java) içinde; keşif vakalarının tamamı [live_acceptance.py](../canli/live_acceptance.py) dosyasındadır. Bu 89 vaka canlı HTTP kara kutu kabul testleridir. Yerel 45 servis testi ve MockMvc testleri ayrıca çalıştırılmıştır.

### Yerel kara kutu Test ID / metot eşleşmesi

| Test ID | Kural | Teknik | Metot | Sonuç |
|---|---|---|---|---|
| EP-01 | R-2.5 | EP | `AccountServiceBlackBoxTest.deposit_gecerliMiktar_basarili` | Geçti |
| EP-02 | R-2.2 | EP | `AccountServiceBlackBoxTest.deposit_sifirMiktar_reddedilmeli` | Kırmızı: H-02 |
| EP-03 | R-2.2, G-4 | EP | `AccountServiceBlackBoxTest.deposit_negatifMiktar_reddedilmeli` | Geçti |
| EP-04 | R-2.3 | EP | `AccountServiceBlackBoxTest.deposit_dondurulmusHesap_reddedilmeli` | Geçti |
| EP-05 | R-2.3 | EP | `AccountServiceBlackBoxTest.deposit_kapaliHesap_reddedilmeli` | Geçti |
| BVA-01 | R-2.2 | BVA | `AccountServiceBlackBoxTest.deposit_sifirTL_sinirDegeri` | Kırmızı: H-02 |
| BVA-02 | R-2.2, R-2.5 | BVA | `AccountServiceBlackBoxTest.deposit_birKurus_minimumGecerli` | Geçti |
| BVA-03 | R-2.4, §3 | BVA | `AccountServiceBlackBoxTest.deposit_standartMaksimum_10000TL` | Geçti |
| BVA-04 | R-2.4, §3 | BVA | `AccountServiceBlackBoxTest.deposit_standartMaksimumuAsan_10001TL` | Geçti |
| BVA-05 | R-3.4 | BVA | `AccountServiceBlackBoxTest.withdraw_tamBakiye_cekilebilmeli` | Kırmızı: H-04 |
| BVA-06 | R-3.4, G-4 | BVA | `AccountServiceBlackBoxTest.withdraw_bakiyedenFazla_reddedilmeli` | Geçti |
| ST-01 | §4.2, R-5.2 | Durum gecisi | `AccountServiceBlackBoxTest.hesap_aktiftenDonduruldu` | Geçti |
| ST-06 | §4.2, R-6.2 | Durum gecisi | `AccountServiceBlackBoxTest.hesap_donduruldutanAktife` | Geçti |
| ST-03 | §4.2, R-7.3 | Durum gecisi | `AccountServiceBlackBoxTest.hesap_aktiftenKapali` | Geçti |
| ST-10 | §4.2, R-7.4 | Durum gecisi | `AccountServiceBlackBoxTest.hesap_kapaliHesapYenidenAcilamaz` | Geçti |
| ST-07 | §4.2 | Durum gecisi | `AccountServiceBlackBoxTest.hesap_dondurulmusHesapKapatma_bakiyeSifirsa` | Geçti |
| DT-01 | R-4.6, G-5 | Karar tablosu | `AccountServiceBlackBoxTest.transfer_ikisiDeAktif_basarili` | Geçti |
| DT-02 | R-4.3, G-4 | Karar tablosu | `AccountServiceBlackBoxTest.transfer_kaynakDondurulmus_reddedilmeli` | Geçti |
| DT-03 | R-4.3 | Karar tablosu | `AccountServiceBlackBoxTest.transfer_hedefDondurulmus_reddedilmeli` | Kırmızı: H-09 |
| DT-04 | R-4.4 | Karar tablosu | `AccountServiceBlackBoxTest.transfer_ayniHesap_reddedilmeli` | Kırmızı: H-10 |
| CREATE-NAME-1 | R-1.1 | EP | `AccountServiceBlackBoxTest.create_invalidOwner1` | Geçti |
| CREATE-NAME-2 | R-1.1 | EP | `AccountServiceBlackBoxTest.create_invalidOwner2` | Geçti |
| CREATE-NAME-3 | R-1.1 | EP | `AccountServiceBlackBoxTest.create_invalidOwner3` | Geçti |
| CREATE-TYPE-1 | R-1.2 | EP | `AccountServiceBlackBoxTest.create_invalidType1` | Geçti |
| CREATE-TYPE-2 | R-1.2 | EP | `AccountServiceBlackBoxTest.create_invalidType2` | Geçti |
| CREATE-TYPE-3 | R-1.2 | EP | `AccountServiceBlackBoxTest.create_invalidType3` | Geçti |
| CREATE-NULL | R-1.3, R-1.6, R-1.7 | EP | `AccountServiceBlackBoxTest.create_nullBalance` | Geçti |
| CREATE-NEG | R-1.4 | BVA | `AccountServiceBlackBoxTest.create_negativeBalanceRejected` | Kırmızı: H-01 |
| CREATE-UNIQUE | R-1.5 | EP | `AccountServiceBlackBoxTest.create_uniqueNumber` | Geçti |
| BVA-PREMIUM-MAX | R-2.4, §3 | BVA | `AccountServiceBlackBoxTest.deposit_premiumMaximum` | Geçti |
| BVA-PREMIUM-OVER | R-2.4, §3 | BVA | `AccountServiceBlackBoxTest.deposit_premiumOverMaximum` | Geçti |
| BVA-WITHDRAW-ZERO | R-3.2 | BVA | `AccountServiceBlackBoxTest.withdraw_zero` | Geçti |
| BVA-WITHDRAW-CENT | R-3.6 | BVA | `AccountServiceBlackBoxTest.withdraw_oneCent` | Geçti |
| ST-02 | §4.2 | Durum gecisi | `AccountServiceBlackBoxTest.state_activeCannotUnfreeze` | Geçti |
| ST-04 | §4.2, R-7.2 | Durum gecisi | `AccountServiceBlackBoxTest.state_fundedActiveCannotClose` | Kırmızı: H-06 |
| ST-05 | §4.2, R-5.1 | Durum gecisi | `AccountServiceBlackBoxTest.state_frozenCannotFreezeAgain` | Kırmızı: H-07 |
| ST-08 | §4.2, R-7.2 | Durum gecisi | `AccountServiceBlackBoxTest.state_fundedFrozenCannotClose` | Kırmızı: H-06 |
| ST-09 | §4.2 | Durum gecisi | `AccountServiceBlackBoxTest.state_closedCannotFreeze` | Geçti |
| ST-11 | §4.2 | Durum gecisi | `AccountServiceBlackBoxTest.state_closedCannotClose` | Geçti |
| DT-05 | R-4.5 | BVA | `AccountServiceBlackBoxTest.transfer_exactBalance` | Geçti |
| DT-06 | R-4.5, G-4 | Karar tablosu | `AccountServiceBlackBoxTest.transfer_insufficientBalance` | Geçti |
| DT-07 | R-4.3 | Karar tablosu | `AccountServiceBlackBoxTest.transfer_closedTarget` | Kırmızı: H-09 |
| DT-08 | R-4.8 | Karar tablosu | `AccountServiceBlackBoxTest.transfer_separateFromWithdrawalLimit` | Geçti |
| EP-FAILED | R-2.7, §6 | EP | `AccountServiceBlackBoxTest.history_failedDeposit` | Kırmızı: H-03 |
| EP-FROZEN-WITHDRAW | R-3.3, G-4 | EP | `AccountServiceBlackBoxTest.withdraw_frozenRejected` | Kırmızı: H-08 |

## 3. Beyaz kutu test sonuçları

JaCoCo 0.8.12, normal ve hata gruplarının gerçek yürütme verisi birleştirilip `mvn jacoco:report` ile üretildi. Service paketinde **dal kapsamı %100**, satır kapsamı **%100**, instruction kapsamı **%100**. Ödevdeki ≥%80 dal hedefi karşılandı. JaCoCo doğrudan statement sayacı sunmadığından satır ve instruction ölçümleri ayrı verildi.

| Sınıf | Dal kapsama | Satır kapsama | Instruction kapsama |
|---|---:|---:|---:|
| TransactionService | 8/8 (%100) | 22/22 (%100) | 120/120 (%100) |
| AccountService | 48/48 (%100) | 107/107 (%100) | 556/556 (%100) |


AccountService için 48, TransactionService için 8 dalın tamamı kapsandı. Null ve geçersiz girdiler, hesap türü koşulları, durumlar, bakiye/limit karşılaştırmaları ve TDD özeti filtreleri test edildi. TransactionService'in FAILED/TRANSFER ayrımları veri fixture'larıyla; geçmiş sıralaması aynı timestamp'te ID sırası ile kontrol edildi. Günlük limitin önceki günü dışlamaması H-14 olarak raporlandı. Kapsanmayan servis dalı yoktur. %100 kapsam mantıksal doğruluğu garanti etmez; mevcut hataları yakalayan kırmızı testler korunmuştur.

| Kaynak / satır | Koşul | Kapsanan dal | İlgili test grubu |
|---|---|---:|---|
| AccountService.java:46 | `if (ownerName == null || ownerName.isBlank()) {` | 4/4 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:49 | `if (!STANDARD.equals(accountType) && !PREMIUM.equals(accountType)) {` | 4/4 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:52 | `double balance = initialBalance != null ? initialBalance : 0.0;` | 2/2 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:79 | `if (amount == null || amount < 0) {` | 4/4 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:95 | `if (amount == null || amount <= 0) {` | 4/4 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:110 | `if (amount == null || amount <= 0) {` | 4/4 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:117 | `if (source.getBalance() < amount) {` | 2/2 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:135 | `if (account.getStatus() == AccountStatus.CLOSED) {` | 2/2 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:146 | `if (account.getStatus() != AccountStatus.FROZEN) {` | 2/2 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:157 | `if (account.getStatus() == AccountStatus.CLOSED) {` | 2/2 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:170 | `int annualRate = PREMIUM.equals(account.getAccountType()) ? 5 : 3;` | 2/2 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:187 | `if (account.getStatus() != AccountStatus.ACTIVE) {` | 2/2 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:194 | `if (source.getStatus() != AccountStatus.ACTIVE) {` | 2/2 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:200 | `if (amount >= account.getBalance()) {` | 2/2 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:206 | `double limit = PREMIUM.equals(account.getAccountType()) ? PREMIUM_MAX_DEPOSIT : STANDARD_MAX_DEPOSIT;` | 2/2 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:207 | `if (amount > limit) {` | 2/2 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:215 | `if (PREMIUM.equals(account.getAccountType())) {` | 2/2 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:216 | `if (total >= PREMIUM_DAILY_WITHDRAWAL_LIMIT) {` | 2/2 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| AccountService.java:220 | `} else if (total > STANDARD_DAILY_WITHDRAWAL_LIMIT) {` | 2/2 | AccountServiceBlackBoxTest + AccountServiceWhiteBoxTest |
| TransactionService.java:47 | `.filter(t -> t.getStatus() == TransactionStatus.SUCCESS && t.getType() == TransactionType.DEPOSIT)` | 4/4 | AccountSummaryTddTest (SUCCESS, FAILED, DEPOSIT/WITHDRAWAL/TRANSFER) |
| TransactionService.java:50 | `.filter(t -> t.getStatus() == TransactionStatus.SUCCESS && t.getType() == TransactionType.WITHDRAWAL)` | 4/4 | AccountSummaryTddTest (SUCCESS, FAILED, DEPOSIT/WITHDRAWAL/TRANSFER) |


[CSV](kapsama/jacoco.csv), [XML](kapsama/jacoco.xml), [tam HTML](kapsama/html/index.html).

![JaCoCo service kapsamı](img/jacoco-service.png)

## 4. TDD uygulaması

Yeni özellik: `GET /api/accounts/{no}/summary`. Sözleşme: `accountNumber`, yalnızca SUCCESS DEPOSIT/WITHDRAWAL tutarlarından `totalDeposited`/`totalWithdrawn` ve SUCCESS+FAILED dahil `transactionCount`. İlk bakiye, transfer ve faiz toplam yatırılan/çekilene katılmaz. Olmayan hesap 404 alır. Bu yeni sözleşme eski gereksinimleri değiştirmez.

| Aşama | Commit | Gerçek sonuç |
|---|---|---|
| Red | `050846f5923349ec2e9c3db392e4acfa6a145042` | 3 test; 2 başarısız: mevcut olmayan endpoint 200 yerine 404 döndü |
| Green | `2eb03145ad2c17de34510bd70e00709db4720551` | Yeni DTO ve controller ile 3/3 başarılı |
| Refactor | `02362e6faa6636aaf4e8e31097c87fff4f48f953` | Hesaplama TransactionService.getSummary içine taşındı; FAILED fixture testi eklenerek 4/4 başarılı |

Red çıktısı:

```text
AccountSummaryTddTest.summary_newAccountHasZeroTransactionTotals:
Status expected:<200> but was:<404>
AccountSummaryTddTest.summary_totalsExcludeInitialBalanceAndTransfers:
Status expected:<200> but was:<404>
Tests run: 3, Failures: 2, Errors: 0, Skipped: 0
```

[Red log](tdd/red.log), [green log](tdd/green.log), [refactor log](tdd/refactor.log); karşılık gelen XML'ler aynı klasördedir. Eski AccountService ve mevcut TransactionService metotlarının gövdeleri değiştirilmedi; TransactionService'e yalnız yeni özet metodu ve DTO import'u eklendi. Mevcut kasıtlı hatalar düzeltilmedi.

## 5. BDD senaryoları

`src/test/resources/features/` altında örnek dışında beş feature dosyası, 14 senaryo tanımı ve Examples sonrası 17 senaryo vardır. Yerelde Spring servislerini kullanan adım tanımları `tr.edu.sakarya.bil002.bdd.BankSteps` içindedir; internet veya canlı token gerektirmez. Şablonun iki örnek senaryosu ayrıca çalışır ve asgari beş dosyaya dahil edilmez.

| Feature | Senaryo tanımı | Examples sonrası | Yeşil | @hata ile kırmızı |
|---|---:|---:|---:|---:|
| para_yatirma.feature | 3 | 4 | 2 | 2 |
| para_cekme.feature | 2 | 3 | 2 | 1 |
| transfer.feature | 3 | 3 | 1 | 2 |
| hesap_durumu.feature | 4 | 4 | 2 | 2 |
| faiz.feature | 2 | 3 | 1 | 2 |
| Toplam (örnek hariç) | 14 | 17 | 8 | 9 |

Etiketler yalnızca ilgili senaryo/Outline üzerindedir. İş dili kullanılır; servis ve HTTP ayrıntıları adım sınıfında tutulur. Ortak adımlar tek kez tanımlanır. [Yerel yeşil HTML](yerel/bdd-gecen.html), [yerel hata HTML](yerel/bdd-hata.html). Ayrıca aynı senaryo tasarımının HTTP üzerinden canlı koşusu `canli-java` alt modülünde saklanmıştır; ana CI bu modülü kendiliğinden çalıştırmaz.

## 6. Entegrasyon ve API testleri

MockMvc, gerçek Spring servisleri ve H2 ile AccountControllerIntegrationTest içinde HTTP durum kodları, JSON tipi/alanları ve hata gövdeleri doğrulandı. 36 çalıştırılmış MockMvc vakası vardır: 29 normal vaka geçti, 7 hata etiketi mevcut kusurları yakaladı. TDD endpoint'i için dört ek sözleşme testi geçti. Listeleme endpoint'inde belgelenmiş hatalı girdi olmadığı için yapay bir hata beklentisi üretilmedi.

| Endpoint | Başarılı doğrulama | Hatalı doğrulama |
|---|---|---|
| POST /api/accounts | 201, hesap alanları | Boş ad/bozuk JSON 400; negatif bakiye H-01 |
| GET /api/accounts | 200, JSON dizi | Belgelenmiş hata girdisi yok |
| GET /api/accounts/{no} | 200, bakiye | Olmayan hesap 404 beklenir; H-12 |
| POST /api/accounts/{no}/deposit | 200, artan bakiye | Eksik alan 400, limit 422, durum 409, olmayan hesap 404; sıfır tutar H-02 |
| POST /api/accounts/{no}/withdraw | 200, azalan bakiye | Sıfır 400, fazla tutar 422, olmayan hesap 404; tam bakiye H-04 |
| POST /api/accounts/{no}/freeze | 200, FROZEN | Olmayan hesap 404; tekrar dondurma H-07 |
| POST /api/accounts/{no}/unfreeze | 200, ACTIVE | ACTIVE hesapta 409, olmayan hesap 404 |
| POST /api/accounts/{no}/close | 200, CLOSED | Olmayan hesap 404; bakiyeli kapatma H-06 |
| POST /api/accounts/{no}/interest | 200, 12000→12030 | FROZEN 409, olmayan hesap 404 |
| GET /api/accounts/{no}/transactions | 200, SUCCESS DEPOSIT ve balanceAfter | Olmayan hesap 404 |
| POST /api/transactions/transfer | 200, kaynak/hedef/tutar | Eksik alan 400, olmayan hedef 404; aynı hesap H-10 |
| GET /api/transactions/{no} | 200, işlem dizisi | Olmayan hesap 404 |
| GET /api/accounts/{no}/summary | 200, üç özet alanı | Olmayan hesap 404 |

Toplam yerel koşu: **83 normal test geçti**, **33 hata testi gereksinim ihlalini yakaladı**; Errors=0, Skipped=0. Sınıf bazında kayıtlar [yerel sonuçlarda](yerel/) ve komut loglarında saklanır. `@hata` testlerinde beklenen davranış uygulamanın yanlış sonucuna uyarlanmadı.

Canlı Java HTTP alt modülünde 42 JUnit ve 17 Cucumber senaryosu ayrıca çalıştırıldı: 33 normal test geçti, 26 hata testi kırmızı kaldı. Bu modül canlı API kabulü içindir; MockMvc sonuçlarından ayrı raporlandı. [Kaynak](../canli-java/), [yeşil log](canli/mvn-gecen.log), [hata log](canli/mvn-hata.log).

Postman: 32 ana istek, kurulum/ek sorgular dahil 58 HTTP çağrısı. Newman ile 101 assertion'ın 87'si geçti, 14'ü uygulama uyumsuzluğunu gösterdi; taşıma hatası yoktur. Koleksiyon her bağımsız vakada yeni hesap açar ve hesap numarasını değişkenle taşır. [Koleksiyon](postman/bankaccount.postman_collection.json), [gerçek sonuç](canli/postman-sonuclar.json).

## 7. Performans testi sonuçları

Apache JMeter 5.6.3 / Java 17 ile öğrenciye ait canlı serviste çalıştırıldı. Önce 2 kullanıcı / 3 saniyelik doğrulama yapıldı: 7 başarılı yatırma, beklenen/gerçekleşen 7 TL. Sonra 50 kullanıcı / 60 saniyelik asıl koşu yapıldı; CSV'de aynı anda 50 aktif kullanıcı gözlendi. Başlangıç rampası 5 saniye, her sampler öncesi 100 ms bekleme vardır. Başlangıç hesabı ve son kontrol ölçümleri yük istatistiklerinden ayrıdır.

| Yük senaryosu | Kullanıcı | Süre | İstek | Ort. ms | p90 ms | İstek/sn | HTTP/örnekleme hata % |
|---|---:|---:|---:|---:|---:|---:|---:|
| Yatırma + bakiye sorgu | 50 | 60 sn | 12166 | 128.933 | 137 | 202.605 | 0 |
| Yatırma | 50 | 60 sn içinde | 6094 | 130.697 | 138 | 101.485 | 0 |
| Bakiye sorgu | 50 | 60 sn içinde | 6072 | 127.162 | 135 | 101.833 | 0 |

Yükün son saniyesinde bazı thread'ler yatırmadan sonra durduğu için yatırma ve sorgu sayıları farklı olabilir. Beklenen bakiye, sorgu veya döngü sayısından değil, başarıyla dönen **her yatırmanın atomik sayacından** hesaplanır. p90, sıralı yanıt sürelerinde `ceil(0.90*N)` sırasındaki değer; throughput ilk örnek başlangıcı ile son örnek bitişi arasındaki süreyle hesaplanır. Bunlar ağ dahil istemci ölçümleridir. Sunucu CPU/metrikleri olmadığı için darboğazın yeri kesin olarak söylenemez; asıl sorun doğrulanan veri tutarsızlığıdır.

**Kritik sonuç:** 6094 adet 1 TL yatırma HTTP 200 döndü. Beklenen 6094 TL, son bakiye 4775 TL; fark **-1319 TL**. Bağımsız API sorgusunda işlem geçmişinde 6094 SUCCESS DEPOSIT ve toplam 6094 TL bulundu; bakiye yine 4775 TL idi. Bu tekil yük çalışmasında eşzamanlılık altında R-2.5 ihlali kanıtlandı. Bu ölçüm tek başına sunucu içindeki yarışın tam nedenini izole etmez.

Yük isteklerinin HTTP hata oranı %0'dır. Son bakiye assertion'ı başarısızdır; kurulum ve son kontrol dahil 12168 örnekte bir doğrulama hatası vardır (**%0.008218**). Bu iki oran farklı şeyleri ölçer. JMeter işlem çıkış kodunun 0 olması iş doğruluğunu kanıtlamaz; CSV `success=false` ve son assertion mesajı esas alındı.

![Saniyelik performans ölçümleri](img/performans-grafik.png)

![Beklenen ve gerçek bakiye](img/bakiye-tutarsizligi.png)

- [JMeter planı](../performans/bankaccount-yuk-testi.jmx)
- [CSV](../performans/sonuclar/canli-50-kullanici/results.csv), [HTML dashboard](../performans/sonuclar/canli-50-kullanici/html/index.html)
- [Ölçüm özeti](../performans/sonuclar/canli-50-kullanici/summary.json), [işlem geçmişiyle doğrulama](../performans/sonuclar/canli-50-kullanici/independent-confirmation.json)

## 8. CI/CD pipeline

Hocanın `.github/workflows/ci.yml` dosyasında Git değişikliği yoktur; adım silinmedi veya kapatılmadı. Yerelde Checkstyle, derleme, `mvn test -DexcludedGroups=hata`, `mvn test -Dgroups=hata` ve JaCoCo rapor adımları çalıştırıldı. Normal grup 83/83 başarılı; hata grubu 33/33 kırmızıdır. Hata grubunun çıkış kodu 1 olması PDF'teki yönteme uygundur.

Selenium reposunda ayrı headless Chrome iş akışı vardır. GitHub'a yayım henüz yapılmadığından uzaktaki Actions çalışması, durum rozeti ve Summary ekran görüntüsü henüz yoktur. [Yerel log](yerel/mvn-gecen.log) bir GitHub Actions sonucu olarak sunulmaz. Yayım sonrası iki son commit'in CI sonuçları kontrol edilip ekran görüntüleri eklenecek.

## 9. Bulunan hatalar

| Hata | Açıklama | Gereksinim | Etki |
|---|---|---|---|
| H-01 | Negatif başlangıç bakiyesi kabul ediliyor | R-1.4 | Yüksek |
| H-02 | Sıfır TL yatırma kabul ediliyor | R-2.2 | Orta |
| H-03 | Reddedilen yatırma/çekme için FAILED kayıt oluşmuyor | R-2.7, R-3.8, §6 | Düşük |
| H-04 | Bakiyenin tamamı çekilemiyor | R-3.4 | Orta |
| H-05 | PREMIUM tam günlük limit reddediliyor | R-3.5, §3 | Orta |
| H-06 | Bakiyesi olan hesap kapatılabiliyor | R-7.2, §4.2 | Yüksek |
| H-07 | FROZEN hesabı tekrar dondurma başarılı dönüyor | R-5.1, §4.2 | Orta |
| H-08 | Para çekmede hesap durumu kuralı uygulanmıyor | R-3.3, G-4, §7 | Yüksek |
| H-09 | FROZEN/CLOSED hedefe transfer yapılabiliyor | R-4.3, G-4 | Yüksek |
| H-10 | Aynı hesaba transfer kabul ediliyor | R-4.4 | Orta |
| H-11 | Faizde kuruş kısmı kayboluyor | R-8.2, R-8.3, R-8.4 | Kritik |
| H-12 | Olmayan hesap sorgusu 200 ve boş gövde dönüyor | R-10.2, G-3, §7 | Orta |
| H-13 | Eşzamanlı başarılı yatırmalarda bakiye eksiliyor | R-2.5 | Kritik |
| H-14 | Önceki günler günlük çekim limitine katılıyor | R-3.5, G-6 | Yüksek |

### H-01 — Negatif başlangıç bakiyesi kabul ediliyor

- **Gereksinim:** R-1.4
- **Etki:** Yüksek
- **Yeniden üretme:** ownerName ve accountType geçerli, initialBalance=-0.01 olan hesap aç.
- **Beklenen:** 400 ve hesabın oluşmaması
- **Gerçekleşen:** 201; ACTIVE hesap, bakiye -0.01
- **Yakalayan test:** `LiveAccountAcceptanceTest.h01_negativeInitialBalanceRejected`
- **Teknik ve kanıt:** EP; kabul testi `CREATE-INVALID-07`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-02 — Sıfır TL yatırma kabul ediliyor

- **Gereksinim:** R-2.2
- **Etki:** Orta
- **Yeniden üretme:** 100 TL bakiyeli aktif hesap aç; 0 TL yatır.
- **Beklenen:** 400; işlem reddedilir
- **Gerçekleşen:** 200; SUCCESS DEPOSIT kaydı
- **Yakalayan test:** `LiveAccountAcceptanceTest.h02_zeroDepositRejected`
- **Teknik ve kanıt:** BVA; kabul testi `DEPOSIT-STANDARD-02`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-03 — Reddedilen yatırma/çekme için FAILED kayıt oluşmuyor

- **Gereksinim:** R-2.7, R-3.8, §6
- **Etki:** Düşük
- **Yeniden üretme:** 100 TL hesap aç; -0.01 TL yatırmayı dene; işlem geçmişini sorgula. Çekme ve limit ihlallerinde de gözlendi.
- **Beklenen:** 400 ve DEPOSIT/FAILED kaydı, balanceAfter=100
- **Gerçekleşen:** 400 fakat geçmiş []
- **Yakalayan test:** `LiveAccountAcceptanceTest.h03_rejectedDepositRecordedAsFailed, h03_failedWithdrawalRecorded`
- **Teknik ve kanıt:** BVA; kabul testi `DEPOSIT-STANDARD-01`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-04 — Bakiyenin tamamı çekilemiyor

- **Gereksinim:** R-3.4
- **Etki:** Orta
- **Yeniden üretme:** 100 TL bakiyeli aktif hesap aç; 100 TL çek.
- **Beklenen:** 200; bakiye 0
- **Gerçekleşen:** 422; bakiye 100
- **Yakalayan test:** `LiveAccountAcceptanceTest.h04_exactBalanceCanBeWithdrawn`
- **Teknik ve kanıt:** BVA; kabul testi `WITHDRAW-AMOUNT-05`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-05 — PREMIUM tam günlük limit reddediliyor

- **Gereksinim:** R-3.5, §3
- **Etki:** Orta
- **Yeniden üretme:** 100000 TL bakiyeli PREMIUM hesap aç; aynı gün ilk işlem olarak 20000 TL çek.
- **Beklenen:** 200; bakiye 80000
- **Gerçekleşen:** 422; bakiye 100000
- **Yakalayan test:** `LiveAccountAcceptanceTest.h05_premiumDailyLimitInclusive`
- **Teknik ve kanıt:** BVA; kabul testi `DAILY-PREMIUM-02`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-06 — Bakiyesi olan hesap kapatılabiliyor

- **Gereksinim:** R-7.2, §4.2
- **Etki:** Yüksek
- **Yeniden üretme:** 1 TL bakiyeli ACTIVE hesap aç; close isteği gönder. FROZEN hesap için de tekrarlandı.
- **Beklenen:** 409; hesap durumu korunur
- **Gerçekleşen:** 200; hesap CLOSED, bakiye 1
- **Yakalayan test:** `LiveAccountAcceptanceTest.h06_fundedAccountCannotClose`
- **Teknik ve kanıt:** Durum gecisi; kabul testi `ST-04`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-07 — FROZEN hesabı tekrar dondurma başarılı dönüyor

- **Gereksinim:** R-5.1, §4.2
- **Etki:** Orta
- **Yeniden üretme:** Sıfır bakiyeli aktif hesap aç; freeze gönder; tekrar freeze gönder.
- **Beklenen:** İkinci işlem 409
- **Gerçekleşen:** İkinci işlem 200
- **Yakalayan test:** `LiveAccountAcceptanceTest.h07_alreadyFrozenCannotFreezeAgain`
- **Teknik ve kanıt:** Durum gecisi; kabul testi `ST-05`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-08 — Para çekmede hesap durumu kuralı uygulanmıyor

- **Gereksinim:** R-3.3, G-4, §7
- **Etki:** Yüksek
- **Yeniden üretme:** 100 TL hesap aç; dondur; 1 TL çek. Ayrıca sıfır bakiyeli CLOSED hesapta 1 TL çekmeyi dene.
- **Beklenen:** 409; FROZEN bakiye 100 kalır; CLOSED işlem de 409
- **Gerçekleşen:** FROZEN işlem 200 ve bakiye 99; CLOSED işlem 409 yerine 422
- **Yakalayan test:** `LiveAccountAcceptanceTest.h08_frozenWithdrawalRejected, h08_closedWithdrawalReturnsConflict`
- **Teknik ve kanıt:** Karar tablosu; kabul testi `STATE-FROZEN-withdraw`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-09 — FROZEN/CLOSED hedefe transfer yapılabiliyor

- **Gereksinim:** R-4.3, G-4
- **Etki:** Yüksek
- **Yeniden üretme:** Kaynak ACTIVE 100 TL, hedef FROZEN 0 TL oluştur; 1 TL transfer et. CLOSED hedefle de gözlendi.
- **Beklenen:** 409; bakiyeler 100 ve 0
- **Gerçekleşen:** 200; bakiyeler 99 ve 1
- **Yakalayan test:** `LiveAccountAcceptanceTest.h09_frozenTargetRejected, h09_closedTargetRejected`
- **Teknik ve kanıt:** Karar tablosu; kabul testi `TRANSFER-07`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-10 — Aynı hesaba transfer kabul ediliyor

- **Gereksinim:** R-4.4
- **Etki:** Orta
- **Yeniden üretme:** 100 TL hesap aç; fromAccount ve toAccount aynı olacak biçimde 10 TL transfer et.
- **Beklenen:** 400; transfer reddedilir
- **Gerçekleşen:** 200; Transfer başarılı mesajı
- **Yakalayan test:** `LiveAccountAcceptanceTest.h10_selfTransferRejected`
- **Teknik ve kanıt:** Karar tablosu; kabul testi `TRANSFER-SELF`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-11 — Faizde kuruş kısmı kayboluyor

- **Gereksinim:** R-8.2, R-8.3, R-8.4
- **Etki:** Kritik
- **Yeniden üretme:** 1000 TL STANDARD hesapta faiz uygula; PREMIUM 1000 TL ve STANDARD 2 TL ile de dene.
- **Beklenen:** STANDARD yeni bakiye 1002.50; PREMIUM 1004.17; yarım kuruş 2.01
- **Gerçekleşen:** Sırasıyla 1002.00, 1004.00 ve 2.00
- **Yakalayan test:** `LiveAccountAcceptanceTest.h11_standardInterestIncludesCents, h11_premiumInterestRoundedHalfUp, h11_halfCentRoundsUp`
- **Teknik ve kanıt:** BVA; kabul testi `INTEREST-01`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-12 — Olmayan hesap sorgusu 200 ve boş gövde dönüyor

- **Gereksinim:** R-10.2, G-3, §7
- **Etki:** Orta
- **Yeniden üretme:** GET /api/accounts/0000000000 gönder. Bu numara geçerli hesap formatında değildir ve mevcut değildir.
- **Beklenen:** 404 ve JSON hata gövdesi
- **Gerçekleşen:** 200; boş gövde, JSON içerik tipi yok
- **Yakalayan test:** `LiveAccountAcceptanceTest.h12_missingAccountReturns404`
- **Teknik ve kanıt:** API; kabul testi `MISSING-01`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-13 — Eşzamanlı başarılı yatırmalarda bakiye eksiliyor

- **Gereksinim:** R-2.5
- **Etki:** Kritik
- **Yeniden üretme:** Yeni sıfır bakiyeli ortak hesap aç; JMeter planını 50 kullanıcı/60 sn çalıştır; başarılı yatırmaları ve son bakiyeyi karşılaştır.
- **Beklenen:** 6094 başarılı × 1 TL = 6094 TL
- **Gerçekleşen:** 4775 TL; 1319 TL eksik; geçmişte 6094 SUCCESS DEPOSIT kaydı
- **Yakalayan test:** `JMeter: Beklenen ve gercek bakiye assertion`
- **Teknik ve kanıt:** JMeter performans/eşzamanlılık; [CSV](../performans/sonuclar/canli-50-kullanici/results.csv), [ölçüm özeti](../performans/sonuclar/canli-50-kullanici/summary.json), [bağımsız geçmiş doğrulaması](../performans/sonuclar/canli-50-kullanici/independent-confirmation.json).



### H-14 — Günlük çekim limiti önceki günleri de topluyor

- **Gereksinim:** R-3.5, G-6, §3.
- **Etki:** Yüksek; yeni günün çekimi haksız yere engellenir.
- **Yeniden üretme:** Yeni STANDARD 10000 TL hesap oluştur. TransactionRepository ile bu hesaba dünün tarihini taşıyan SUCCESS/WITHDRAWAL 5000 TL kaydı ekle. Günlük toplamı sorgula veya bugün 1 TL çek.
- **Beklenen:** Bugünkü toplam 0; bugünkü 1 TL çekim başarılı ve bakiye 9999 TL.
- **Gerçekleşen:** Toplam 5000; bugünkü çekim LimitExceededException üretir.
- **Yakalayan test:** AccountServiceWhiteBoxTest.previousDayWithdrawalsDoNotUseTodaysLimit ve previousDayDoesNotBlockNewWithdrawal.
- **Teknik:** Beyaz kutu, zaman kontrollü veri fixture'ı. Canlı API geçmişe tarihli kayıt oluşturmadığı için bu bulgu yerelde kanıtlandı.
- **Kanıt:** [Hata grubunun XML'i](yerel/hata/TEST-tr.edu.sakarya.bil002.whitebox.AccountServiceWhiteBoxTest.xml).

## 10. Sonuç ve değerlendirme

Denklik sınıfları negatif başlangıç bakiyesini; sınır değerler sıfır yatırma, tam bakiye çekimi, PREMIUM limit ve kuruş faizini; durum geçişleri bakiyeli kapatma/tekrar dondurmayı; karar tablosu hedef hesap durumunu; API kontrolleri olmayan hesaptaki 200/boş gövdeyi buldu. Geçmiş sorguları eksik FAILED kaydını gösterdi. H-13 yalnız bu çalışmadaki eşzamanlı yükte görüldü; H-14 geçmiş tarihli fixture ile beyaz kutuda kanıtlandı. Kaynak incelemesi, tarih süzgeci eksikliğini ve faiz tamsayı hesabını açıklamaya yardımcı oldu.

%100 servis kapsamı hatasız yazılım demek değildir: 33 test kasıtlı kusurları yakalayarak kırmızı kalmıştır. HTTP 200 ve düşük gecikme de para doğruluğunu garanti etmez; 6094 TL başarılı kayda rağmen son bakiye 4775 TL'dir. Tek yük koşusundan her yükte aynı miktarın kaybolacağı sonucu çıkarılamaz; kaybın varlığı kanıtlıdır.

Yeniden başlansa gereksinim/test eşleşmeleri ilk günden tutulur, her testte yeni hesap açılır, saat sınırları fixture ile kontrol edilir ve yük sonunda muhasebe eşitliği doğrulanır. Kod ve metinler Codex yardımıyla hazırlandı; commit yazarı açıkça Codex'tir. Öğrencinin sunumdan önce senaryoları, TDD commit'lerini ve hata yorumlarını öğrenmesi gerekir. Kalan dış adımlar: iki public repo, Issues/Actions kontrolü ve BYS rapor teslimidir.

# Kısım 2 — Selenium + Cucumber raporu

## K2.1 Seçilen uygulama

Uygulama https://www.saucedemo.com adresindeki Swag Labs demo mağazasıdır. PDF'in önerdiği siteler arasındadır. Demo kullanıcılarla, gerçek ödeme yapmadan giriş, katalog, sepet ve ödeme akışlarını test etmeye uygundur. Bu çalışmada yalnızca yayımlanmış `standard_user`, `locked_out_user` demo kullanıcıları ve demo parola kullanıldı. Geçersiz parola ve boş alanlar negatif test girdileridir. Senaryolar sıralı çalışır; siteye yük testi uygulanmaz.

## K2.2 Senaryo tablosu

| Feature | Senaryo tanımı | Çalışan test | Pozitif / negatif | Scenario Outline | Açıklama |
|---|---:|---:|---|---|---|
| giris.feature | 3 | 6 | 2 pozitif, 4 negatif | Evet, 4 Examples satırı | Başarılı giriş, kilitli kullanıcı, yanlış parola, boş kullanıcı/parola, çıkış |
| sepet.feature | 3 | 3 | 3 pozitif | Hayır | Fleece ürününü ekleme, Onesie çıkarma, tüm fiyatları sıralama |
| odeme.feature | 3 | 5 | 2 pozitif, 3 negatif | Evet, 3 Examples satırı | İki ürünün 39.98 USD ara toplamı, vergi-toplam tutarlılığı, sipariş onayı, zorunlu alanlar ve iptal |
| Toplam | 9 | 14 | 7 pozitif, 7 negatif | 2 Outline | Tüm testler geçti |

Her senaryoda en az bir assertion vardır. Sıralama testi bütün fiyat listesini sıralanmış kopyasıyla karşılaştırır. Sepet testleri tam ürün adını ve ürün sayısını doğrular. Ödeme testi iki ürünün ara toplamını, vergi ile toplamın tutarlılığını ve tamamlanma mesajını doğrular. Negatif testler beklenen hata mesajını denetler.

## K2.3 Page Object Model

| Sınıf | Sorumluluk |
|---|---|
| BasePage | WebDriverWait, tıklama ve form doldurma |
| LoginPage | Giriş, hata metni ve giriş sayfası görünürlüğü |
| InventoryPage | Ürünler, rozet, fiyat sıralama, sepet geçişi ve çıkış |
| CartPage | Sepet ürünleri, ürün kaldırma, ödeme başlangıcı |
| CheckoutPage | Teslimat bilgileri, eksik alan hataları, tutarlar, iptal, onay |

`ShoppingSteps` sadece page metotlarını çağırır; çıplak locator içermez. `BrowserSession` Cucumber `@Before/@After` kancalarıyla her senaryo için yeni bir tarayıcı oluşturur, ekran görüntüsünü ekler ve tarayıcıyı `finally` içinde kapatır. Senaryolar ortak sepet veya kullanıcı oturumu paylaşmaz.

## K2.4 Bekleme stratejisi

15 saniyeye kadar `WebDriverWait` kullanılır. Alanlarda görünürlük, butonlarda tıklanabilirlik, sepet geçişinde URL ve `Your Cart` metni, ürün çıkarılmasında ilgili öğe sayısının sıfır olması beklenir. Sayfa yükleme için 40 saniye üst sınır vardır. Sabit `Thread.sleep` yoktur. Headless mod `-Dheadless=false` ile kapatılabilir.

## K2.5 Sorunlar ve çözümleri

İlk tam çalışmada 14 testten biri `StaleElementReferenceException` verdi. `CartPage.products()` sayfa geçişi bitmeden eski katalog öğelerini okuyabiliyordu. `InventoryPage.cart()` içinde hem URL hem sepet başlığı, `CartPage.products()` ve ödeme iptalinde de sepet başlığı beklenecek biçimde düzeltildi. İkinci tam çalışmada 14 testin tamamı geçti. İlk ve son loglar kanıt klasöründedir; ilk başarısızlık ürün hatası olarak raporlanmaz.

Cucumber 7.34.9, yönergede istenen `@SelectClasspathResource("features")` seçimi için paket seçimini öneren bir uyarı üretir. Koşucu, PDF'in açık isteğiyle uyumlu bırakıldı. Uyarı test başarısını etkilemez.

## K2.6 Çalıştırma sonucu

Tarih: 13 Aralık 2026, Europe/Istanbul. Yerel ortam: Windows 11, Java 17.0.21.1, Maven 3.9.11, Chrome 158.0.8127.108, Selenium 4.54.0, Cucumber 7.34.9, JUnit 5.14.1.

```text
Tests run: 14, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
Total time: 52.880 s
```

- [Cucumber HTML raporu](C:/projeler/bil002/selenium-ui/docs/sonuclar/cucumber.html)
- [JUnit XML](C:/projeler/bil002/selenium-ui/docs/sonuclar/cucumber.xml)
- [Başarılı çalışma günlüğü](C:/projeler/bil002/selenium-ui/docs/sonuclar/mvn-test-basarili.log)
- [İlk çalışma günlüğü](C:/projeler/bil002/selenium-ui/docs/sonuclar/mvn-test-ilk-deneme.log)
- [Rapor ekran görüntüsü](C:/projeler/bil002/selenium-ui/docs/img/cucumber-rapor.png)

CI yapılandırıldı; GitHub reposu henüz oluşturulmadığı için uzaktaki pipeline sonucu yoktur. Bu rapor yerel çalışmayı kanıtlar. Repo URL'si ve öğrenci bilgileri ana rapora kullanıcıdan alınarak eklenecek.


![Selenium — gerçek 14/14 sonucu](img/selenium-cucumber.png)
