import com.volkanyildiz.asistan.Gemini;
import com.volkanyildiz.asistan.History;
import com.volkanyildiz.asistan.Markdown;
import com.volkanyildiz.asistan.VoiceLevel;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Yanıt biçimleme, konuşma gruplama, model adları ve ses gücü. */
public class MarkdownTest {
    static void same(Object want, Object got) { if (!want.equals(got)) throw new AssertionError("beklenen: " + want + "\ngelen: " + got); }

    static String kinds(String s) {
        StringBuilder b = new StringBuilder();
        for (Markdown.Block x : Markdown.parse(s)) b.append(x.kind);
        return b.toString();
    }

    static String spans(String s) {
        List<Markdown.Span> found = new ArrayList<Markdown.Span>();
        String text = Markdown.inline(s, found);
        StringBuilder b = new StringBuilder(text);
        for (Markdown.Span x : found) b.append("|").append(x.kind).append(':').append(text.substring(x.from, x.to));
        return b.toString();
    }

    public static void main(String[] a) throws Exception {
        same("0125", kinds("Giriş\n\n## Başlık\n- bir\n```java\nint x;\n```"));
        List<Markdown.Block> code = Markdown.parse("Bak:\n```python\ndef f():\n    return 1\n\n# son\n```\nbitti");
        same("def f():\n    return 1\n\n# son", code.get(1).text);
        same("python", code.get(1).label);
        same("bitti", code.get(2).text);
        same("yarım", Markdown.parse("```\nyarım").get(0).text);
        same("", Markdown.parse("```").get(0).text);
        same("7", kinds("| A | B |\n|---|:--|\n| 1 | 2 |"));
        same("[1, x|y]", Arrays.toString(Markdown.cells("| 1 | x\\|y |")));
        same("33", kinds("1. bir\n2) iki"));
        same("12", Markdown.parse("12. on iki").get(0).label);
        // İmden sonra boşluk yerine sekme gelebilir
        same("1", Markdown.parse("1)\tbkz. ek x").get(0).label);
        same("bkz. ek x", Markdown.parse("1)\tbkz. ek x").get(0).text);
        same("bir", Markdown.parse("1.\tbir").get(0).text);
        same("Başlık iki", Markdown.parse("##\tBaşlık iki").get(0).text);
        same("6", kinds("---"));
        same("4", kinds("> alıntı\n> devam"));
        same("bir\niki", Markdown.parse("bir\niki").get(0).text);

        same("kalın ve eğik|1:kalın|2:eğik", spans("**kalın** ve *eğik*"));
        same("5 * 3 * 2 = 30", spans("5 * 3 * 2 = 30"));
        same("**açık kaldı", spans("**açık kaldı"));
        same("a_b_c `", spans("a_b_c `"));
        same("x y|3:x", spans("`x` y"));
        same("site|4:site", spans("[site](https://ornek.com)"));
        same("[kötü](javascript:x)", spans("[kötü](javascript:x)"));
        same("Bak: https://ornek.com/a.|4:https://ornek.com/a", spans("Bak: https://ornek.com/a."));
        same("*yıldız*", spans("\\*yıldız\\*"));
        same("iç içe|2:içe|1:iç içe", spans("**iç *içe***"));

        StringBuilder t = new StringBuilder();
        String src = "// not\nint x = 42; String s = \"a//b\"; run(x);";
        for (Markdown.Span x : Markdown.tokens(src, "java")) t.append(x.kind).append(src, x.from, x.to).append(' ');
        same("3// not 1int 442 2\"a//b\" 5run ", t.toString());
        same(3, Markdown.tokens("# not", "python").get(0).kind);
        Markdown.tokens("\"kapanmayan", "js");
        Markdown.tokens("/* kapanmayan", "js");
        Markdown.tokens("'\\", "js");

        same("Başlık\nkalın söz\nKodu ekrana yazdım.\nson", Markdown.speakable("# Başlık\n**kalın** söz\n```js\na\n```\nson"));
        same("düz", Markdown.speakable("düz"));

        long m = 60000;
        same("[0, 0, 1, 2, 3, 2]", Arrays.toString(History.groups(new long[]{0, 5 * m, 90 * m, 91 * m, 92 * m, 93 * m}, new long[]{0, 0, 0, 7, 8, 7})));
        same("[0, 1, 0]", Arrays.toString(History.groups(new long[]{0, m, 2 * m}, new long[]{0, 9, 0})));
        same("kod yaz", History.title("Siz: kod\n yaz"));

        same("Gemini Flash", Gemini.label("gemini-flash-latest"));
        same("Gemini Flash-Lite", Gemini.label("gemini-flash-lite-latest"));
        same("Gemini 3.8 Flash", Gemini.label("gemini-3.8-flash"));
        same("[gemini-flash-latest]", Gemini.parseModels("{\"models\":[{\"name\":\"models/gemini-flash-latest\",\"supportedGenerationMethods\":[\"generateContent\"]},"
                + "{\"name\":\"models/gemini-x-tts\",\"supportedGenerationMethods\":[\"generateContent\"]},{\"name\":\"models/gemini-embedding-2\",\"supportedGenerationMethods\":[\"embedContent\"]},"
                + "{\"name\":\"models/other\"}]}").toString());

        byte[] pcm = new byte[1000 * 2 * 80 / 1000 * 8]; // 8 kHz, 80 ms: ilk yarı sessiz, ikinci yarı yüksek
        for (int i = pcm.length / 2; i < pcm.length; i += 2) pcm[i + 1] = 0x40;
        same(-1f, VoiceLevel.at(1000));
        VoiceLevel.begin("a", 8000, 2, 1);
        VoiceLevel.add("a", pcm);
        VoiceLevel.begin("b", 8000, 2, 1); // ikinci cümle birincisi çalmadan üretilir
        VoiceLevel.play("a", 1000);
        same(0f, VoiceLevel.at(1010));
        same(1f, VoiceLevel.at(1050));
        same(0f, VoiceLevel.at(2000));
        VoiceLevel.play("pause", 2000);
        same(0f, VoiceLevel.at(2010));
        VoiceLevel.stop();
        same(-1f, VoiceLevel.at(2020));
        System.out.println("markdown testleri geçti");
    }
}
