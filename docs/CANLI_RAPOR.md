# Canlı servis ve yerel bulgular

Her bulgu için gereksinim, etki, tekrar adımları ve test kanıtı aşağıda yer alır. H-01 ile H-12 arasındaki canlı kabul testleri [LiveAccountAcceptanceTest](../canli-java/src/test/java/tr/edu/sakarya/bil002/integration/LiveAccountAcceptanceTest.java) içinde de çalıştırıldı.

| Hata | Açıklama | Gereksinim | Teknik | Etki |
|---|---|---|---|---|
| H-01 | Negatif başlangıç bakiyesi kabul ediliyor | R-1.4 | Denklik sınıfı | Yüksek |
| H-02 | Sıfır TL yatırma kabul ediliyor | R-2.2 | Sınır değeri | Orta |
| H-03 | Reddedilen yatırma ve çekme denemeleri kaydedilmiyor | R-2.7, R-3.8, §6 | BVA ve geçmiş | Düşük |
| H-04 | Bakiyenin tamamı çekilemiyor | R-3.4 | Sınır değeri | Orta |
| H-05 | PREMIUM tam günlük limit reddediliyor | R-3.5, §3 | Sınır değeri | Orta |
| H-06 | Bakiyesi olan hesap kapatılabiliyor | R-7.2, §4.2 | Durum geçişi | Yüksek |
| H-07 | FROZEN hesabı tekrar dondurma başarılı dönüyor | R-5.1, §4.2 | Durum geçişi | Orta |
| H-08 | Para çekmede hesap durumu kuralı uygulanmıyor | R-3.3, G-4, §7 | Karar tablosu | Yüksek |
| H-09 | FROZEN/CLOSED hedefe transfer yapılabiliyor | R-4.3, G-4 | Karar tablosu | Yüksek |
| H-10 | Aynı hesaba transfer kabul ediliyor | R-4.4 | Karar tablosu | Orta |
| H-11 | Faizde kuruş kısmı kayboluyor | R-8.3 | Sınır değeri | Kritik |
| H-12 | Olmayan hesap sorgusu 200 ve boş gövde dönüyor | R-10.2, G-3, §7 | HTTP / JSON | Orta |
| H-13 | Eşzamanlı başarılı yatırmalarda bakiye eksiliyor | R-2.5 | Eşzamanlı yük | Kritik |
| H-14 | Önceki günler günlük çekim limitine katılıyor | R-3.5, G-6 | Beyaz kutu | Yüksek |

### H-01 — Negatif başlangıç bakiyesi kabul ediliyor

- **Gereksinim** · R-1.4
- **Etki** · Yüksek
- **Yeniden üretme** · ownerName ve accountType geçerli, initialBalance=-0.01 olan hesap aç.
- **Beklenen** · 400 ve hesabın oluşmaması
- **Gerçekleşen** · 201. ACTIVE hesap, bakiye -0.01
- **Yakalayan test** · `LiveAccountAcceptanceTest.h01_negativeInitialBalanceRejected`
- **Teknik ve kanıt** · EP. Kabul testi `CREATE-INVALID-07`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-02 — Sıfır TL yatırma kabul ediliyor

- **Gereksinim** · R-2.2
- **Etki** · Orta
- **Yeniden üretme** · 100 TL bakiyeli aktif hesap aç. 0 TL yatır.
- **Beklenen** · 400. İşlem reddedilir
- **Gerçekleşen** · 200. SUCCESS DEPOSIT kaydı
- **Yakalayan test** · `LiveAccountAcceptanceTest.h02_zeroDepositRejected`
- **Teknik ve kanıt** · BVA. Kabul testi `DEPOSIT-STANDARD-02`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-03 — Reddedilen yatırma ve çekme denemeleri kaydedilmiyor

- **Gereksinim** · R-2.7, R-3.8, §6
- **Etki** · Düşük
- **Yeniden üretme** · 100 TL bakiyeli hesaba −0,01 TL yatırmayı dene ve geçmişi sorgula. Çekme ve limit ihlallerinde de gözlendi.
- **Beklenen** · 400 ve DEPOSIT/FAILED kaydı, balanceAfter=100
- **Gerçekleşen** · 400 fakat geçmiş []
- **Yakalayan test** · `LiveAccountAcceptanceTest.h03_rejectedDepositRecordedAsFailed, h03_failedWithdrawalRecorded`
- **Teknik ve kanıt** · BVA. Kabul testi `DEPOSIT-STANDARD-01`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-04 — Bakiyenin tamamı çekilemiyor

