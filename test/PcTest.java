import com.volkanyildiz.asistan.GoogleData;
import com.volkanyildiz.asistan.PcLink;
import com.volkanyildiz.asistan.Wake;

public class PcTest {
    static void eq(Object a, Object b) { if (a == null ? b != null : !a.equals(b)) throw new AssertionError(a + " != " + b); }
    static void pc(String said, String action, String value) {
        PcLink.Command c = PcLink.match(said);
        eq(c == null ? null : c.action + "|" + c.value, action == null ? null : action + "|" + value);
    }
    public static void main(String[] a) throws Exception {
        pc("Bilgisayarı kilitle.", "lock", "");
        pc("bilgisayarı dene", "ping", "");
        pc("bilgisayara kopyala Merhaba Dünya", "copy", "Merhaba Dünya");
        pc("bilgisayara toplantı 3'te kopyala", "copy", "toplantı 3'te");
        pc("bilgisayarda youtube.com aç", "open", "https://youtube.com");
        pc("bilgisayar nedir", null, null);
        eq(PcLink.local("192.168.1.5"), true);
        eq(PcLink.local("8.8.8.8"), false);
        eq(PcLink.local("192.168.1.5.evil.com"), false);
        eq(Wake.command("Yıldız saat kaç", false), null);
        eq(Wake.command("Yıldız, saat kaç", true), "saat kaç");
        eq(Wake.command("yıldız", true), "");
        eq(Wake.command("bu gece yıldız çok", true), null);
        eq(Wake.command("yıldızlar çok güzel", true), null);
        eq(Wake.command("hey yıldız saat kaç", true), "saat kaç");
        eq(GoogleData.ids("{\"messages\":[{\"id\":\"a1\"}]}").toString(), "[a1]");
        eq(GoogleData.ids("{}").size(), 0);
        eq(GoogleData.mail("{\"payload\":{\"headers\":[{\"name\":\"From\",\"value\":\"\\\"Ali\\\" <a@b.c>\"},{\"name\":\"Subject\",\"value\":\"Rapor\"}]}}"), "Ali: Rapor");
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Europe/Istanbul"));
        eq(GoogleData.events("{\"items\":[{\"summary\":\"Toplantı\",\"start\":{\"dateTime\":\"2027-01-02T09:30:00+03:00\"}},{\"start\":{\"date\":\"2027-01-02\"}}]}"),
                "\n09:30  Toplantı\nTüm gün  (başlıksız)");
        eq(GoogleData.problem(403, "{\"error\":{\"status\":\"PERMISSION_DENIED\",\"details\":[{\"reason\":\"SERVICE_DISABLED\"}]}}").startsWith("Bu API"), true);
        eq(GoogleData.problem(403, "{\"error\":{\"details\":[{\"reason\":\"ACCESS_TOKEN_SCOPE_INSUFFICIENT\"}]}}").startsWith("Google izni eksik"), true);
        eq(GoogleData.problem(401, "").startsWith("Google izni eksik"), true);
        eq(GoogleData.problem(503, "").contains("503"), true);
        System.out.println("bilgisayar, uyandırma ve google testleri geçti");
    }
}
