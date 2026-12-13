# Sunuma hazırlık — Ahmet Nurullah Erkan / 24010903052

1. **Amacı açıkla:** Uygulamanın kasıtlı hatalarını düzeltmek yerine, PDF gereksinimlerine göre beklenen doğru davranışı test ettik. Kırmızı test bu ödevde hata bulduğunu gösterebilir.
2. **İki test grubunu göster:** `mvn test -DexcludedGroups=hata` ile 83 normal test geçer. `mvn test -Dgroups=hata` ile 33 test kusurları yakalar. Etiketi sınıfa değil ilgili metoda/senaryoya verdik. Hata testinde yanlış sonucu beklemiyoruz.
3. **Dört kara kutu tekniği:** EP için boş ad/geçersiz tür; BVA için 0 / 0.01 ve tam bakiye; karar tablosu için kaynak/hedef durumu; durum geçişi için §4.2'nin 11 satırı. Test ID eşleşmeleri raporda.
4. **Beyaz kutu farkı:** Dünün 5000 TL çekimini veri tabanına tarihli fixture ile koyup bugünkü limitin etkilenmemesi gerektiğini doğruladık. Zamanı gerçekten beklemedik. H-14 bu şekilde bulundu.
5. **Kapsama:** JaCoCo service paketindeki 56 dalın tümünü kapsadı. %100 kapsam, mantıksal doğruluk garantisi değildir; kırmızı testler hâlâ var.
6. **TDD canlı gösterimi:** `git log --oneline` içinde red/green/refactor commit'lerini göster. Önce eksik endpoint 404 verdi. DTO/controller eklendi, testler geçti. Hesaplama TransactionService'e taşındı. Toplamlar ilk bakiye ve transferi içermez; count bütün kayıtları içerir.
7. **En güçlü canlı bulgu:** JMeter'de 6094 başarılı 1 TL yatırmaya karşı son bakiye 4775 TL. İşlem geçmişinde de 6094 SUCCESS kaydı var. HTTP hata %0 iken finansal sonuç yanlış olabilir. Kaynak okununca olası eşzamanlı güncelleme yarışını açıklayabilirsin; tek koşuda her zaman aynı kayıp olur deme.
8. **Performans terimleri:** Ortalama bütün yanıtların aritmetik ortalaması; p90 isteklerin %90'ının altında kaldığı süre; throughput saniyedeki istek sayısıdır. Bu ölçümde 128.933 ms / 137 ms / 202.605 istek/sn.
9. **Selenium:** Dört sayfa nesnesi locator ve işlemleri toplar. Step sınıfı doğrudan findElement kullanmaz. WebDriverWait duruma göre bekler; Thread.sleep yoktur. Her senaryo yeni tarayıcı açar. 3 feature içindeki 9 tanım, Examples ile 14 teste açılır.
10. **Yardımı açıkla:** Kod ve rapor Codex yardımıyla üretildi. Kendi cümlelerinle senaryoların neden gerekli olduğunu anlat; anlamadığın bölümü ezberlemek yerine çalıştırıp incele.

Gösterilecek dosyalar: docs/RAPOR.md, docs/kapsama/html/...service/index.html, docs/tdd/red.log, performans/sonuclar/canli-50-kullanici/summary.json ve ayrı Selenium reposundaki docs/sonuclar/cucumber.html.
