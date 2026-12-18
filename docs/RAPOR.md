# BIL 002 Dönem Projesi Test Raporu

**Ahmet Nurullah Erkan** · **24010903052**  
Sakarya Uygulamalı Bilimler Üniversitesi · Yazılım Doğrulama ve Sınama  
18 Aralık 2026

**Kısım 1 · BankAccount API**  
[https://github.com/Erkan54/bil002-bankaccount-24010903052](https://github.com/Erkan54/bil002-bankaccount-24010903052)

**Kısım 2 · Selenium ve Cucumber**  
[https://github.com/Erkan54/bil002-selenium-24010903052](https://github.com/Erkan54/bil002-selenium-24010903052)

# Kısım 1 — BankAccount API testleri

Testler [gereksinim belgesine](GEREKSINIMLER.md) göre tasarlandı. Uygulamadaki kasıtlı hatalar korundu. [Şablonun](https://github.com/mykucukkara/bankaccount-api) uygulama koduna yalnızca TDD ile geliştirilen hesap özeti özelliği eklendi. Testlerde her bağımsız işlem dizisi için yeni hesaplar kullanıldı.

**14 farklı davranış sorunu bulundu.** Canlı serviste 12 işlevsel hata ve eşzamanlı yük altında bir bakiye tutarsızlığı saptandı. Geçmiş tarihli işlem kaydı gerektiren günlük limit hatası yerelde doğrulandı. Aynı kusur birden fazla testte görülebildiği için test ve bulgu sayıları farklıdır.

| İnceleme | Kapsam | Sonuç |
|---|---|---|
| Yerel BankAccount | 83 normal ve 33 hata testi | Normal testler geçti. Etiketli testlerin tümü gereksinim ihlali gösterdi. |
| Servis kod kapsamı | JaCoCo dal sayacı | 56/56 dal çalıştı. Hedef en az %80. |
| Canlı kabul | 89 bağımsız senaryo | 60 geçti, 29 kaldı. Çalıştırma hatası yok. |
| Yük altında doğruluk | 50 kullanıcı, 60 saniye | 6.094 TL başarılı işlem kaydına karşı 4.775 TL bakiye görüldü. |
| Tarayıcı otomasyonu | 3 özellik dosyası | 7 olumlu ve 7 olumsuz senaryonun tümü geçti. |

## 1. Statik test sonuçları

Java 17 ile `mvn -B checkstyle:check` komutu başarıyla tamamlandı. Checkstyle biçim kurallarını inceler. Hesaplama ve tarih mantığındaki aşağıdaki iki sorun kod incelemesinde değerlendirildi ve davranış testleriyle doğrulandı.

| Araç | Dosya ve satır | Kural veya bulgu | Önem | Değerlendirme |
|---|---|---|---|---|
| Checkstyle 10.17.0 | `src/main/java` | Şablonun biçim ve adlandırma kuralları | 0 ihlal | Yapılandırma korundu. |
| Kod incelemesi | `AccountService.java` 171 | H-11 · R-8.3 | Kritik | Tamsayı bölmesi kuruşları kaybettiriyor. |
| Kod incelemesi | `TransactionService.java` 56–62 | H-14 · R-3.5 ve G-6 | Yüksek | Başarılı çekimler toplanırken işlem tarihi süzülmüyor. |

[Checkstyle XML](yerel/checkstyle-result.xml) · [Çalışma günlüğü](yerel/checkstyle.log) · [Servis kaynakları](../src/main/java/tr/edu/sakarya/bil002/service/)

## 2. Kara kutu test vakaları

Girdiler ve beklenen sonuçlar gereksinimlerden çıkarıldı. Yerelde 45 test metodu çalıştı. EP-02 ve BVA-01 aynı girdiyi iki farklı teknikle inceler. Tüm metotlar Ek A’da, 13 Aralık'ta çalıştırılan 89 canlı kabul senaryosu Ek B’dedir.

### 2.1 Denklik sınıfları

Aynı kurala tabi girdiler gruplandı. Örneğin adın hiç gönderilmemesi, boş olması ve yalnızca boşluk içermesi ayrı ayrı denendi.

| Test ID | Giriş | Beklenen | Gerçekleşen | Sonuç |
| --- | --- | --- | --- | --- |
| EP-01 | 100 TL’ye 50 TL yatır | 150 TL | 150 TL | Geçti |
| EP-02 | 0 TL yatır | Ret | Kabul | Kaldı |
| EP-03 | −1 TL yatır | Ret, bakiye 100 TL | Ret, bakiye 100 TL | Geçti |
| EP-04 | FROZEN hesaba 1 TL yatır | Ret | Ret | Geçti |
| EP-05 | CLOSED hesaba 1 TL yatır | Ret | Ret | Geçti |
| CREATE-NAME-1 | Ad null | Ret | Ret | Geçti |
| CREATE-NAME-2 | Ad boş | Ret | Ret | Geçti |
| CREATE-NAME-3 | Ad yalnızca boşluk | Ret | Ret | Geçti |
| CREATE-TYPE-1 | Tür null | Ret | Ret | Geçti |
| CREATE-TYPE-2 | Tür `standard` | Ret | Ret | Geçti |
| CREATE-TYPE-3 | Tür GOLD | Ret | Ret | Geçti |
| CREATE-NULL | İlk bakiye null | 0 TL, ACTIVE, boş geçmiş | 0 TL, ACTIVE, boş geçmiş | Geçti |
| CREATE-UNIQUE | İki hesap aç | Farklı numaralar | Farklı numaralar | Geçti |
| EP-FAILED | −1 TL yatır, geçmişi oku | 1 kayıt | 0 kayıt | Kaldı |
| EP-FROZEN-WITHDRAW | FROZEN hesaptan 1 TL çek | Ret | Kabul | Kaldı |

Bu tablo yerel servis testlerini gösterir. EP-03 ile negatif tutarın reddedildiğini ve bakiyenin korunduğunu doğruladım. EP-FAILED ile reddedilen işlemin geçmişte görünmediğini saptadım.

### 2.2 Sınır değer analizi

| Test ID | Değişken | Sınır (TL) | Girdi (TL) | Beklenen | Gerçekleşen | Sonuç |
| --- | --- | --- | --- | --- | --- | --- |
| DEPOSIT-STANDARD-01 | Yatırma | 0 | -0,01 | 400, FAILED | 400, kayıt yok | Kaldı |
| DEPOSIT-STANDARD-02 | Yatırma | 0 | 0 | 400, FAILED | 200, SUCCESS | Kaldı |
| DEPOSIT-STANDARD-03 | Yatırma | 0 | 0,01 | 200, SUCCESS | 200, SUCCESS | Geçti |
| WITHDRAW-AMOUNT-01 | Çekme | 0 | -0,01 | 400, FAILED | 400, kayıt yok | Kaldı |
| WITHDRAW-AMOUNT-02 | Çekme | 0 | 0 | 400, FAILED | 400, kayıt yok | Kaldı |
| WITHDRAW-AMOUNT-03 | Çekme | 0 | 0,01 | 200, SUCCESS | 200, SUCCESS | Geçti |
| WITHDRAW-AMOUNT-04 | Çekme | 100 | 99,99 | 200, SUCCESS | 200, SUCCESS | Geçti |
| WITHDRAW-AMOUNT-05 | Çekme | 100 | 100 | 200, SUCCESS | 422, kayıt yok | Kaldı |
| WITHDRAW-AMOUNT-06 | Çekme | 100 | 100,01 | 422, FAILED | 422, kayıt yok | Kaldı |
| INTEREST-06 | Aylık faiz | 0,005 | 2 TL bakiye | 0,01 TL faiz | 0 TL faiz | Kaldı |

İlk dokuz canlı testte 100 TL bakiyeli STANDARD hesap kullandım. HTTP koduyla birlikte işlem geçmişini de kontrol ettim. Son satırda 2 TL’nin aylık faizi yarım kuruştur ve 1 kuruşa yuvarlanmalıdır.

### 2.3 Karar tabloları

**Transfer.** Kaynak ve hedef durumu, aynı hesaba gönderim ve bakiye yeterliliği incelendi.

| Kaynak | Hedef | Aynı hesap | Tutar / bakiye | Beklenen | Gerçekleşen | Test |
|---|---|---|---|---|---|---|
| ACTIVE | ACTIVE | Hayır | 25 / 100 | 200, 75 ve 25 | Uygun | TRANSFER-01 |
| ACTIVE | ACTIVE | Hayır | 100 / 100 | 200, 0 ve 100 | Uygun | TRANSFER-02 |
| ACTIVE | ACTIVE | Hayır | 100,01 / 100 | 422, bakiye korunur | Uygun | TRANSFER-03 |
| ACTIVE | ACTIVE | Hayır | 0 veya −0,01 | 400 | Uygun | TRANSFER-04/05 |
| FROZEN | ACTIVE | Hayır | 1 / 100 | 409 | Uygun | TRANSFER-06 |
| ACTIVE | FROZEN | Hayır | 1 / 100 | 409 | 200, 99 ve 1 | TRANSFER-07 |
| CLOSED | ACTIVE | Hayır | 1 / 0 | 409 | Uygun | TRANSFER-08 |
| ACTIVE | CLOSED | Hayır | 1 / 100 | 409 | 200, 99 ve 1 | TRANSFER-09 |
| ACTIVE | ACTIVE | Evet | 10 / 100 | 400 | 200 | TRANSFER-SELF |

**Yatırma ve günlük çekim limitleri.** Her satır yeni bir hesapla çalıştırıldı.

| Test ID | Tür | İşlem | Tutar (TL) | Beklenen HTTP | Gelen HTTP | Limit kararı |
| --- | --- | --- | --- | --- | --- | --- |
| DEPOSIT-STANDARD-04 | STANDARD | Yatırma | 9.999,99 | 200 | 200 | Geçti |
| DEPOSIT-STANDARD-05 | STANDARD | Yatırma | 10.000 | 200 | 200 | Geçti |
| DEPOSIT-STANDARD-06 | STANDARD | Yatırma | 10.000,01 | 422 | 422 | Geçti |
| DEPOSIT-PREMIUM-04 | PREMIUM | Yatırma | 49.999,99 | 200 | 200 | Geçti |
| DEPOSIT-PREMIUM-05 | PREMIUM | Yatırma | 50.000 | 200 | 200 | Geçti |
| DEPOSIT-PREMIUM-06 | PREMIUM | Yatırma | 50.000,01 | 422 | 422 | Geçti |
| DAILY-STANDARD-01 | STANDARD | Günlük çekim | 4.999,99 | 200 | 200 | Geçti |
| DAILY-STANDARD-02 | STANDARD | Günlük çekim | 5.000 | 200 | 200 | Geçti |
| DAILY-STANDARD-03 | STANDARD | Günlük çekim | 5.000,01 | 422 | 422 | Geçti |
| DAILY-PREMIUM-01 | PREMIUM | Günlük çekim | 19.999,99 | 200 | 200 | Geçti |
| DAILY-PREMIUM-02 | PREMIUM | Günlük çekim | 20.000 | 200 | 422 | Kaldı |
| DAILY-PREMIUM-03 | PREMIUM | Günlük çekim | 20.000,01 | 422 | 422 | Geçti |

Her limitin bir kuruş altı, tam sınırı ve bir kuruş üstü sınandı. Limit üzerindeki iki yatırmada ret kararı doğruydu. FAILED kaydı eksik kaldığı için bu iki senaryo genel sonuçta başarısızdır (H-03).

### 2.4 Durum geçişleri

Gereksinimlerin 4.2 bölümündeki 11 geçişin sekizi kurala uygun sonuç verdi. ST-04 ve ST-08 bakiyeli hesabın kapatıldığını, ST-05 aynı hesabın ikinci kez dondurulabildiğini gösterdi.

| Test ID | İlk durum | Olay | Beklenen | Gerçekleşen | Sonuç |
| --- | --- | --- | --- | --- | --- |
| ST-01 | ACTIVE, 0 TL | freeze | 200, FROZEN | 200, FROZEN | Geçti |
| ST-02 | ACTIVE, 0 TL | unfreeze | 409, ACTIVE | 409, ACTIVE | Geçti |
| ST-03 | ACTIVE, 0 TL | close | 200, CLOSED | 200, CLOSED | Geçti |
| ST-04 | ACTIVE, 1 TL | close | 409, ACTIVE | 200, CLOSED | Kaldı |
| ST-05 | FROZEN, 0 TL | freeze | 409, FROZEN | 200, FROZEN | Kaldı |
| ST-06 | FROZEN, 0 TL | unfreeze | 200, ACTIVE | 200, ACTIVE | Geçti |
| ST-07 | FROZEN, 0 TL | close | 200, CLOSED | 200, CLOSED | Geçti |
| ST-08 | FROZEN, 1 TL | close | 409, FROZEN | 200, CLOSED | Kaldı |
| ST-09 | CLOSED, 0 TL | freeze | 409, CLOSED | 409, CLOSED | Geçti |
| ST-10 | CLOSED, 0 TL | unfreeze | 409, CLOSED | 409, CLOSED | Geçti |
| ST-11 | CLOSED, 0 TL | close | 409, CLOSED | 409, CLOSED | Geçti |

ST-05’te hesap FROZEN kaldı ancak ikinci dondurma isteği yanlışlıkla kabul edildi.

## 3. Beyaz kutu test sonuçları

JaCoCo 0.8.12 her iki test grubunun yürütme verilerini birleştirdi. Servis paketinde **56 dalın ve 129 satırın tamamı çalıştı**. Kapsanmayan dal kalmadı. JaCoCo ayrı bir ifade (statement) sayacı sunmadığından tabloda satır ile derlenmiş komut (instruction) sayıları ayrı gösterildi.

| Sınıf | Dal kapsama | Satır kapsama | Instruction kapsama |
|---|---:|---:|---:|
| TransactionService | 8/8 (%100) | 22/22 (%100) | 120/120 (%100) |
| AccountService | 48/48 (%100) | 107/107 (%100) | 556/556 (%100) |

![JaCoCo servis paketi](img/jacoco-service.png)

[CSV](kapsama/jacoco.csv) · [XML](kapsama/jacoco.xml) · [HTML rapor kaynağı](kapsama/html/index.html)

Aşağıdaki satırlar her koşul için bir örnek test gösterir. Dal sayıları bütün testlerin ortak sonucudur. İlk 19 satır `AccountService`, son iki satır `TransactionService` sınıfına aittir.

| Metot ve satır | Koşul | Örnek test metodu | Dal |
| --- | --- | --- | --- |
| `createAccount` · 46 | Ad null veya boş | `create_invalidOwner1` | 4/4 |
| `createAccount` · 49 | Tür STANDARD veya PREMIUM dışında | `create_invalidType3` | 4/4 |
| `createAccount` · 52 | Başlangıç bakiyesi verilmemiş | `create_nullBalance` | 2/2 |
| `deposit` · 79 | Tutar null veya negatif | `deposit_negatifMiktar_reddedilmeli` | 4/4 |
| `withdraw` · 95 | Tutar null veya pozitif değil | `withdraw_zero` | 4/4 |
| `transfer` · 110 | Tutar null veya pozitif değil | `nullAndNegativeAmountsRejectBeforeMutation` | 4/4 |
| `transfer` · 117 | Kaynak bakiye tutardan az | `transfer_insufficientBalance` | 2/2 |
| `freezeAccount` · 135 | Hesap kapalı | `state_closedCannotFreeze` | 2/2 |
| `unfreezeAccount` · 146 | Hesap dondurulmamış | `state_activeCannotUnfreeze` | 2/2 |
| `closeAccount` · 157 | Hesap zaten kapalı | `state_closedCannotClose` | 2/2 |
| `calculateInterest` · 170 | Hesap türüne göre oran | `calculateInterest_premiumHesap_dogruFaiz` | 2/2 |
| `requireActive` · 187 | İşlem için aktif hesap koşulu | `frozenAndClosedInterestReject` | 2/2 |
| `validateTransferParties` · 194 | Kaynak aktif olmalı | `transfer_kaynakDondurulmus_reddedilmeli` | 2/2 |
| `ensureSufficientBalance` · 200 | Çekim bakiyeye eşit veya büyük | `withdraw_tamBakiye_cekilebilmeli` | 2/2 |
| `checkDepositLimit` · 206 | Hesap türüne göre limit | `deposit_premiumMaximum` | 2/2 |
| `checkDepositLimit` · 207 | Tutar limiti aşıyor | `deposit_premiumOverMaximum` | 2/2 |
| `checkDailyWithdrawalLimit` · 215 | PREMIUM hesabın seçimi | `premiumBelowAndOverLimitBranches` | 2/2 |
| `checkDailyWithdrawalLimit` · 216 | PREMIUM toplamı limite eşit veya büyük | `withdraw_gunlukLimitKontrol_premium` | 2/2 |
| `checkDailyWithdrawalLimit` · 220 | STANDARD toplamı limiti aşıyor | `withdraw_gunlukLimitKontrol_standart` | 2/2 |
| `getSummary` · 47 | Başarılı yatırmaların tutarı | `summary_failedAmountsExcludedButRecordCountIncluded` | 4/4 |
| `getSummary` · 50 | Başarılı çekimlerin tutarı | `summary_totalsExcludeInitialBalanceAndTransfers` | 4/4 |

Eksik bir kontrol, kaynak kodda bir dal oluşturmadığı için kapsam ölçümü bunu tek başına göstermez. Örneğin günlük toplamda tarihe bakılmadığı ancak önceki günün kaydıyla test edildiğinde anlaşıldı (H-14).

## 4. TDD ile hesap özeti

`GET /api/accounts/{no}/summary` bir hesap numarası, toplam yatırılan, toplam çekilen ve işlem sayısı döndürür. Tutarlar yalnızca başarılı yatırma ve çekmelerden hesaplanır. İlk bakiye, faiz ve transferler tutarlara katılmaz. İşlem sayısı başarısız kayıtları da içerir. Olmayan hesap için 404 beklenir. Bu ayrıntılar yeni özellik için seçilen sözleşmedir.

| Aşama | Git commit | Gözlem |
| --- | --- | --- |
| Kırmızı | [050846f5923349ec2e9c3db392e4acfa6a145042](https://github.com/Erkan54/bil002-bankaccount-24010903052/commit/050846f5923349ec2e9c3db392e4acfa6a145042) | Mevcut hesapları sorgulayan iki test 200 beklerken 404 aldı. Olmayan hesap testi geçti. |
| Yeşil | [2eb03145ad2c17de34510bd70e00709db4720551](https://github.com/Erkan54/bil002-bankaccount-24010903052/commit/2eb03145ad2c17de34510bd70e00709db4720551) | Yanıt modeli ve denetleyici eklendiğinde üç test geçti. |
| Yeniden düzenleme | [02362e6faa6636aaf4e8e31097c87fff4f48f953](https://github.com/Erkan54/bil002-bankaccount-24010903052/commit/02362e6faa6636aaf4e8e31097c87fff4f48f953) | Hesaplama TransactionService.getSummary içine taşındı. Başarısız işlem testiyle birlikte dört test geçti. |

**Kırmızı aşamanın test çıktısı**

```text
AccountSummaryTddTest.summary_newAccountHasZeroTransactionTotals:
Status expected:<200> but was:<404>
AccountSummaryTddTest.summary_totalsExcludeInitialBalanceAndTransfers:
Status expected:<200> but was:<404>
Tests run: 3, Failures: 2, Errors: 0, Skipped: 0
```

[Kırmızı](tdd/red.log) · [Yeşil](tdd/green.log) · [Yeniden düzenleme](tdd/refactor.log) · [Sözleşme testleri](../src/test/java/tr/edu/sakarya/bil002/integration/AccountSummaryTddTest.java)

## 5. BDD senaryoları

Beş [özellik dosyasında](../src/test/resources/features/) 14 senaryo tanımı var. Examples tablosundaki her satır ayrı bir sınama oluşturduğu için 17 senaryo çalıştı. Şablonun iki örnek senaryosu bu sayıya dahil edilmedi.

| Dosya | Tanım | Çalışan | Geçti | @hata | Sınanan davranış |
|---|---|---|---|---|---|
| para_yatirma.feature | 3 | 4 | 2 | 2 | Geçerli yatırma, sıfır tutar ve reddedilen işlemin kaydı |
| para_cekme.feature | 2 | 3 | 2 | 1 | Geçerli çekim ve bakiyenin tamamını çekme |
| transfer.feature | 3 | 3 | 1 | 2 | Toplam paranın korunması, donuk hedef ve aynı hesap |
| hesap_durumu.feature | 4 | 4 | 2 | 2 | Dondurma, çözme, kapatma ve çekme |
| faiz.feature | 2 | 3 | 1 | 2 | Kuruş yuvarlaması ve sıfır bakiye |
| Toplam | 14 | 17 | 8 | 9 | Örnek dosya hariç |

[Adımlar](../src/test/java/tr/edu/sakarya/bil002/bdd/BankSteps.java) yerel Spring servislerini kullanır. Yalnızca kusur yakalayan senaryolar veya senaryo taslakları `@hata` ile etiketlendi. [Geçen senaryolar](yerel/bdd-gecen.html) ve [hata senaryoları](yerel/bdd-hata.html) ayrı kaydedildi.

## 6. Entegrasyon ve API testleri

### 6.1 Yerel HTTP kontrolleri

MockMvc ile gerçek Spring servisleri ve H2 üzerinde yanıt kodu, içerik türü, JSON alanları ve hata gövdeleri sınandı. 36 testin 29’u geçti, 7’si etiketli bir kusuru yakaladı. Hesap özeti için ek dört sözleşme testi geçti. Listeleme isteği parametre almadığından olumsuz örnekte `Accept: application/xml` başlığı kullanıldı. Buradaki 406, içerik türü kontrolüdür.

| Endpoint | Başarılı doğrulama | Hatalı doğrulama |
|---|---|---|
| POST /api/accounts | 201, hesap alanları | Boş ad/bozuk JSON 400, negatif bakiye H-01 |
| GET /api/accounts | 200, JSON dizi | Yalnızca XML kabul eden istemciye 406 |
| GET /api/accounts/{no} | 200, bakiye | Olmayan hesap 404 beklenir, H-12 |
| POST /api/accounts/{no}/deposit | 200, artan bakiye | Eksik alan 400, limit 422, durum 409, olmayan hesap 404, sıfır tutar H-02 |
| POST /api/accounts/{no}/withdraw | 200, azalan bakiye | Sıfır 400, fazla tutar 422, olmayan hesap 404, tam bakiye H-04 |
| POST /api/accounts/{no}/freeze | 200, FROZEN | Olmayan hesap 404, tekrar dondurma H-07 |
| POST /api/accounts/{no}/unfreeze | 200, ACTIVE | ACTIVE hesapta 409, olmayan hesap 404 |
| POST /api/accounts/{no}/close | 200, CLOSED | Olmayan hesap 404, bakiyeli kapatma H-06 |
| POST /api/accounts/{no}/interest | 200, 12000→12030 | FROZEN 409, olmayan hesap 404 |
| GET /api/accounts/{no}/transactions | 200, SUCCESS DEPOSIT ve balanceAfter | Olmayan hesap 404 |
| POST /api/transactions/transfer | 200, kaynak/hedef/tutar | Eksik alan 400, olmayan hedef 404, aynı hesap H-10 |
| GET /api/transactions/{no} | 200, işlem dizisi | Olmayan hesap 404 |
| GET /api/accounts/{no}/summary | 200, üç özet alanı | Olmayan hesap 404 |

### 6.2 Canlı servis kabulü

13 Aralık 2026 tarihinde sunucuya yalnızca API üzerinden erişildi. [Kabul testleri](../canli/live_acceptance.py) 316 HTTP isteği gönderdi. 89 senaryoda 806 doğrulamadan 58’i başarısız oldu. Birden fazla kontrol aynı hataya işaret edebildiği için bulgular davranışa göre gruplandı. [İstekler ve yanıtlar](canli/sonuclar.json) özel adres gizlenerek saklandı.

Ayrı [canlı Java modülünde](../canli-java/) 42 JUnit ve 17 Cucumber örneği çalıştı. Bunların 33’ü geçti, 26’sı hata gösterdi. Bu sayılar yerel CI toplamına eklenmedi. [JUnit geçen](canli/junit-gecen.xml) · [JUnit hata](canli/junit-hata.xml) · [Cucumber geçen](canli/bdd-gecen.xml) · [Cucumber hata](canli/bdd-hata.xml)

### 6.3 Postman ve Newman

[Koleksiyon](postman/bankaccount.postman_collection.json) her bağımsız vaka için yeni hesap açıp numarayı değişkene aktarır. [Newman sonuçlarına](canli/postman-sonuclar.json) göre ek hazırlıklarla birlikte 58 HTTP çağrısı tamamlandı. Ağ hatası oluşmadı. 101 doğrulamanın 87’si geçti.

| Test ID | Metot | Endpoint | Girdi | Beklenen HTTP | Gelen HTTP | Sonuç |
| --- | --- | --- | --- | --- | --- | --- |
| API-01 | POST | /api/accounts | Geçerli hesap | 201 | 201 | Geçti |
| API-02 | POST | /api/accounts | Ad yalnızca boşluk | 400 | 400 | Geçti |
| API-03 | POST | /api/accounts | Tür `standard` | 400 | 400 | Geçti |
| API-04 | POST | /api/accounts | −0,01 TL bakiye | 400 | 201 | Kaldı |
| API-05 | GET | /api/accounts | Liste | 200 | 200 | Geçti |
| API-06 | GET | /api/accounts/{no} | Mevcut hesap | 200 | 200 | Geçti |
| API-07 | GET | /api/accounts/{no} | Olmayan hesap | 404 | 200 | Kaldı |
| API-08 | POST | /api/accounts/{no}/deposit | 0,01 TL | 200 | 200 | Geçti |
| API-09 | POST | /api/accounts/{no}/deposit | 10.000 TL | 200 | 200 | Geçti |
| API-10 | POST | /api/accounts/{no}/deposit | 0 TL | 400 | 200 | Kaldı |
| API-11 | POST | /api/accounts/{no}/deposit | 10.000,01 TL | 422 | 422 | Geçti |
| API-12 | POST | /api/accounts/{no}/withdraw | 1 TL | 200 | 200 | Geçti |
| API-13 | POST | /api/accounts/{no}/withdraw | Tam bakiye | 200 | 422 | Kaldı |
| API-14 | POST | /api/accounts/{no}/withdraw | 100,01 TL | 422 | 422 | Geçti |
| API-15 | POST | /api/accounts/{no}/withdraw | 0 TL | 400 | 400 | Geçti |
| API-16 | POST | /api/accounts/{no}/freeze | Aktif hesap | 200 | 200 | Geçti |
| API-17 | POST | /api/accounts/{no}/freeze | Olmayan hesap | 404 | 404 | Geçti |
| API-18 | POST | /api/accounts/{no}/unfreeze | Dondurulmuş hesap | 200 | 200 | Geçti |
| API-19 | POST | /api/accounts/{no}/unfreeze | Olmayan hesap | 404 | 404 | Geçti |
| API-20 | POST | /api/accounts/{no}/close | Sıfır bakiye | 200 | 200 | Geçti |
| API-21 | POST | /api/accounts/{no}/close | Olmayan hesap | 404 | 404 | Geçti |
| API-22 | POST | /api/accounts/{no}/interest | 100 TL bakiye | 200 | 200 | Kaldı |
| API-23 | POST | /api/accounts/{no}/interest | Olmayan hesap | 404 | 404 | Geçti |
| API-24 | GET | /api/accounts/{no}/transactions | Boş geçmiş | 200 | 200 | Geçti |
| API-25 | GET | /api/accounts/{no}/transactions | Olmayan hesap | 404 | 404 | Geçti |
| API-26 | GET | /api/transactions/{no} | Boş geçmiş | 200 | 200 | Geçti |
| API-27 | GET | /api/transactions/{no} | Olmayan hesap | 404 | 404 | Geçti |
| API-28 | POST | /api/transactions/transfer | 25 TL | 200 | 200 | Geçti |
| API-29 | POST | /api/transactions/transfer | Aynı hesap | 400 | 200 | Kaldı |
| API-30 | POST | /api/transactions/transfer | Hedef yok | 404 | 404 | Geçti |
| API-31 | POST | /api/accounts/{no}/unfreeze | Aktif hesap | 409 | 409 | Geçti |
| API-32 | POST | /api/accounts/{no}/close | Bakiyeli hesap | 409 | 200 | Kaldı |

Postman koleksiyonundaki 32 ana isteği çalıştırma sırasına göre numaralandırdım. 25 istek tüm kontrollerden geçti. 7 istekte toplam 14 doğrulama başarısız oldu. API-22’de HTTP kodu 200 olmasına rağmen faiz sonrası bakiye 100,25 TL yerine 100 TL kaldı.

## 7. Performans testi sonuçları

13 Aralık'ta öğrenciye ayrılmış canlı örnekte JMeter 5.6.3 ile önce iki kullanıcı ve üç saniyelik deneme yapıldı. Yedi yatırma sonrası beklenen ve gözlenen bakiye 7 TL idi. Asıl ölçümde 50 kullanıcı, 60 saniye boyunca aynı hesaba 1 TL yatırdı ve bakiyeyi sorguladı. Kullanıcılar ilk beş saniyede devreye girdi. İstek öncesi bekleme 100 ms idi.

| Yük senaryosu | Kullanıcı | Süre | İstek | Ort. ms | p90 ms | İstek/sn | HTTP/örnekleme hata % |
|---|---:|---:|---:|---:|---:|---:|---:|
| Yatırma + bakiye sorgu | 50 | 60 sn | 12.166 | 128,933 | 137 | 202,605 | 0 |
| Yatırma | 50 | 60 sn içinde | 6.094 | 130,697 | 138 | 101,485 | 0 |
| Bakiye sorgu | 50 | 60 sn içinde | 6.072 | 127,162 | 135 | 101,833 | 0 |

İsteklerin en az %90’ı 137 ms içinde yanıtlandı. Ortalama süre 128,93 ms, iş hacmi yaklaşık 203 istek/sn oldu. İstemci ölçümleri ağı da kapsıyor. Sunucu işlemci ve kilit verileri olmadan darboğazın kaynağı belirlenemiyor. 60 saniye dolduğunda bazı kullanıcılar yatırma sonrasındaki sorguya geçemediği için işlem sayıları farklı.

![Saniyelik performans ölçümleri](img/performans-grafik.png)

### 7.1 Eşzamanlı işlemlerde bakiye farkı

**Bakiye kontrolünde 1.319 TL fark bulundu.** Başlangıç bakiyesi sıfırdı. Atomik sayaç 6.094 başarılı yatırma saydı. İkinci bir sorgu, işlem geçmişinde toplam 6.094 TL değerinde 6.094 başarılı yatırma olduğunu doğruladı. Son bakiye 4.775 TL idi. R-2.5 ile çelişen bu fark yalnızca eşzamanlı yük sırasında gözlendi. Tek koşu, sorunun kesin nedenini veya her çalışmada aynı farkın oluşacağını göstermez.

![Beklenen ve gerçek bakiye](img/bakiye-tutarsizligi.png)

12.166 yük isteğindeki HTTP hata oranı %0. Kurulum ve son kontrol dahil 12.168 örnekte bir başarısız doğrulama var (%0,0082). Son bakiye kontrolünün başarısızlığı CSV dosyasındaki `success=false` satırında görülebilir.

![JMeter yük testi gösterge paneli](img/jmeter-dashboard.png)

[JMeter planı](../performans/bankaccount-yuk-testi.jmx) · [CSV](../performans/sonuclar/canli-50-kullanici/results.csv) · [Gösterge paneli](img/jmeter-dashboard.png) · [Ölçüm özeti](../performans/sonuclar/canli-50-kullanici/summary.json) · [Bağımsız doğrulama](../performans/sonuclar/canli-50-kullanici/independent-confirmation.json)

## 8. CI/CD ve GitHub Actions

[BankAccount çalışması 2](https://github.com/Erkan54/bil002-bankaccount-24010903052/actions/runs/50312101606) 18 Aralık 2026 tarihinde `d97e92e` commit’i üzerinde başarıyla tamamlandı. [Dersin iş akışı](../.github/workflows/ci.yml) ve gereksinim belgesi korundu. Checkstyle ihlal sayısı sıfır. Standart test grubunun tamamı geçti.

![BankAccount Actions çalışması](img/actions-bankaccount.png)

**Summary · Bulunan hata testleri (`@hata`)**

| Toplam | Hatayı yakalayan (kırmızı) | Geçen |
|---|---|---|
| 33 | 33 | 0 |

[Günlükteki sonuç satırları](ci/bankaccount-50312101606.txt) ile doğrulanan bu sayılar test sayısıdır. Ekrandaki `exit code 1` kaydı, bilinen hataları yakalayan gruptan gelir. Şablon, yalnızca bu grupta başarısızlığı kabul eder. Etiketlenmeyen grupta başarısız test yoktur.

| Test grubu | Normal test geçti | Etiketli test hata yakaladı |
|---|---|---|
| Kara kutu | 33 | 12 |
| Beyaz kutu | 7 | 5 |
| MockMvc | 29 | 7 |
| Hesap özeti | 4 | 0 |
| Cucumber, iki örnek dahil | 10 | 9 |
| Toplam | 83 | 33 |

[Yerel raporlar](yerel/) · [Normal test günlüğü](yerel/mvn-gecen.log) · [Etiketli test günlüğü](yerel/mvn-hata.log) · [Son GitHub çalışmaları](https://github.com/Erkan54/bil002-bankaccount-24010903052/actions)

## 9. Bulunan hatalar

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

## 10. Sonuç ve değerlendirme

Sınır değerleri, tam bakiyeyi çekememe ve tam günlük limitte ret gibi hataları ortaya çıkardı. Karar tablosunda alıcı hesabın durumunu değiştirmek ise aynı transferin dondurulmuş bir hesaba da yapılabildiğini gösterdi. İşlem geçmişine bakılmasa doğru ret kodunun arkasındaki eksik FAILED kaydı fark edilmeyecekti.

İki bulgu özel bir yöntem gerektirdi. H-13 için birçok kullanıcı aynı hesapta eşzamanlı işlem yaptı. H-14 için yerel test veritabanına önceki günün tarihiyle kayıt eklendi. Servis dallarının tümü çalışmasına rağmen bu kurallar ihlal edildi.

Çalışmayı tekrarlarken ilk aşamada her kuralı bir test kimliğiyle eşleştirir, günlük limit için gece yarısının iki tarafına ait örnekler eklerdim. Yük deneyini farklı kullanıcı sayılarıyla tekrarlayarak bakiye farkının hangi yüklerde ortaya çıktığını ölçerdim.

Kod ve rapor Codex yardımıyla hazırlandı. Yerel çalışmayı oluşturan commit’lerin yazarı Codex olarak kayıtlıdır.

# Kısım 2 — Selenium + Cucumber raporu

## K2.1 Seçilen uygulama

[SauceDemo](https://www.saucedemo.com) bir deneme mağazasıdır. Demo kullanıcılarla, gerçek ödeme yapmadan giriş, katalog, sepet ve ödeme akışlarını test etmeye uygundur. Bu çalışmada yalnızca yayımlanmış `standard_user`, `locked_out_user` demo kullanıcıları ve demo parola kullanıldı. Geçersiz parola ve boş alanlar negatif test girdileridir. Senaryolar sıralı çalışır. Siteye yük testi uygulanmaz.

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

`ShoppingSteps` sadece page metotlarını çağırır. Çıplak locator içermez. `BrowserSession` Cucumber `@Before/@After` kancalarıyla her senaryo için yeni bir tarayıcı oluşturur, ekran görüntüsünü ekler ve tarayıcıyı `finally` içinde kapatır. Senaryolar ortak sepet veya kullanıcı oturumu paylaşmaz.

## K2.4 Bekleme stratejisi

15 saniyeye kadar `WebDriverWait` kullanılır. Alanlarda görünürlük, butonlarda tıklanabilirlik, sepet geçişinde URL ve `Your Cart` metni, ürün çıkarılmasında ilgili öğe sayısının sıfır olması beklenir. Sayfa yükleme için 40 saniye üst sınır vardır. Sabit `Thread.sleep` yoktur. Headless mod `-Dheadless=false` ile kapatılabilir.

## K2.5 Sorunlar ve çözümleri

İlk tam çalışmada 14 testten biri `StaleElementReferenceException` verdi. `CartPage.products()` sayfa geçişi bitmeden eski katalog öğelerini okuyabiliyordu. `InventoryPage.cart()` içinde hem URL hem sepet başlığı, `CartPage.products()` ve ödeme iptalinde de sepet başlığı beklenecek biçimde düzeltildi. İkinci tam çalışmada 14 testin tamamı geçti. İlk ve son loglar kanıt klasöründedir. İlk başarısızlık ürün hatası olarak raporlanmaz.

## K2.6 Çalıştırma sonucu

13 Aralık 2026’daki ilk başarılı çalışma Windows 11 üzerinde Java 17, Maven 3.9.11, Chrome 158, Selenium 4.54.0, Cucumber 7.34.9 ve JUnit 5.14.1 ile gerçekleştirildi.

```text
Tests run: 14, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
Total time: 52.880 s
```

- [Cucumber HTML raporu](https://github.com/Erkan54/bil002-selenium-24010903052/blob/main/docs/sonuclar/cucumber.html)
- [JUnit XML](https://github.com/Erkan54/bil002-selenium-24010903052/blob/main/docs/sonuclar/cucumber.xml)
- [Başarılı çalışma günlüğü](https://github.com/Erkan54/bil002-selenium-24010903052/blob/main/docs/sonuclar/mvn-test-basarili.log)
- [İlk çalışma günlüğü](https://github.com/Erkan54/bil002-selenium-24010903052/blob/main/docs/sonuclar/mvn-test-ilk-deneme.log)
- [Rapor ekran görüntüsü](https://github.com/Erkan54/bil002-selenium-24010903052/blob/main/docs/img/cucumber-rapor.png)

![Selenium Cucumber raporu](img/selenium-cucumber.png)

18 Aralık’ta temiz bir proje kopyası ile Chrome 159 üzerinde yapılan yerel tekrarda 14 senaryonun tamamı geçti. Aynı gün [GitHub Actions çalışması 2](https://github.com/Erkan54/bil002-selenium-24010903052/actions/runs/50312423305) Linux üzerinde `4499c38` commit’ini sınadı. [Çalışma günlüğü](ci/selenium-50312423305.txt) 14 testin tamamının geçtiğini doğruluyor.

![Selenium GitHub Actions sonucu](img/actions-selenium.png)

# Ek A — Yerel kara kutu testleri

Aşağıdaki 45 metodun tümü [AccountServiceBlackBoxTest](../src/test/java/tr/edu/sakarya/bil002/blackbox/AccountServiceBlackBoxTest.java) sınıfındadır. 33 metot geçti, 12 metot mevcut kusurları gösterdi.

| Test ID | Kural | Teknik | Metot | Sonuç |
|---|---|---|---|---|
| EP-01 | R-2.5 | EP | `deposit_gecerliMiktar_basarili` | Geçti |
| EP-02 | R-2.2 | EP | `deposit_sifirMiktar_reddedilmeli` | Kaldı · H-02 |
| EP-03 | R-2.2, G-4 | EP | `deposit_negatifMiktar_reddedilmeli` | Geçti |
| EP-04 | R-2.3 | EP | `deposit_dondurulmusHesap_reddedilmeli` | Geçti |
| EP-05 | R-2.3 | EP | `deposit_kapaliHesap_reddedilmeli` | Geçti |
| BVA-01 | R-2.2 | BVA | `deposit_sifirTL_sinirDegeri` | Kaldı · H-02 |
| BVA-02 | R-2.2, R-2.5 | BVA | `deposit_birKurus_minimumGecerli` | Geçti |
| BVA-03 | R-2.4, §3 | BVA | `deposit_standartMaksimum_10000TL` | Geçti |
| BVA-04 | R-2.4, §3 | BVA | `deposit_standartMaksimumuAsan_10001TL` | Geçti |
| BVA-05 | R-3.4 | BVA | `withdraw_tamBakiye_cekilebilmeli` | Kaldı · H-04 |
| BVA-06 | R-3.4, G-4 | BVA | `withdraw_bakiyedenFazla_reddedilmeli` | Geçti |
| ST-01 | §4.2, R-5.2 | Durum geçişi | `hesap_aktiftenDonduruldu` | Geçti |
| ST-06 | §4.2, R-6.2 | Durum geçişi | `hesap_donduruldutanAktife` | Geçti |
| ST-03 | §4.2, R-7.3 | Durum geçişi | `hesap_aktiftenKapali` | Geçti |
| ST-10 | §4.2, R-7.4 | Durum geçişi | `hesap_kapaliHesapYenidenAcilamaz` | Geçti |
| ST-07 | §4.2 | Durum geçişi | `hesap_dondurulmusHesapKapatma_bakiyeSifirsa` | Geçti |
| DT-01 | R-4.6, G-5 | Karar tablosu | `transfer_ikisiDeAktif_basarili` | Geçti |
| DT-02 | R-4.3, G-4 | Karar tablosu | `transfer_kaynakDondurulmus_reddedilmeli` | Geçti |
| DT-03 | R-4.3 | Karar tablosu | `transfer_hedefDondurulmus_reddedilmeli` | Kaldı · H-09 |
| DT-04 | R-4.4 | Karar tablosu | `transfer_ayniHesap_reddedilmeli` | Kaldı · H-10 |
| CREATE-NAME-1 | R-1.1 | EP | `create_invalidOwner1` | Geçti |
| CREATE-NAME-2 | R-1.1 | EP | `create_invalidOwner2` | Geçti |
| CREATE-NAME-3 | R-1.1 | EP | `create_invalidOwner3` | Geçti |
| CREATE-TYPE-1 | R-1.2 | EP | `create_invalidType1` | Geçti |
| CREATE-TYPE-2 | R-1.2 | EP | `create_invalidType2` | Geçti |
| CREATE-TYPE-3 | R-1.2 | EP | `create_invalidType3` | Geçti |
| CREATE-NULL | R-1.3, R-1.6, R-1.7 | EP | `create_nullBalance` | Geçti |
| CREATE-NEG | R-1.4 | BVA | `create_negativeBalanceRejected` | Kaldı · H-01 |
| CREATE-UNIQUE | R-1.5 | EP | `create_uniqueNumber` | Geçti |
| BVA-PREMIUM-MAX | R-2.4, §3 | BVA | `deposit_premiumMaximum` | Geçti |
| BVA-PREMIUM-OVER | R-2.4, §3 | BVA | `deposit_premiumOverMaximum` | Geçti |
| BVA-WITHDRAW-ZERO | R-3.2 | BVA | `withdraw_zero` | Geçti |
| BVA-WITHDRAW-CENT | R-3.6 | BVA | `withdraw_oneCent` | Geçti |
| ST-02 | §4.2 | Durum geçişi | `state_activeCannotUnfreeze` | Geçti |
| ST-04 | §4.2, R-7.2 | Durum geçişi | `state_fundedActiveCannotClose` | Kaldı · H-06 |
| ST-05 | §4.2, R-5.1 | Durum geçişi | `state_frozenCannotFreezeAgain` | Kaldı · H-07 |
| ST-08 | §4.2, R-7.2 | Durum geçişi | `state_fundedFrozenCannotClose` | Kaldı · H-06 |
| ST-09 | §4.2 | Durum geçişi | `state_closedCannotFreeze` | Geçti |
| ST-11 | §4.2 | Durum geçişi | `state_closedCannotClose` | Geçti |
| DT-05 | R-4.5 | BVA | `transfer_exactBalance` | Geçti |
| DT-06 | R-4.5, G-4 | Karar tablosu | `transfer_insufficientBalance` | Geçti |
| DT-07 | R-4.3 | Karar tablosu | `transfer_closedTarget` | Kaldı · H-09 |
| DT-08 | R-4.8 | Karar tablosu | `transfer_separateFromWithdrawalLimit` | Geçti |
| EP-FAILED | R-2.7, §6 | EP | `history_failedDeposit` | Kaldı · H-03 |
| EP-FROZEN-WITHDRAW | R-3.3, G-4 | EP | `withdraw_frozenRejected` | Kaldı · H-08 |

# Ek B — Canlı kabul senaryoları

Canlı test kimlikleri [ham istek ve yanıtlar](canli/sonuclar.json) ile eşleşir. Durum geçişinde ST kodları yerel ve canlı testlerde ortak kullanılmıştır. Sonuç, o senaryodaki bütün kontrolleri kapsar. Örneğin işlem doğru reddedilse bile geçmiş kaydı yoksa senaryo başarısızdır.

| Test ID | Gereksinim | Teknik | Senaryo | Sonuç |
|---|---|---|---|---|
| CREATE-INVALID-01 | R-1.1 | EP | Hesap açma · ownerName=null | Geçti |
| CREATE-INVALID-02 | R-1.1 | EP | Hesap açma · ownerName='' | Geçti |
| CREATE-INVALID-03 | R-1.1 | EP | Hesap açma · ownerName='   ' | Geçti |
| CREATE-INVALID-04 | R-1.2 | EP | Hesap açma · accountType=null | Geçti |
| CREATE-INVALID-05 | R-1.2 | EP | Hesap açma · accountType='standard' | Geçti |
| CREATE-INVALID-06 | R-1.2 | EP | Hesap açma · accountType='GOLD' | Geçti |
| CREATE-INVALID-07 | R-1.4 | EP | Hesap açma · initialBalance=-0.01 | Kaldı |
| CREATE-VALID-01 | R-1.3, R-1.4, R-1.5, R-1.6, R-1.7 | BVA | Hesap açma, ilk bakiye null | Geçti |
| CREATE-VALID-02 | R-1.3, R-1.4, R-1.5, R-1.6, R-1.7 | BVA | Hesap açma, ilk bakiye alan yok | Geçti |
| CREATE-VALID-03 | R-1.3, R-1.4, R-1.5, R-1.6, R-1.7 | BVA | Hesap açma, ilk bakiye 0 TL | Geçti |
| CREATE-VALID-04 | R-1.3, R-1.4, R-1.5, R-1.6, R-1.7 | BVA | Hesap açma, ilk bakiye 0,01 TL | Geçti |
| CREATE-VALID-05 | R-1.3, R-1.4, R-1.5, R-1.6, R-1.7 | BVA | Hesap açma, ilk bakiye 15.000 TL | Geçti |
| CREATE-UNIQUE | R-1.5 | EP | Ardışık hesap numaraları benzersiz | Geçti |
| DEPOSIT-STANDARD-01 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | STANDARD yatırma -0.01 | Kaldı |
| DEPOSIT-STANDARD-02 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | STANDARD yatırma 0 | Kaldı |
| DEPOSIT-STANDARD-03 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | STANDARD yatırma 0.01 | Geçti |
| DEPOSIT-STANDARD-04 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | STANDARD yatırma 9999.99 | Geçti |
| DEPOSIT-STANDARD-05 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | STANDARD yatırma 10000 | Geçti |
| DEPOSIT-STANDARD-06 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | STANDARD yatırma 10000.01 | Kaldı |
| DEPOSIT-PREMIUM-01 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | PREMIUM yatırma -0.01 | Kaldı |
| DEPOSIT-PREMIUM-02 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | PREMIUM yatırma 0 | Kaldı |
| DEPOSIT-PREMIUM-03 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | PREMIUM yatırma 0.01 | Geçti |
| DEPOSIT-PREMIUM-04 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | PREMIUM yatırma 49999.99 | Geçti |
| DEPOSIT-PREMIUM-05 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | PREMIUM yatırma 50000 | Geçti |
| DEPOSIT-PREMIUM-06 | R-2.2, R-2.4, R-2.5, R-2.6, R-2.7, G-4 | BVA | PREMIUM yatırma 50000.01 | Kaldı |
| WITHDRAW-AMOUNT-01 | R-3.2, R-3.4, R-3.6, R-3.7, R-3.8, G-4 | BVA | 100 TL bakiyeden -0.01 çekim | Kaldı |
| WITHDRAW-AMOUNT-02 | R-3.2, R-3.4, R-3.6, R-3.7, R-3.8, G-4 | BVA | 100 TL bakiyeden 0 çekim | Kaldı |
| WITHDRAW-AMOUNT-03 | R-3.2, R-3.4, R-3.6, R-3.7, R-3.8, G-4 | BVA | 100 TL bakiyeden 0.01 çekim | Geçti |
| WITHDRAW-AMOUNT-04 | R-3.2, R-3.4, R-3.6, R-3.7, R-3.8, G-4 | BVA | 100 TL bakiyeden 99.99 çekim | Geçti |
| WITHDRAW-AMOUNT-05 | R-3.2, R-3.4, R-3.6, R-3.7, R-3.8, G-4 | BVA | 100 TL bakiyeden 100 çekim | Kaldı |
| WITHDRAW-AMOUNT-06 | R-3.2, R-3.4, R-3.6, R-3.7, R-3.8, G-4 | BVA | 100 TL bakiyeden 100.01 çekim | Kaldı |
| DAILY-STANDARD-01 | R-3.5, §3 | BVA | STANDARD günlük limit tek çekim · 4999.99 | Geçti |
| DAILY-STANDARD-02 | R-3.5, §3 | BVA | STANDARD günlük limit tek çekim · 5000 | Geçti |
| DAILY-STANDARD-03 | R-3.5, §3 | BVA | STANDARD günlük limit tek çekim · 5000.01 | Geçti |
| DAILY-STANDARD-ACCUMULATED | R-3.5, §3 | BVA | STANDARD günlük limit çok işlemde toplamla denetlenir | Geçti |
| DAILY-PREMIUM-01 | R-3.5, §3 | BVA | PREMIUM günlük limit tek çekim · 19999.99 | Geçti |
| DAILY-PREMIUM-02 | R-3.5, §3 | BVA | PREMIUM günlük limit tek çekim · 20000 | Kaldı |
| DAILY-PREMIUM-03 | R-3.5, §3 | BVA | PREMIUM günlük limit tek çekim · 20000.01 | Geçti |
| DAILY-PREMIUM-ACCUMULATED | R-3.5, §3 | BVA | PREMIUM günlük limit çok işlemde toplamla denetlenir | Kaldı |
| ST-01 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum geçişi | ACTIVE + freeze, bakiye 0 | Geçti |
| ST-02 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum geçişi | ACTIVE + unfreeze, bakiye 0 | Geçti |
| ST-03 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum geçişi | ACTIVE + close, bakiye 0 | Geçti |
| ST-04 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum geçişi | ACTIVE + close, bakiye 1 | Kaldı |
| ST-05 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum geçişi | FROZEN + freeze, bakiye 0 | Kaldı |
| ST-06 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum geçişi | FROZEN + unfreeze, bakiye 0 | Geçti |
| ST-07 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum geçişi | FROZEN + close, bakiye 0 | Geçti |
| ST-08 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum geçişi | FROZEN + close, bakiye 1 | Kaldı |
| ST-09 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum geçişi | CLOSED + freeze, bakiye 0 | Geçti |
| ST-10 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum geçişi | CLOSED + unfreeze, bakiye 0 | Geçti |
| ST-11 | §4.2, R-5.1, R-6.1, R-7.1, R-7.2, R-7.4 | Durum geçişi | CLOSED + close, bakiye 0 | Geçti |
| STATE-FROZEN-deposit | R-2.3, §6, G-4 | Karar tablosu | FROZEN hesapta deposit reddedilir | Kaldı |
| STATE-FROZEN-withdraw | R-3.3, §6, G-4 | Karar tablosu | FROZEN hesapta withdraw reddedilir | Kaldı |
| STATE-FROZEN-interest | R-8.1, §6, G-4 | Karar tablosu | FROZEN hesapta interest reddedilir | Geçti |
| STATE-CLOSED-deposit | R-2.3, §6, G-4 | Karar tablosu | CLOSED hesapta deposit reddedilir | Kaldı |
| STATE-CLOSED-withdraw | R-3.3, §6, G-4 | Karar tablosu | CLOSED hesapta withdraw reddedilir | Kaldı |
| STATE-CLOSED-interest | R-8.1, §6, G-4 | Karar tablosu | CLOSED hesapta interest reddedilir | Geçti |
| TRANSFER-01 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | ACTIVE → ACTIVE, tutar 25, kaynak bakiye 100 | Geçti |
| TRANSFER-02 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | ACTIVE → ACTIVE, tutar 100, kaynak bakiye 100 | Geçti |
| TRANSFER-03 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | ACTIVE → ACTIVE, tutar 100.01, kaynak bakiye 100 | Geçti |
| TRANSFER-04 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | ACTIVE → ACTIVE, tutar 0, kaynak bakiye 100 | Geçti |
| TRANSFER-05 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | ACTIVE → ACTIVE, tutar -0.01, kaynak bakiye 100 | Geçti |
| TRANSFER-06 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | FROZEN → ACTIVE, tutar 1, kaynak bakiye 100 | Geçti |
| TRANSFER-07 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | ACTIVE → FROZEN, tutar 1, kaynak bakiye 100 | Kaldı |
| TRANSFER-08 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | CLOSED → ACTIVE, tutar 1, kaynak bakiye 0 | Geçti |
| TRANSFER-09 | R-4.1, R-4.3, R-4.5, R-4.6, R-4.7, G-4, G-5 | Karar tablosu | ACTIVE → CLOSED, tutar 1, kaynak bakiye 100 | Kaldı |
| TRANSFER-SELF | R-4.4, G-4 | Karar tablosu | Aynı hesaba transfer reddedilir | Kaldı |
| TRANSFER-LIMIT | R-4.8, §3 | EP | Transfer çekim limitine dahil edilmez | Geçti |
| INTEREST-01 | R-8.2, R-8.3, R-8.4, R-8.5 | BVA | STANDARD 1000 TL aylık faiz 2.5 | Kaldı |
| INTEREST-02 | R-8.2, R-8.3, R-8.4, R-8.5 | BVA | PREMIUM 1000 TL aylık faiz 4.17 | Kaldı |
| INTEREST-03 | R-8.2, R-8.3, R-8.4, R-8.5 | BVA | STANDARD 12000 TL aylık faiz 30 | Geçti |
| INTEREST-04 | R-8.2, R-8.3, R-8.4, R-8.5 | BVA | PREMIUM 2500.5 TL aylık faiz 10.42 | Kaldı |
| INTEREST-05 | R-8.2, R-8.3, R-8.4, R-8.5 | BVA | STANDARD 0 TL aylık faiz 0 | Geçti |
| INTEREST-06 | R-8.2, R-8.3, R-8.4, R-8.5 | BVA | STANDARD 2 TL aylık faiz 0.01 | Kaldı |
| HISTORY-ORDER | R-9.2, R-9.3 | EP | Geçmişte tüm kayıtlar, en yeni önce | Kaldı |
| HISTORY-ACTIVE | R-9.4 | EP | ACTIVE hesapta boş geçmiş sorgulanır | Geçti |
| HISTORY-FROZEN | R-9.4 | EP | FROZEN hesapta boş geçmiş sorgulanır | Geçti |
| HISTORY-CLOSED | R-9.4 | EP | CLOSED hesapta boş geçmiş sorgulanır | Geçti |
| MISSING-01 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap · /api/accounts/0000000000 | Kaldı |
| MISSING-02 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap · /api/accounts/0000000000/transactions | Geçti |
| MISSING-03 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap · /api/transactions/0000000000 | Geçti |
| MISSING-04 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap · /api/accounts/0000000000/deposit | Geçti |
| MISSING-05 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap · /api/accounts/0000000000/withdraw | Geçti |
| MISSING-06 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap · /api/accounts/0000000000/freeze | Geçti |
| MISSING-07 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap · /api/accounts/0000000000/unfreeze | Geçti |
| MISSING-08 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap · /api/accounts/0000000000/close | Geçti |
| MISSING-09 | R-2.1, R-3.1, R-9.1, R-10.2, §7 | API | Olmayan hesap · /api/accounts/0000000000/interest | Geçti |
| MISSING-TRANSFER | R-4.2, G-5 | API | Olmayan transfer hedefi bakiyeyi değiştirmez | Geçti |
| API-MALFORMED | §7 | API | Bozuk JSON reddedilir | Geçti |
| API-MISSING-AMOUNT | §7, G-4 | API | Eksik amount alanı | Geçti |
