import com.volkanyildiz.asistan.ReminderParser;
import java.util.Calendar;

public class ReminderTest {
    // 1 Ocak 2027 Cuma 10:00
    static final long NOW = at(2027, 1, 1, 10, 0);

    static long at(int y, int mo, int d, int h, int mi) {
        Calendar c = Calendar.getInstance();
        c.clear();
        c.set(y, mo - 1, d, h, mi);
        return c.getTimeInMillis();
    }

    static void eq(String in, long when, int days, String text) {
        ReminderParser.Result r = ReminderParser.parse(in, NOW);
        if (r == null || r.question != null || r.when != when || r.days != days || !r.text.equals(text))
            throw new AssertionError(in + " -> " + (r == null ? "null" : r.question != null ? r.question : ReminderParser.describe(r.when, r.days) + " [" + r.text + "]"));
    }

    static void asks(String in) {
        ReminderParser.Result r = ReminderParser.parse(in, NOW);
        if (r == null || r.question == null) throw new AssertionError("soru bekleniyordu: " + in);
    }

    public static void main(String[] args) {
        eq("Yarın 9'da beni uyar", at(2027, 1, 2, 9, 0), 0, "Hatırlatma");
        eq("20 dakika sonra fırını hatırlat", at(2027, 1, 1, 10, 20), 0, "fırını");
        eq("Her pazartesi 8'de spor", at(2027, 1, 4, 8, 0), 2, "spor");
        eq("saat 18:00 ilaç hatırlat", at(2027, 1, 1, 18, 0), 0, "ilaç");
        eq("yarım saat sonra çayı hatırlat", at(2027, 1, 1, 10, 30), 0, "çayı");
        eq("iki saat sonra annemi aramayı hatırlat", at(2027, 1, 1, 12, 0), 0, "annemi aramayı");
        eq("akşam 8'de maçı hatırlat", at(2027, 1, 1, 20, 0), 0, "maçı");
        eq("her gün 22.30'da ilaç hatırlat", at(2027, 1, 1, 22, 30), 127, "ilaç");
        eq("her sabah 8'de su içmeyi hatırlat", at(2027, 1, 2, 8, 0), 127, "su içmeyi");
        eq("hafta içi 7 buçukta uyar beni", at(2027, 1, 4, 7, 30), 62, "Hatırlatma");
        eq("cumartesi 11'de 2 ekmek almayı hatırlat", at(2027, 1, 2, 11, 0), 0, "2 ekmek almayı");
        eq("pazar günü 14:00'te kahvaltıyı hatırlat", at(2027, 1, 3, 14, 0), 0, "kahvaltıyı");
        eq("cuma 9'da raporu hatırlat", at(2027, 1, 8, 9, 0), 0, "raporu");
        asks("9'da hatırlat");
        asks("yarın 5'te hatırlat");
        asks("yarın beni uyar");
        asks("bana faturayı hatırlat");
        eq("yarın beni uyar 9'da", at(2027, 1, 2, 9, 0), 0, "Hatırlatma");
        eq("yarın 5'te hatırlat akşam", at(2027, 1, 2, 17, 0), 0, "Hatırlatma");
        if (ReminderParser.parse("5 Mart'ta vergiyi hatırlat", NOW) != null) throw new AssertionError("tarih yapay zekâya gitmeli");
        if (!ReminderParser.isAnswer("akşam") || !ReminderParser.isAnswer("9'da") || ReminderParser.isAnswer("hava nasıl")) throw new AssertionError("yanıt");
        ReminderParser.Result a = ReminderParser.fromAi("```json\n{\"zaman\":\"2027-03-05 09:00\",\"gunler\":[],\"metin\":\"vergi\",\"eminim\":true}\n```", NOW);
        if (a.question != null || a.when != at(2027, 3, 5, 9, 0)) throw new AssertionError("yapay zekâ");
        if (ReminderParser.fromAi("{\"eminim\":false,\"soru\":\"Hangi gün?\"}", NOW).question == null
                || ReminderParser.fromAi("bilmiyorum", NOW).question == null
                || ReminderParser.fromAi("{\"zaman\":\"2020-01-01 09:00\",\"eminim\":true}", NOW).question == null) throw new AssertionError("yapay zekâ soru");
        if (ReminderParser.next(at(2027, 1, 4, 8, 0), 8, 0, 2) != at(2027, 1, 11, 8, 0)) throw new AssertionError("tekrar");
        System.out.println("hatırlatıcı testleri geçti");
    }
}
