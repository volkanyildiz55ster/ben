import com.volkanyildiz.asistan.Brain;
import com.volkanyildiz.asistan.Daily;
import java.util.*;

public class DailyTest {
    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }
    static void spend(String said, long cents, String kind, String note) {
        Daily.Spend s = Daily.spend(said);
        check(s != null, said);
        check(s.cents == cents && Daily.KINDS[s.kind].equals(kind) && s.note.equals(note), said + " -> " + s.cents + " " + Daily.KINDS[s.kind] + " '" + s.note + "'");
    }
    static void brain(String said, Brain.Type type) {
        Brain.Type got = Brain.handle(said).type;
        check(got == type, said + " -> " + got);
    }

    public static void main(String[] a) throws Exception {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Istanbul"));
        spend("Markete 450 lira verdim", 45000, "Market", "markete");
        spend("benzine 1.250,50 TL harcadım", 125050, "Ulaşım", "benzine");
        spend("kiraya 15 bin lira ödedim", 1500000, "Ev", "kiraya");
        spend("200 lira harcadım", 20000, "Diğer", "Diğer");
        check(Daily.spend("markete gittim") == null && Daily.spend("3 kilo elma") == null, "tutarsız");
        check(Daily.money(125050).equals("1.250,50 TL") && Daily.money(45000).equals("450 TL"), Daily.money(125050));
        check(Daily.spendText(new long[9], "Bu ay").contains("kayıtlı harcamanız yok"), "boş");
        long[] t = new long[9];
        t[0] = 100; t[2] = 500;
        check(Daily.spendText(t, "Bu ay").indexOf("Ulaşım") < Daily.spendText(t, "Bu ay").indexOf("Market"), "sıra");

        Calendar c = Calendar.getInstance();
        c.set(2027, Calendar.JANUARY, 1, 10, 0, 0);
        long now = c.getTimeInMillis();
        check(Daily.day(now) == 20270101, "gün");
        Set<Integer> done = new HashSet<Integer>(Arrays.asList(20261231, 20261230, 20261228));
        check(Daily.streak(done, 127, now) == 2, "bugün yapılmadı, seri sürer");
        done.add(20270101);
        check(Daily.streak(done, 127, now) == 3, "bugün dahil");
        // 29 Aralık 2026 Salı takip günü değilse boşluk seriyi bozmaz
        check(Daily.streak(done, 127 & ~(1 << 2), now) == 4, "takip dışı gün");
        List<String> names = Arrays.asList("tansiyon ilacı", "su içmek", "vitamin", "ilaç");
        check(Daily.match("tansiyon ilacımı aldım", names) == 0, "tansiyon");
        check(Daily.habitName("tansiyon ilacını").equals("tansiyon ilacı") && Daily.habitName("su içmeyi").equals("su içmek") && Daily.habitName("vitamini").equals("vitamini"), "takip adı");
        check(Daily.match("vitaminimi içtim", names) == 2, "vitamin");
        check(Daily.match("ilacımı aldım", names) == 3, "ilaç");
        check(Daily.match("ilacımı aldım", Arrays.asList("tansiyon ilacı")) == 0, "tek ilaç, kısaca söylendi");
        check(Daily.match("ilacımı aldım", Arrays.asList("tansiyon ilacı", "kalp ilacı")) == -2, "iki ilaç varsa sorulur");
        check(Daily.match("kalp ilacımı aldım", Arrays.asList("tansiyon ilacı")) == -1, "başka ilaç işaretlenmez");
        check(Daily.match("ekmek aldım", names) == -1, "ekmek");

        List<Daily.Routine> r = Daily.routines("");
        check(r.size() == 3 && Daily.routine("Günaydın Yıldız!", r) == r.get(0) && Daily.routine("iyi geceler", r) == r.get(1), "rutin adı");
        check(Daily.routine("günaydın de bana", r) == null, "benzer cümle");
        List<Daily.Routine> back = Daily.routines(Daily.routines(r));
        check(back.size() == 3 && back.get(1).steps.equals(r.get(1).steps), "kayıt");
        check(Daily.routines("[]").isEmpty(), "hepsi silinirse geri gelmez");
        for (Daily.Routine x : r) for (String s : x.steps) if (!s.startsWith("söyle "))
            check(Brain.handle(s).type != Brain.Type.AI && Brain.handle(s).type != Brain.Type.SAY, "hazır adım " + s + " " + Brain.handle(s).type);

        String json = "[{\"eventID\":\"1\",\"location\":\"Akhisar (Manisa)\",\"latitude\":\"38.9\",\"longitude\":\"27.8\",\"depth\":\"7\",\"magnitude\":\"3.6\",\"date\":\"2026-12-31T05:20:15\"},"
                + "{\"eventID\":\"2\",\"location\":\"Van\",\"latitude\":\"38.5\",\"longitude\":\"43.4\",\"depth\":\"5\",\"magnitude\":\"4.1\",\"date\":\"2026-12-31T06:00:00\"},{\"eventID\":\"bozuk\"}]";
        List<Daily.Quake> q = Daily.quakes(json, new double[]{41.01, 28.98});
        check(q.size() == 2 && q.get(0).id.equals("2"), "sıra ve bozuk kayıt");
        c.set(2026, Calendar.DECEMBER, 31, 8, 20, 15); // haberlerde yerel saat 08:20:15
        check(q.get(1).time / 1000 == c.getTimeInMillis() / 1000, "UTC");
        check(q.get(1).km > 200 && q.get(1).km < 300, "uzaklık " + q.get(1).km);
        check(Daily.near(q, 300, 3).size() == 1 && Daily.near(q, 300, 4).isEmpty() && Daily.near(Daily.quakes(json, null), 300, 3).size() == 2, "yakın");
        check(Daily.describe(q.get(1), q.get(1).time + 300000).startsWith("3,6 büyüklüğünde, Akhisar (Manisa), size 2"), Daily.describe(q.get(1), q.get(1).time));
        check(!Daily.quakeUrl(now, 24, 2.5).contains("lat"), "konum gönderilmez");

        brain("markete 450 lira verdim", Brain.Type.SPEND);
        brain("benzine 1.250,50 TL harcadım", Brain.Type.SPEND);
        brain("bu ay ne kadar harcadım", Brain.Type.SPEND_LIST);
        brain("harcamalarım", Brain.Type.SPEND_LIST);
        brain("her gün saat 9'da tansiyon ilacını takip et", Brain.Type.HABIT_ADD);
        brain("ilacımı aldım", Brain.Type.HABIT_DONE);
        brain("tansiyon ilacımı aldım", Brain.Type.HABIT_DONE);
        brain("su içtim", Brain.Type.HABIT_DONE);
        brain("not al: ekmek aldım", Brain.Type.NOTE_ADD);
        brain("alışkanlıklarım", Brain.Type.HABIT_LIST);
        brain("deprem oldu mu", Brain.Type.QUAKE);
        brain("son depremler", Brain.Type.QUAKE);
        brain("deprem nasıl oluşur", Brain.handle("yanardağ nasıl oluşur").type);
        brain("nöbetçi eczane", Brain.Type.PHARMACY);
        brain("en yakın nöbetçi eczane nerede", Brain.Type.PHARMACY);
        brain("odaklan", Brain.Type.FOCUS);
        check(Brain.handle("45 dakika odaklan").hour == 45 && Brain.handle("odak sayacı 30 dakika").hour == 30, "odak süresi");
        brain("odağı bitir", Brain.Type.FOCUS_STOP);
        brain("rutinlerim", Brain.Type.ROUTINE);
        brain("her gün 9'da ilaç hatırlat", Brain.Type.REMIND);
        brain("100 dolar kaç lira", Brain.handle("50 dolar kaç lira").type);
        System.out.println("günlük yaşam testleri geçti");
    }
}
