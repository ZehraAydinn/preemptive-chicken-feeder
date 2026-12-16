# Kesintili (Preemptive) EDF Tavuk Çiftliği

## Derleme ve çalıştırma

```bash
mkdir -p out
javac -d out *.java
java -cp out Main
java -cp out Main --senaryo=2
java -cp out Main --esik=0
java -cp out Main --tick=200
java -cp out Main --headless
```

Program tamamlandığında çalışma dizininde grafik.png ve gecmis.csv dosyaları otomatik olarak oluşturulur.

## Dosyalar

- `Main.java`: Programın giriş noktası ve komut satırı parametreleri.
- `SimConfig.java`: Simülasyon sabitleri ve tavuklara ait C, T, S değerleri.
- `Chicken.java`: Tavukların iş parçacığı (Thread) yapısı ve durum yönetimi.
- `ChickenState.java`: Tavukların durumlarını tanımlayan enum.
- `ChickenView.java`: GUI için tavukların anlık durum bilgilerini tutan yapı.
- `FeederMonitor.java`: Yemlik monitörü ve EDF çizelgeleme algoritması.
- `HistoryRecorder.java`: Saniyelik durum kayıtları ve CSV oluşturma.
- `ChickenPanel.java`: Tavuk bilgilerinin grafiksel gösterimi.
- `MonitorFrame.java`: Ana Swing arayüzü.
- `GraphPanel.java`: Simülasyon sonuçlarının çizgi grafikle gösterimi.

## Model Varsayımları

1. Simülasyon başlangıcında tüm tavukların tokluk seviyesi tamdır.
2. Yemlikte boş kapasite bulunması durumunda, belirlenen eşik değere ulaşan tok tavuklar erken yemlemeye alınabilir.
3. Tokluk yüzdesi, açlık yüzdesi ve yemek sırasında kazanılan tokluk değerleri simülasyon modelindeki matematiksel kurallara göre hesaplanır.
4. EDF algoritmasında son tarih (deadline) değeri daha erken olan tavuk önceliklidir. Eşitlik durumunda tavuk numarasına göre öncelik belirlenir.
