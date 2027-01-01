import com.volkanyildiz.asistan.Actions;
import com.volkanyildiz.asistan.Brain;
import com.volkanyildiz.asistan.ReminderParser;
import com.volkanyildiz.asistan.Gemini;
import com.sun.net.httpserver.*;
import java.net.InetSocketAddress;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** Gemini'nin seçtiği eylemlerin çözümlenmesi, onay kuralı ve istek/yanıt biçimi. */
public class ActionsTest {
    static final long NOW = ReminderTest.at(2027, 1, 1, 10, 0);

    static Actions.Call call(String name, String args) throws Exception {
        return Actions.resolve(name, new JSONObject(args), NOW);
    }

    static void check(boolean ok, String what) { if (!ok) throw new AssertionError(what); }

    static void eq(String name, String args, Brain.Type type, String text, int hour, int minute) throws Exception {
        Actions.Call c = call(name, args);
        check(c.problem == null && c.reply != null, name + " " + args + " -> " + c.problem);
        check(c.reply.type == type && c.reply.hour == hour && c.reply.minute == minute && (text == null || text.equals(c.reply.text)),
                name + " -> " + c.reply.type + " [" + c.reply.text + "] " + c.reply.hour + ":" + c.reply.minute);
    }

    static void bad(String name, String args) throws Exception {
        Actions.Call c = call(name, args);
        check(c.problem != null && c.reply == null && c.reminder == null && c.home == null && c.pc == null, "reddedilmeliydi: " + name + " " + args);
    }

    static JSONObject declaration(JSONArray tools, String name) throws Exception {
        JSONArray list = tools.getJSONObject(0).getJSONArray("functionDeclarations");
        for (int i = 0; i < list.length(); i++) if (list.getJSONObject(i).getString("name").equals(name)) return list.getJSONObject(i);
        return null;
    }

    static void mapping() throws Exception {
        eq("saati_soyle", "{}", Brain.Type.TIME, null, 0, 0);
        eq("alarm_kur", "{\"saat\":7,\"dakika\":30}", Brain.Type.ALARM, null, 7, 30);
        eq("alarm_kur", "{\"saat\":7.0}", Brain.Type.ALARM, null, 7, 0);
        eq("zamanlayici_kur", "{\"saniye\":300}", Brain.Type.TIMER, null, 300, 0);
        eq("fener", "{\"acik\":true}", Brain.Type.TORCH_ON, null, 0, 0);
        eq("fener", "{\"acik\":false}", Brain.Type.TORCH_OFF, null, 0, 0);
        eq("hava_durumu", "{\"sehir\":\"İzmir\",\"bolum\":\"gunluk\"}", Brain.Type.WEATHER, "izmir", 2, 0);
        eq("hava_durumu", "{}", Brain.Type.WEATHER, "", 0, 0);
        eq("not_ekle", "{\"metin\":\"Süt, Ekmek al\"}", Brain.Type.NOTE_ADD, "Süt, Ekmek al", 0, 0);
        eq("ses_ayarla", "{\"yon\":\"kis\"}", Brain.Type.VOLUME, null, -1, 0);
        eq("muzik", "{\"islem\":\"sonraki\"}", Brain.Type.MEDIA, null, 2, 0);
        eq("tema_degistir", "{\"tema\":\"mor\"}", Brain.Type.THEME, null, 2, 0);
        eq("tema_degistir", "{}", Brain.Type.THEME, null, -1, 0);
        eq("asistan_modeli", "{\"model\":\"titan\"}", Brain.Type.PERSONA, null, 9, 0);
        eq("takvimi_oku", "{\"gun\":\"yarin\"}", Brain.Type.AGENDA, null, 1, 0);
        eq("doviz_kuru", "{\"birim\":\"usd\",\"miktar\":100}", Brain.Type.MONEY, "usd 100", 0, 0);
        eq("doviz_kuru", "{\"birim\":\"gold\"}", Brain.Type.MONEY, "gold 1", 0, 0);
        eq("uygulama_ac", "{\"ad\":\"WhatsApp\"}", Brain.Type.APP, "whatsapp", 0, 0);
        eq("mesaj_hazirla", "{\"kisi\":\"Ahmet\\nx\",\"metin\":\"Geç kalacağım\"}", Brain.Type.MESSAGE, "Ahmet x\nGeç kalacağım", 0, 0);
        eq("numara_ara", "{\"numara\":\"0532 111 22 33\"}", Brain.Type.DIAL, "05321112233", 0, 0);

        Actions.Call r = call("hatirlatici_kur", "{\"metin\":\"ilaç\",\"zaman\":\"2027-01-02 09:00\"}");
        check(r.reminder != null && r.reminder.when == ReminderTest.at(2027, 1, 2, 9, 0) && r.reminder.text.equals("ilaç"), "hatırlatıcı");
        r = call("hatirlatici_kur", "{\"metin\":\"spor\",\"zaman\":\"2027-01-04 08:00\",\"gunler\":[1]}");
        check(r.reminder.days == 2, "haftalık tekrar");
        Actions.Call past = call("hatirlatici_kur", "{\"metin\":\"ilaç\",\"zaman\":\"2026-12-01 09:00\"}");
        check(past.reminder != null && past.reminder.question != null, "geçmiş zaman sorulmalı");

        Actions.Call e = call("takvime_ekle", "{\"baslik\":\"Diş hekimi\",\"zaman\":\"2027-01-15 14:30\"}");
        check(e.reply.type == Brain.Type.ADD_EVENT && e.reply.text.equals("Diş hekimi") && e.when == ReminderTest.at(2027, 1, 15, 14, 30), "etkinlik");
        check(call("takvime_ekle", "{\"baslik\":\"Tatil\"}").when == -1, "zamansız etkinlik");
    }

