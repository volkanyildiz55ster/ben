import com.volkanyildiz.asistan.Sim;
public class SimTest {
    public static void main(String[] a) {
        for (int m = 0; m <= 4; m++) {
            Sim s = new Sim(m);
            s.step(.016f);
            s.size(1080, 1900);
            for (int i = 0; i < 6000; i++) {
                if (i % 7 == 0) s.burst(500, 500);
                s.step(.016f);
                if (s.list.size() > 1600) throw new AssertionError("çok fazla parçacık " + m);
            }
            for (Sim.P p : s.list)
                if (Float.isNaN(p.x) || Float.isNaN(p.y) || Float.isInfinite(p.y)) throw new AssertionError("NaN " + m);
        }
        System.out.println("sim testleri geçti");
    }
}