- **Gereksinim** · R-3.4
- **Etki** · Orta
- **Yeniden üretme** · 100 TL bakiyeli aktif hesap aç. 100 TL çek.
- **Beklenen** · 200. Bakiye 0
- **Gerçekleşen** · 422. Bakiye 100
- **Yakalayan test** · `LiveAccountAcceptanceTest.h04_exactBalanceCanBeWithdrawn`
- **Teknik ve kanıt** · BVA. Kabul testi `WITHDRAW-AMOUNT-05`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-05 — PREMIUM tam günlük limit reddediliyor

- **Gereksinim** · R-3.5, §3
- **Etki** · Orta
- **Yeniden üretme** · 100000 TL bakiyeli PREMIUM hesap aç. Aynı gün ilk işlem olarak 20000 TL çek.
- **Beklenen** · 200. Bakiye 80000
- **Gerçekleşen** · 422. Bakiye 100000
- **Yakalayan test** · `LiveAccountAcceptanceTest.h05_premiumDailyLimitInclusive`
- **Teknik ve kanıt** · BVA. Kabul testi `DAILY-PREMIUM-02`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-06 — Bakiyesi olan hesap kapatılabiliyor

- **Gereksinim** · R-7.2, §4.2
- **Etki** · Yüksek
- **Yeniden üretme** · 1 TL bakiyeli ACTIVE hesap aç ve kapatma isteği gönder. FROZEN hesap için de tekrarlandı.
- **Beklenen** · 409. Hesap durumu korunur
- **Gerçekleşen** · 200. Hesap CLOSED, bakiye 1
- **Yakalayan test** · `LiveAccountAcceptanceTest.h06_fundedAccountCannotClose`
- **Teknik ve kanıt** · Durum geçişi. Kabul testi `ST-04`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-07 — FROZEN hesabı tekrar dondurma başarılı dönüyor

- **Gereksinim** · R-5.1, §4.2
- **Etki** · Orta
- **Yeniden üretme** · Sıfır bakiyeli aktif hesabı art arda iki kez dondurmayı dene.
- **Beklenen** · İkinci işlem 409
- **Gerçekleşen** · İkinci işlem 200
- **Yakalayan test** · `LiveAccountAcceptanceTest.h07_alreadyFrozenCannotFreezeAgain`
- **Teknik ve kanıt** · Durum geçişi. Kabul testi `ST-05`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-08 — Para çekmede hesap durumu kuralı uygulanmıyor

- **Gereksinim** · R-3.3, G-4, §7
- **Etki** · Yüksek
- **Yeniden üretme** · 100 TL hesap aç. Dondur. 1 TL çek. Ayrıca sıfır bakiyeli CLOSED hesapta 1 TL çekmeyi dene.
- **Beklenen** · 409. FROZEN bakiye 100 kalır. CLOSED işlem de 409
- **Gerçekleşen** · FROZEN işlem 200 ve bakiye 99. CLOSED işlem 409 yerine 422
- **Yakalayan test** · `LiveAccountAcceptanceTest.h08_frozenWithdrawalRejected, h08_closedWithdrawalReturnsConflict`
- **Teknik ve kanıt** · Karar tablosu. Kabul testi `STATE-FROZEN-withdraw`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-09 — FROZEN/CLOSED hedefe transfer yapılabiliyor

- **Gereksinim** · R-4.3, G-4
- **Etki** · Yüksek
- **Yeniden üretme** · Kaynak ACTIVE 100 TL, hedef FROZEN 0 TL oluştur. 1 TL transfer et. CLOSED hedefle de gözlendi.
- **Beklenen** · 409. Bakiyeler 100 ve 0
- **Gerçekleşen** · 200. Bakiyeler 99 ve 1
- **Yakalayan test** · `LiveAccountAcceptanceTest.h09_frozenTargetRejected, h09_closedTargetRejected`
- **Teknik ve kanıt** · Karar tablosu. Kabul testi `TRANSFER-07`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-10 — Aynı hesaba transfer kabul ediliyor

