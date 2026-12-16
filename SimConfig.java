/**
 * Simülasyonun sabit ayarları ve ödevdeki test veri seti.
 * Tüm "sihirli sayılar" tek yerde dursun diye ayrı bir sınıfa koyduk.
 */
public final class SimConfig {

    /** Çiftlikteki tavuk sayısı. */
    public static final int CHICKEN_COUNT = 10;

    /** Yemlikte aynı anda yiyebilecek en fazla tavuk sayısı. */
    public static final int CAPACITY = 3;

    /** Simülasyon süresi (saniye): 1.5 dakika. */
    public static final int SIM_SECONDS = 90;

    /**
     * true  -> durum yazıları ödevdeki gibi Türkçe (YİYOR, TOK, ACIKTI, ÖLÜ)
     * false -> hocanın ekranındaki gibi İngilizce (EATING, FULL, HUNGRY, DEAD)
     */
    public static final boolean TURKISH_LABELS = true;

    /**
     * "Erken yemleme" eşiği (saniye). Hocanın ekranında tavuklar T bitmeden
     * (T = 8-10 sn kalmışken) yemliğe girmiş görünüyor. Yemlikte boş yer varsa
     * kalan toklugu bu değerin altına inen tavuk acıkmadan yemeye başlar.
     * 0 yazılırsa bu özellik kapanır (ödev metnindeki katı kural: sadece aç tavuk yer).
     */
    public static final int DEFAULT_EARLY_FEED_THRESHOLD = 10;

    /** Ödevdeki veri seti: her satır {C, T, S}. Satır numarası = tavuk numarası. */
    private static final int[][] BASE = {
        {15, 20, 10},  // Tavuk 0
        { 4, 15,  6},  // Tavuk 1
        {12, 25, 11},  // Tavuk 2
        { 5, 12,  7},  // Tavuk 3
        {15, 30, 28},  // Tavuk 4
        { 6, 18,  8},  // Tavuk 5
        {10, 22, 15},  // Tavuk 6
        { 3, 10,  4},  // Tavuk 7
        {14, 28, 12},  // Tavuk 8
        { 7, 19, 10}   // Tavuk 9
    };

    /**
     * Veri setinin bir kopyasını verir.
     * @param scenario 1 = ödevdeki orijinal veri
     *                 2 = Tavuk0 S=10, Tavuk2 S=11, Tavuk8 S=12 yapılmış veri (ödevdeki soru)
     */
    
    /**
     * Veri setinin bir kopyasını verir.
     * 1 = Hocanın verdiği standart veri seti
     * 2 = Mevcut ikinci senaryo
     * 3 = Zorlu senaryo
     */
    public static int[][] dataset(int scenario) {
        int[][] copy = new int[BASE.length][];

        for (int i = 0; i < BASE.length; i++) {
            copy[i] = BASE[i].clone();
        }

        if (scenario == 2) {
            copy[0][2] = 10;
            copy[2][2] = 11;
            copy[8][2] = 12;
        }

        if (scenario == 3) {
            int[][] difficult = {
                {10, 10, 10},
                {15, 11, 20},
                {15, 12, 11},
                { 4, 13,  2},
                { 5, 14,  1},
                { 6, 15,  2},
                { 8, 16,  3},
                { 3, 17,  2},
                {10, 18, 12},
                { 7, 19,  3}
            };

            for (int i = 0; i < difficult.length; i++) {
                copy[i] = difficult[i].clone();
            }
        }

        return copy;
    }
        private SimConfig() { }
}
