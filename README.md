# Kesintili (Preemptive) EDF Tavuk Çiftliği

## Derleme ve çalıştırma
    mkdir out
    javac -d out src/*.java
    java -cp out Main                 # GUI, 90 sn gerçek zamanlı
    java -cp out Main --senaryo=2     # Tavuk0 S=10, Tavuk2 S=11, Tavuk8 S=12
    java -cp out Main --esik=0        # erken yemleme kapalı (ödev metnindeki katı kural)
    java -cp out Main --tick=200      # hızlı deneme (1 sn = 200 ms)
    java -cp out Main --headless      # ekransız: grafik.png + gecmis.csv üretir

Program bitince `grafik.png` (rapor için) ve `gecmis.csv` aynı klasöre yazılır.

## Dosyalar
- Main.java            : giriş noktası, parametreler
- SimConfig.java       : sabitler ve veri seti (C, T, S)
- Chicken.java         : tavuk = Thread, kendi sayaçları, kovulma/tokluk hesabı
- FeederMonitor.java   : yemlik = monitör = EDF çizelgeleyici (ReentrantLock + 2 Condition)
- HistoryRecorder.java : saniyelik doygunluk kaydı, CSV
- ChickenState.java / ChickenView.java : durum enum'u, GUI için anlık görüntü
- ChickenPanel.java / MonitorFrame.java : Swing arayüzü
- GraphPanel.java      : 90 sn'lik çizgi grafiği

## Model varsayımları (hocaya doğrulatılacak)
1. Başlangıçta 10 tavuk da tam tok.
2. Yemlikte boş yer varsa kalan toklugu <= EŞİK (varsayılan 10 sn) olan tavuk acıkmadan yemeye girer (hocanın ekranında böyle görünüyor).
3. Yüzde: tok iken +100 -> 0 (T boyunca), aç iken 0 -> -100 (S boyunca), yerken T*yenen/C kadar tokluk kazanır.
4. EDF eşitliğinde küçük numaralı tavuk önce girer, büyük numaralı kovulur.