    static void rejects() throws Exception {
        bad("telefonu_sifirla", "{}");
        bad("alarm_kur", "{}");
        bad("alarm_kur", "{\"saat\":24}");
        bad("alarm_kur", "{\"saat\":7,\"dakika\":75}");
        bad("zamanlayici_kur", "{\"saniye\":0}");
        bad("zamanlayici_kur", "{\"saniye\":90000}");
        bad("fener", "{}");
        bad("not_ekle", "{\"metin\":\"  \"}");
        bad("numara_ara", "{\"numara\":\"*#06#\"}");
        bad("numara_ara", "{\"numara\":\"annem\"}");
        bad("kisi_ara", "{}");
        bad("ses_ayarla", "{\"yon\":\"sonsuz\"}");
        bad("doviz_kuru", "{\"birim\":\"btc\"}");
        bad("takvime_ekle", "{\"baslik\":\"X\",\"zaman\":\"yarın\"}");
        bad("bilgisayar", "{\"islem\":\"ac\",\"deger\":\"file:///etc/passwd\"}");
        bad("bilgisayar", "{\"islem\":\"sil\"}");
        bad("akilli_ev", "{\"cihaz\":\"salon ışığı\"}");
        check(Actions.resolve("alarm_kur", null, NOW).problem != null, "args yok");
    }

    /** Mesaj, arama, silme ve konum paylaşma onaysız çalışmamalı; diğerleri sormamalı. */
    static void confirmation() throws Exception {
        String[][] risky = {{"mesaj_hazirla", "{\"kisi\":\"Ahmet\",\"metin\":\"Geç kalacağım\"}", "Geç kalacağım"},
                {"kisi_ara", "{\"kisi\":\"Ahmet\"}", "Ahmet"}, {"numara_ara", "{\"numara\":\"05321112233\"}", "05321112233"},
                {"notlari_sil", "{}", "not"}, {"alisveris_listesini_sil", "{}", "liste"}, {"konum", "{\"paylas\":true}", "Konum"}};
        for (String[] r : risky) {
            String q = call(r[0], r[1]).confirm;
            check(q != null && q.contains(r[2]), r[0] + " onay sormalı: " + q);
        }
        for (String[] r : new String[][]{{"konum", "{}"}, {"notlari_oku", "{}"}, {"alarm_kur", "{\"saat\":7}"}, {"fener", "{\"acik\":true}"},
                {"alisveris_listesine_ekle", "{\"urun\":\"süt\"}"}})
            check(call(r[0], r[1]).confirm == null, r[0] + " onay sormamalı");
    }

