/**
 * Bir tavuğun o anki durumunun değiştirilemez (immutable) fotoğrafı.
 * GUI bu fotoğrafı okur; böylece tavuk thread'leriyle yarışmadan (kilit tutmadan) çizim yapabilir.
 */
public final class ChickenView {
    public final int id;
    public final ChickenState state;
    public final int c, t, s;          // sabit parametreler
    public final int eaten;            // bu öğünde yenen süre (C çubuğu)
    public final int tokluk;          // kalan tokluk (T çubuğu)
    public final int aclik;           // kalan açlık süresi (S çubuğu)
    public final double percent;      // grafikteki yüzde (-100 ... +100)

    public ChickenView(int id, ChickenState state, int c, int t, int s,
                       int eaten, int tokluk, int aclik, double percent) {
        this.id = id;
        this.state = state;
        this.c = c;
        this.t = t;
        this.s = s;
        this.eaten = eaten;
        this.tokluk = tokluk;
        this.aclik = aclik;
        this.percent = percent;
    }
}
