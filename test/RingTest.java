import com.volkanyildiz.asistan.RingStore;
import java.util.Arrays;
import java.util.List;

public class RingTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    public static void main(String[] args) {
        List<String> a = RingStore.parse("a/x\nb/y\n\nbozuk\na/x\nc/z\n");
        check(a.equals(Arrays.asList("a/x", "b/y", "c/z")), "parse " + a);
        check(RingStore.parse(RingStore.join(a)).equals(a), "join");
        List<String> m = RingStore.merge(a, Arrays.asList("d/q", "c/z", "a/x"));
        check(m.equals(Arrays.asList("a/x", "c/z", "d/q")), "merge " + m);
        RingStore.move(m, 0, 2);
        check(m.equals(Arrays.asList("c/z", "d/q", "a/x")), "move " + m);
        RingStore.move(m, 5, 0);
        check(m.size() == 3, "move sınır");
        for (int count = 1; count <= 16; count++)
            for (float offset = -500; offset < 500; offset += 37)
                for (int i = 0; i < count; i++)
                    check(RingStore.slot(RingStore.angle(i, count, offset), count, offset) == i, "slot " + count + " " + i + " " + offset);
        check(Math.abs(RingStore.delta(170, -170) - 20) < .01f && Math.abs(RingStore.delta(-170, 170) + 20) < .01f, "delta");
        StringBuilder many = new StringBuilder();
        for (int i = 0; i < 30; i++) many.append("p").append(i).append("/c\n");
        check(RingStore.parse(many.toString()).size() == RingStore.MAX, "en fazla");
        System.out.println("halka testleri geçti");
    }
}
