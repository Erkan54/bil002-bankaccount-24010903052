# Kurulum ve yerel doğrulama

Öğrenci: Ahmet Nurullah Erkan — 24010903052.

Bu bilgisayarda Java 17 ve JMeter `C:\projeler\bil002\tools` altına kuruldu. Maven ve Chrome zaten mevcuttu. PowerShell için `. C:\projeler\bil002\ortam.ps1` komutuyla bu oturumun yolları ayarlanabilir.

```powershell
cd C:\projeler\bil002\bankaccount
.\testleri-calistir.cmd
# veya ortam ayarlandıktan sonra:
mvn checkstyle:check
mvn test -DexcludedGroups=hata
mvn test -Dgroups=hata
mvn jacoco:report
```

Normal grup 83/83 başarılıdır. Hata grubu mevcut kasıtlı kusurlar nedeniyle kırmızı döner: 33/33 assertion failure, çalışma hatası yok. Sonraki jacoco:report komutu birleşik kapsamı üretir. Kanıtlar docs/yerel ve docs/kapsama içinde. Tüm testleri birlikte çalıştıran mvn test de mevcut kusurlar nedeniyle kırmızı dönebilir.

Selenium için ayrı repo: `C:\projeler\bil002\selenium-ui`; orada `.\testleri-calistir.cmd` ile 14/14 test geçer. Tarayıcıyı görmek için `-Dheadless=false` eklenir.

Canlı testler varsayılan ana test çalışmasına dahil değildir. Canlı URL gizli config ile canli/ betiklerine veya canli-java alt modülüne verilir. Sonuçlardaki base URL temizlenir. JMeter yeniden çalıştırıldığında yeni hesap oluşur; her çalışmada aynı miktar kayıp beklenmez.