    static void devices() throws Exception {
        Actions.Call c = call("akilli_ev", "{\"cihaz\":\"Salon ışığı\",\"acik\":false}");
        check("Salon ışığı kapat".equals(c.home), "ev " + c.home);
        c = call("bilgisayar", "{\"islem\":\"kilitle\"}");
        check(c.pc != null && c.pc.action.equals("lock"), "pc kilit");
        c = call("bilgisayar", "{\"islem\":\"ac\",\"deger\":\"https://example.com/a\"}");
        check(c.pc != null && c.pc.value.equals("https://example.com/a"), "pc aç");
        c = call("bilgisayar", "{\"islem\":\"kopyala\",\"deger\":\"Merhaba\"}");
        check(c.pc != null && c.pc.action.equals("copy") && c.pc.value.equals("Merhaba"), "pc kopyala");
    }

    /** Bildirilen her eylem çözülebilmeli; ev ve bilgisayar yalnızca kuruluysa bildirilmeli. */
    static void declarations() throws Exception {
        JSONArray tools = Actions.tools(true, true);
        JSONArray list = tools.getJSONObject(0).getJSONArray("functionDeclarations");
        Set<String> names = new HashSet<String>();
        for (int i = 0; i < list.length(); i++) {
            JSONObject d = list.getJSONObject(i);
            String name = d.getString("name");
            check(name.matches("[a-z_]{3,64}") && names.add(name), "ad " + name);
            check(d.getString("description").length() > 10, "açıklama " + name);
            JSONObject args = new JSONObject();
            JSONObject schema = d.optJSONObject("parameters");
            if (schema != null) {
                JSONObject props = schema.getJSONObject("properties");
                for (Iterator<?> k = props.keys(); k.hasNext();) {
                    String key = (String) k.next();
                    JSONObject p = props.getJSONObject(key);
                    String type = p.getString("type");
                    if (p.optJSONArray("enum") != null) args.put(key, p.getJSONArray("enum").getString(0));
                    else if (type.equals("integer") || type.equals("number")) args.put(key, 5);
                    else if (type.equals("boolean")) args.put(key, true);
                    else if (type.equals("array")) args.put(key, new JSONArray().put(1));
                    else args.put(key, key.equals("zaman") ? "2027-02-01 10:00" : key.equals("numara") ? "05321112233" : "deneme");
                }
                JSONArray required = schema.optJSONArray("required");
                for (int j = 0; required != null && j < required.length(); j++) check(props.has(required.getString(j)), name + " required");
            }
            Actions.Call c = Actions.resolve(name, args, NOW);
            check(c.problem == null, name + " çözülemedi: " + c.problem);
        }
        check(declaration(Actions.tools(false, false), "akilli_ev") == null && declaration(Actions.tools(false, false), "bilgisayar") == null, "kapalıyken bildirilmemeli");
        // Brain'deki her eylemin bir karşılığı var
        Set<Brain.Type> covered = EnumSet.of(Brain.Type.SAY, Brain.Type.AI, Brain.Type.SMALLTALK, Brain.Type.REMIND);
        for (String n : names) for (String extra : new String[]{"{\"acik\":true,\"adres\":1}", "{\"acik\":false}"}) {
            JSONObject args = new JSONObject("{\"saat\":7,\"saniye\":5,\"metin\":\"a\",\"kisi\":\"a\",\"numara\":\"05321112233\",\"urun\":\"a\",\"sorgu\":\"a\",\"yer\":\"a\",\"ad\":\"a\",\"baslik\":\"a\",\"birim\":\"usd\",\"tutar\":450,\"aciklama\":\"market\"}");
            args.put("acik", extra.contains("true"));
            if (n.equals("ses_ayarla")) args.put("yon", "ac");
            if (n.equals("konusma_hizi")) args.put("yon", "hizli");
            if (n.equals("muzik")) args.put("islem", "oynat");
            Actions.Call c = Actions.resolve(n, args, NOW);
            if (c.reply != null) covered.add(c.reply.type);
        }
        Set<Brain.Type> missing = EnumSet.complementOf(EnumSet.copyOf(covered));
        check(missing.isEmpty(), "karşılığı olmayan eylemler: " + missing);
    }

    static String json(String parts) { return "{\"candidates\":[{\"content\":{\"parts\":[" + parts + "]}}]}"; }