- **Gereksinim** · R-4.4
- **Etki** · Orta
- **Yeniden üretme** · 100 TL bakiyeli bir hesapta gönderici ve alıcı numarasını aynı seçip 10 TL transfer et.
- **Beklenen** · 400. Transfer reddedilir
- **Gerçekleşen** · 200. Transfer başarılı mesajı
- **Yakalayan test** · `LiveAccountAcceptanceTest.h10_selfTransferRejected`
- **Teknik ve kanıt** · Karar tablosu. Kabul testi `TRANSFER-SELF`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-11 — Faizde kuruş kısmı kayboluyor

- **Gereksinim** · R-8.3 (yuvarlama). Yanlış tutar bakiyeyi de etkiliyor.
- **Etki** · Kritik
- **Yeniden üretme** · 1000 TL STANDARD hesapta faiz uygula. PREMIUM 1000 TL ve STANDARD 2 TL ile de dene.
- **Beklenen** · Sırasıyla 1.002,50 TL, 1.004,17 TL ve 2,01 TL
- **Gerçekleşen** · Sırasıyla 1.002,00 TL, 1.004,00 TL ve 2,00 TL
- **Yakalayan test** · `LiveAccountAcceptanceTest.h11_standardInterestIncludesCents, h11_premiumInterestRoundedHalfUp, h11_halfCentRoundsUp`
- **Teknik ve kanıt** · BVA. Kabul testi `INTEREST-01`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-12 — Olmayan hesap sorgusu 200 ve boş gövde dönüyor

- **Gereksinim** · R-10.2, G-3, §7
- **Etki** · Orta
- **Yeniden üretme** · GET /api/accounts/0000000000 gönder. Bu numara test veritabanında yoktu.
- **Beklenen** · 404 ve JSON hata gövdesi
- **Gerçekleşen** · 200. Boş gövde, JSON içerik tipi yok
- **Yakalayan test** · `LiveAccountAcceptanceTest.h12_missingAccountReturns404`
- **Teknik ve kanıt** · API. Kabul testi `MISSING-01`, [ham istek/yanıtlar](canli/sonuclar.json).

### H-13 — Eşzamanlı başarılı yatırmalarda bakiye eksiliyor

- **Gereksinim** · R-2.5
- **Etki** · Kritik
- **Yeniden üretme** · Yeni sıfır bakiyeli ortak hesap aç. JMeter planını 50 kullanıcı/60 sn çalıştır. Başarılı yatırmaları ve son bakiyeyi karşılaştır.
- **Beklenen** · 6.094 başarılı yatırma × 1 TL = 6.094 TL
- **Gerçekleşen** · Bakiye 4.775 TL, fark 1.319 TL. Geçmişte 6.094 SUCCESS DEPOSIT kaydı var.
- **Yakalayan test** · `JMeter · Beklenen ve gercek bakiye`
- **Teknik ve kanıt** · JMeter performans/eşzamanlılık. [CSV](../performans/sonuclar/canli-50-kullanici/results.csv), [ölçüm özeti](../performans/sonuclar/canli-50-kullanici/summary.json), [bağımsız geçmiş doğrulaması](../performans/sonuclar/canli-50-kullanici/independent-confirmation.json).

### H-14 — Günlük çekim limiti önceki günleri de topluyor

- **Gereksinim** · R-3.5, G-6, §3.
- **Etki** · Yüksek. Yeni günün çekimi haksız yere engellenir.
- **Yeniden üretme** · Yeni STANDARD 10000 TL hesap oluştur. TransactionRepository ile bu hesaba dünün tarihini taşıyan SUCCESS/WITHDRAWAL 5000 TL kaydı ekle. Günlük toplamı sorgula veya bugün 1 TL çek.
- **Beklenen** · Bugünkü toplam 0 TL. 1 TL çekilebilmeli ve bakiye 9.999 TL olmalı.
- **Gerçekleşen** · Toplam 5.000 TL. Bugünkü çekim LimitExceededException hatası verdi.
- **Yakalayan test** · AccountServiceWhiteBoxTest.previousDayWithdrawalsDoNotUseTodaysLimit ve previousDayDoesNotBlockNewWithdrawal.
- **Teknik** · Beyaz kutu testi için geçmiş tarihli bir çekim kaydı oluşturuldu. Canlı API geçmişe tarihli kayıt oluşturmadığı için bu bulgu yerelde kanıtlandı.
- **Kanıt** · [Hata grubunun XML'i](yerel/hata/TEST-tr.edu.sakarya.bil002.whitebox.AccountServiceWhiteBoxTest.xml).
