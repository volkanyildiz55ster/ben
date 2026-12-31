import com.volkanyildiz.asistan.Fx;

public class FxTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
    public static void main(String[] a) {
        check(Fx.NAMES.length == 28 && Fx.defaults().length == 28, "sayı");
        boolean[] all = new boolean[28];
        java.util.Arrays.fill(all, true);
        Fx.load(all);
        int running = 0;
        for (int i = 0; i < Fx.CONTINUOUS; i++) if (Fx.on(i)) running++;
        check(running == 4 && Fx.on(Fx.SCAN), "en fazla 4 sürekli");
        check(!Fx.mayEnable(Fx.defaults(), Fx.AURORA), "beşinci açılamaz");
        check(Fx.mayEnable(Fx.defaults(), Fx.STARS) && Fx.mayEnable(Fx.defaults(), Fx.DUST), "açılabilir");
        all[Fx.TILT] = false;
        Fx.load(all);
        check(!Fx.on(Fx.TILT), "tek tek kapatma");
        check(Fx.outcome("Not alındı.") == 1, "başarı");
        check(Fx.outcome("Hava durumu alınamadı.") == -1, "hata");
        check(Fx.outcome("Saat 12:00") == 0, "belirsiz");
        System.out.println("efekt testleri geçti");
    }
}