    static void network() throws Exception {
        final List<String> bodies = new ArrayList<String>();
        final String[] answer = {""};
        final int[] toolStatus = {200}, plainStatus = {200};
        HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        s.createContext("/", new HttpHandler() {
            public void handle(HttpExchange x) throws java.io.IOException {
                String body = new String(x.getRequestBody().readAllBytes(), "UTF-8");
                bodies.add(body);
                boolean tools = body.contains("functionDeclarations");
                byte[] r = (tools ? answer[0] : json("{\"text\":\"düz\"}")).getBytes("UTF-8");
                x.sendResponseHeaders(tools ? toolStatus[0] : plainStatus[0], r.length);
                x.getResponseBody().write(r);
                x.close();
            }
        });
        s.start();
        try {
            String base = "http://127.0.0.1:" + s.getAddress().getPort() + "/";
            List<String[]> t = new ArrayList<String[]>();
            t.add(new String[]{"user", "beni yedi buçukta uyandır"});
            JSONArray tools = Actions.tools(false, false);
            String note = Actions.instruction(NOW);
            answer[0] = json("{\"thought\":true,\"text\":\"düşünce\"},{\"text\":\"Kuruyorum\"},{\"functionCall\":{\"name\":\"alarm_kur\",\"args\":{\"saat\":7,\"dakika\":30}},\"thoughtSignature\":\"abc\"}");
            Gemini.Answer a = Gemini.decide(base, "k", "m-1", t, tools, note);
            check("alarm_kur".equals(a.action) && a.args.getInt("dakika") == 30 && a.others == 0, "çağrı");
            JSONObject sent = new JSONObject(bodies.get(0));
            check(sent.getJSONArray("tools").getJSONObject(0).getJSONArray("functionDeclarations").length() > 30, "araçlar gitmedi");
            check(sent.getJSONObject("system_instruction").toString().contains("2027-01-01 10:00"), "şimdiki zaman gitmedi");
            answer[0] = json("{\"functionCall\":{\"name\":\"fener\",\"args\":{\"acik\":true}}},{\"functionCall\":{\"name\":\"pil_durumu\"}}");
            a = Gemini.decide(base, "k", "m-1", t, tools, note);
            check("fener".equals(a.action) && a.others == 1, "birden çok çağrı");
            answer[0] = json("{\"functionCall\":{\"name\":\"pil_durumu\"}}");
            a = Gemini.decide(base, "k", "m-1", t, tools, note);
            check("pil_durumu".equals(a.action) && a.args != null, "argümansız çağrı");
            answer[0] = json("{\"text\":\"Selam\"}");
            a = Gemini.decide(base, "k", "m-1", t, tools, note);
            check(a.action == null && "Selam".equals(a.text), "metin yanıtı");
            // Eylem desteklemeyen model (400): sohbet bozulmaz, araçsız yeniden denenir
            toolStatus[0] = 400;
            bodies.clear();
            a = Gemini.decide(base, "k", "m-1", t, tools, note);
            check(a.action == null && "düz".equals(a.text) && bodies.size() == 2 && !bodies.get(1).contains("2027-01-01"), "araçsız deneme");
            plainStatus[0] = 400;
            try { Gemini.decide(base, "k", "m-1", t, tools, note); throw new AssertionError("hata beklenirdi"); }
            catch (Gemini.ApiException e) { check(e.getMessage().contains("anahtarı"), e.getMessage()); }
            plainStatus[0] = 200;
            bodies.clear();
            Gemini.ask(base, "k", "m-1", t, null);
            check(!bodies.get(0).contains("functionDeclarations"), "ask araç göndermemeli");
        } finally { s.stop(0); }
    }

    /** Eksik bilgili sabit kalıplar yapay zekâya devredilebilsin diye işaretlenir. */
    static void unclear() {
        for (String s : new String[]{"alarmı yedi buçuğa kur", "zamanlayıcı kur"}) check(Brain.handle(s).unclear, s);
        for (String s : new String[]{"alarm kur 7 30", "zar at", "yardım", "3 + 4"}) check(!Brain.handle(s).unclear, s);
    }

    public static void main(String[] a) throws Exception {
        mapping();
        rejects();
        confirmation();
        devices();
        declarations();
        network();
        unclear();
        System.out.println("eylem testleri geçti");
    }
}
