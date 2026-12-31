import com.volkanyildiz.asistan.Gemini;
import com.sun.net.httpserver.*;
import java.net.InetSocketAddress;
import java.util.*;
public class GeminiTest {
    public static void main(String[] a) throws Exception {
        String dns = Gemini.explain(new java.net.UnknownHostException("generativelanguage.googleapis.com"), "gizli");
        if (!dns.contains("DNS") || !dns.contains("UnknownHostException")) throw new AssertionError(dns);
        if (!Gemini.explain(new java.net.SocketTimeoutException("timeout"), "k").contains("zaman aşımı")) throw new AssertionError("timeout");
        if (!Gemini.explain(new javax.net.ssl.SSLHandshakeException("x"), "k").contains("Güvenli")) throw new AssertionError("ssl");
        if (!Gemini.explain(new java.net.SocketException("socket failed: EPERM"), "k").contains("engelliyor")) throw new AssertionError("eperm");
        if (Gemini.explain(new RuntimeException("başlık gizli"), "gizli").contains("gizli")) throw new AssertionError("anahtar sızdı");

        final String[] seen = new String[3];
        final int[] status = {200};
        HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        s.createContext("/", new HttpHandler() {
            public void handle(HttpExchange x) throws java.io.IOException {
                seen[0] = x.getRequestURI().toString();
                seen[1] = x.getRequestHeaders().getFirst("x-goog-api-key");
                seen[2] = new String(x.getRequestBody().readAllBytes(), "UTF-8");
                byte[] r = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"gizli\",\"thought\":true},{\"text\":\"**Selam** Volkan\"}]}}]}".getBytes("UTF-8");
                x.sendResponseHeaders(status[0], r.length);
                x.getResponseBody().write(r);
                x.close();
            }
        });
        s.start();
        String base = "http://127.0.0.1:" + s.getAddress().getPort() + "/";
        List<String[]> t = new ArrayList<String[]>();
        t.add(new String[]{"user", "merhaba"});
        String out = Gemini.ask(base, "test-key", "m-1", t, "QUJD");
        if (!out.equals("Selam Volkan")) throw new AssertionError(out);
        if (!seen[0].equals("/m-1:generateContent") || !seen[1].equals("test-key")) throw new AssertionError("istek");
        if (!seen[2].contains("inline_data") || !seen[2].contains("system_instruction")) throw new AssertionError(seen[2]);
        status[0] = 429;
        try { Gemini.ask(base, "test-key", "m-1", t, null); throw new AssertionError("hata beklenirdi"); }
        catch (Gemini.ApiException e) { if (!e.getMessage().startsWith("Kullanım")) throw new AssertionError(e.getMessage()); }
        // 503: aynı model bir kez daha, sonra yedek model
        final List<String> paths = new ArrayList<String>();
        s.removeContext("/");
        s.createContext("/", new HttpHandler() {
            public void handle(HttpExchange x) throws java.io.IOException {
                String path = x.getRequestURI().getPath();
                paths.add(path);
                x.getRequestBody().readAllBytes();
                byte[] r = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"yedek\"}]}}]}".getBytes("UTF-8");
                x.sendResponseHeaders(path.startsWith("/" + Gemini.FALLBACK_MODEL) ? 200 : 503, r.length);
                x.getResponseBody().write(r);
                x.close();
            }
        });
        if (!Gemini.ask(base, "test-key", "m-1", t, null).equals("yedek")) throw new AssertionError("yedek");
        if (paths.size() != 3 || !paths.get(1).equals("/m-1:generateContent")) throw new AssertionError(paths.toString());
        paths.clear();
        s.removeContext("/");
        s.createContext("/", new HttpHandler() {
            public void handle(HttpExchange x) throws java.io.IOException {
                paths.add(x.getRequestURI().getPath());
                x.getRequestBody().readAllBytes();
                x.sendResponseHeaders(paths.size() < 3 ? 503 : 404, -1);
                x.close();
            }
        });
        try { Gemini.ask(base, "test-key", "m-1", t, null); throw new AssertionError("hata beklenirdi"); }
        catch (Gemini.ApiException e) { if (!e.getMessage().contains("yoğun")) throw new AssertionError(e.getMessage()); }
        // 429: aynı modeli yinelemeden yedeğe geç; yedek de doluysa Google'ın açıklamasını göster
        paths.clear();
        s.removeContext("/");
        final int[] fallback = {200};
        s.createContext("/", new HttpHandler() {
            public void handle(HttpExchange x) throws java.io.IOException {
                String path = x.getRequestURI().getPath();
                paths.add(path);
                x.getRequestBody().readAllBytes();
                int c = path.startsWith("/" + Gemini.FALLBACK_MODEL) ? fallback[0] : 429;
                byte[] r = (c == 200 ? "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"yedek\"}]}}]}"
                        : "{\"error\":{\"message\":\"Quota exceeded, limit: 20 test-key\"}}").getBytes("UTF-8");
                x.sendResponseHeaders(c, r.length);
                x.getResponseBody().write(r);
                x.close();
            }
        });
        if (!Gemini.ask(base, "test-key", "m-1", t, null).equals("yedek") || paths.size() != 2) throw new AssertionError(paths.toString());
        fallback[0] = 429;
        try { Gemini.ask(base, "test-key", "m-1", t, null); throw new AssertionError("hata beklenirdi"); }
        catch (Gemini.ApiException e) {
            if (!e.getMessage().contains("limit: 20") || e.getMessage().contains("test-key")) throw new AssertionError(e.getMessage());
        }
        s.stop(0);
        System.out.println("gemini testleri geçti");
    }
}
