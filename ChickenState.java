/** Bir tavuğun içinde bulunabileceği 4 durum. */
public enum ChickenState {
    FULL("TOK", "FULL"),        // tok, T geri sayıyor
    HUNGRY("ACIKTI", "HUNGRY"), // aç, S geri sayıyor, yemlik bekliyor
    EATING("YİYOR", "EATING"),  // yemlikte yiyor
    DEAD("ÖLÜ", "DEAD");        // açlıktan öldü

    private final String turkish;
    private final String english;

    ChickenState(String turkish, String english) {
        this.turkish = turkish;
        this.english = english;
    }

    /** Ekranda gösterilecek yazı (SimConfig.TURKISH_LABELS'a göre). */
    public String label() {
        return SimConfig.TURKISH_LABELS ? turkish : english;
    }
}
