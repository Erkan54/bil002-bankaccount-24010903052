# Canlı servis ve yerel bulgular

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
