package com.volkanyildiz.asistan;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Yapay zekâ yanıtındaki Markdown'ı bloklara ve biçim aralıklarına ayırır. Android'e bağımlı değildir, ayrı test edilir. */
public final class Markdown {
    public static final int TEXT = 0, HEAD = 1, BULLET = 2, NUMBER = 3, QUOTE = 4, CODE = 5, RULE = 6, TABLE = 7;
    public static final int BOLD = 1, ITALIC = 2, MONO = 3, LINK = 4, STRIKE = 5;
    public static final int KEYWORD = 1, STRING = 2, COMMENT = 3, DIGIT = 4, CALL = 5;

    /** level: başlık düzeyi ya da liste girintisi; label: kodun dili ya da liste numarası. */
    public static final class Block {
        public final int kind, level;
        public final String text, label;
        Block(int kind, int level, String text, String label) {
            this.kind = kind;
            this.level = level;
            this.text = text;
            this.label = label;
        }
    }

    public static final class Span {
        public final int from, to, kind;
        public final String url;
        Span(int from, int to, int kind, String url) {
            this.from = from;
            this.to = to;
            this.kind = kind;
            this.url = url;
        }
    }

    public static List<Block> parse(String source) {
        List<Block> out = new ArrayList<Block>();
        String[] lines = source.replace("\r", "").split("\n", -1);
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i], s = line.trim();
            if (s.startsWith("```") || s.startsWith("~~~")) {
                flush(text, out);
                String fence = s.substring(0, 3), label = s.substring(3).trim();
                int indent = line.indexOf(fence);
                StringBuilder code = new StringBuilder();
                // Yanıt yarım kaldıysa kapanmamış blok da kod sayılır
                for (i++; i < lines.length && !lines[i].trim().equals(fence); i++) {
                    String row = lines[i];
                    int cut = 0;
                    while (cut < indent && cut < row.length() && row.charAt(cut) == ' ') cut++;
                    code.append(row.substring(cut)).append('\n');
                }
                out.add(new Block(CODE, 0, code.length() == 0 ? "" : code.substring(0, code.length() - 1), label.split("[\\s{]")[0]));
                continue;
            }
            if (s.isEmpty()) { flush(text, out); continue; }
            if (s.matches("(-\\s?){3,}|(\\*\\s?){3,}|_{3,}")) { flush(text, out); out.add(new Block(RULE, 0, "", "")); continue; }
            if (s.matches("#{1,6}\\s+.*")) {
                flush(text, out);
                int level = 0;
                while (s.charAt(level) == '#') level++;
                out.add(new Block(HEAD, level, s.substring(level).replaceFirst("\\s#+$", "").trim(), ""));
                continue;
            }
            if (s.startsWith("|") && i + 1 < lines.length && lines[i + 1].trim().matches("\\|?\\s*:?-{2,}.*") && lines[i + 1].contains("|")) {
                flush(text, out);
                StringBuilder table = new StringBuilder(s);
                for (i += 2; i < lines.length && lines[i].trim().startsWith("|"); i++) table.append('\n').append(lines[i].trim());
                i--;
                out.add(new Block(TABLE, 0, table.toString(), ""));
                continue;
            }
            int level = Math.min(3, (line.length() - line.replaceFirst("^\\s+", "").length()) / 2);
            if (s.matches("[-*+•]\\s+.*")) { flush(text, out); out.add(new Block(BULLET, level, s.substring(1).trim(), "")); continue; }
            if (s.matches("\\d{1,3}[.)]\\s+.*")) {
                flush(text, out);
                int end = 0;
                while (Character.isDigit(s.charAt(end))) end++; // ayraç rakamların hemen ardındadır
                out.add(new Block(NUMBER, level, s.substring(end + 1).trim(), s.substring(0, end)));
                continue;
            }
            if (s.startsWith(">")) {
                flush(text, out);
                StringBuilder quote = new StringBuilder(s.substring(1).trim());
                while (i + 1 < lines.length && lines[i + 1].trim().startsWith(">")) quote.append('\n').append(lines[++i].trim().substring(1).trim());
                out.add(new Block(QUOTE, 0, quote.toString(), ""));
                continue;
            }
            if (text.length() > 0) text.append('\n');
            text.append(s);
        }
        flush(text, out);
        return out;
    }

    private static void flush(StringBuilder text, List<Block> out) {
        if (text.length() == 0) return;
        out.add(new Block(TEXT, 0, text.toString(), ""));
        text.setLength(0);
    }

    /** Tablo satırının hücreleri. */
    public static String[] cells(String row) {
        String s = row.trim();
        if (s.startsWith("|")) s = s.substring(1);
        if (s.endsWith("|")) s = s.substring(0, s.length() - 1);
        String[] out = s.split("(?<!\\\\)\\|", -1);
        for (int i = 0; i < out.length; i++) out[i] = out[i].replace("\\|", "|").trim();
        return out;
    }

    /** İşaretleri atılmış metni döner, biçim aralıklarını spans'e yazar. */
    public static String inline(String s, List<Span> spans) {
        StringBuilder out = new StringBuilder();
        inline(s, 0, s.length(), out, spans);
        return out.toString();
    }

    private static void inline(String s, int from, int end, StringBuilder out, List<Span> spans) {
        for (int i = from; i < end; i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < end && "\\`*_{}[]()#+-.!|~>".indexOf(s.charAt(i + 1)) >= 0) { out.append(s.charAt(++i)); continue; }
            if (c == '`') {
                int close = s.indexOf('`', i + 1);
                if (close > i + 1 && close < end) {
                    int at = out.length();
                    out.append(s, i + 1, close);
                    spans.add(new Span(at, out.length(), MONO, ""));
                    i = close;
                    continue;
                }
            }
            String mark = s.startsWith("**", i) ? "**" : s.startsWith("__", i) ? "__" : s.startsWith("~~", i) ? "~~" : c == '*' ? "*" : null;
            if (mark != null) {
                int start = i + mark.length(), close = close(s, mark, start, end);
                if (close > 0) {
                    int at = out.length();
                    inline(s, start, close, out, spans);
                    spans.add(new Span(at, out.length(), mark.equals("*") ? ITALIC : mark.equals("~~") ? STRIKE : BOLD, ""));
                    i = close + mark.length() - 1;
                    continue;
                }
                if (mark.length() == 2) { out.append(mark); i++; continue; }
            }
            if (c == '[') {
                int mid = s.indexOf("](", i), close = mid < 0 ? -1 : s.indexOf(')', mid);
                if (mid > i + 1 && close > 0 && close < end && s.substring(mid + 2, close).matches("https?://\\S+")) {
                    int at = out.length();
                    inline(s, i + 1, mid, out, spans);
                    spans.add(new Span(at, out.length(), LINK, s.substring(mid + 2, close)));
                    i = close;
                    continue;
                }
            }
            if (c == 'h' && (i == from || !Character.isLetterOrDigit(s.charAt(i - 1))) && (s.startsWith("https://", i) || s.startsWith("http://", i))) {
                int stop = i;
                while (stop < end && !Character.isWhitespace(s.charAt(stop)) && "<>\"*`".indexOf(s.charAt(stop)) < 0) stop++;
                while (stop > i && ".,;:!?)]".indexOf(s.charAt(stop - 1)) >= 0) stop--;
                if (stop - i > 10) {
                    int at = out.length();
                    out.append(s, i, stop);
                    spans.add(new Span(at, out.length(), LINK, s.substring(i, stop)));
                    i = stop - 1;
                    continue;
                }
            }
            out.append(c);
        }
    }

    /** İşaretin kapanışı; "5 * 3 * 2" gibi boşlukla ayrılan yıldızlar biçim sayılmaz. */
    private static int close(String s, String mark, int start, int end) {
        if (start >= end || Character.isWhitespace(s.charAt(start))) return -1;
        for (int i = start + 1; i + mark.length() <= end; i++) {
            if (!s.startsWith(mark, i) || Character.isWhitespace(s.charAt(i - 1))) continue;
            if (mark.equals("*") && i + 1 < end && s.charAt(i + 1) == '*') { i++; continue; }
            if (mark.equals("**") && s.startsWith("***", i)) i++; // "***": önce içteki eğik yazı kapanır
            return i;
        }
        return -1;
    }

    private static final Set<String> WORDS = new HashSet<String>(Arrays.asList(("abstract and as assert async await begin bool boolean break byte case catch char class "
            + "const constructor continue data def default del delete do done double elif else elseif end enum except export extends false fi final finally float fn for "
            + "foreach from fun func function global goto if implements import in include instanceof int interface internal is lambda let long match mod mut namespace new nil "
            + "not null object of or override package pass private protected pub public raise readonly record return self short signed sizeof static string struct super "
            + "switch synchronized template then this throw throws trait true try type typedef typeof undefined union unless unsigned use using val var virtual void "
            + "volatile when where while with yield None True False select insert update create table join left right inner outer group order by limit into values set "
            + "drop alter primary key distinct having on echo").split(" ")));

    /** Kodun renklendirilecek parçaları; sık kullanılan dillerin ortak kurallarına göre. */
    public static List<Span> tokens(String code, String language) {
        List<Span> out = new ArrayList<Span>();
        String lang = language.toLowerCase(java.util.Locale.ROOT);
        boolean sql = lang.contains("sql"), markup = lang.matches("html|xml|svg|vue"), dash = sql || lang.equals("lua");
        boolean hash = lang.matches("py|python|sh|bash|shell|zsh|yaml|yml|rb|ruby|r|toml|perl|dockerfile|makefile|powershell|ps1|")
                && !(lang.isEmpty() && code.contains("#include"));
        int n = code.length();
        for (int i = 0; i < n; i++) {
            char c = code.charAt(i);
            int from = i;
            if (markup && code.startsWith("<!--", i)) { i = end(code, "-->", i + 4); out.add(new Span(from, i, COMMENT, "")); i--; continue; }
            if (code.startsWith("/*", i)) { i = end(code, "*/", i + 2); out.add(new Span(from, i, COMMENT, "")); i--; continue; }
            if (code.startsWith("//", i) && !markup && (i == 0 || code.charAt(i - 1) != ':') || hash && c == '#' || dash && code.startsWith("--", i)) {
                while (i < n && code.charAt(i) != '\n') i++;
                out.add(new Span(from, i, COMMENT, ""));
                i--;
                continue;
            }
            if (c == '"' || c == '\'' || c == '`') {
                String triple = "" + c + c + c;
                if (code.startsWith(triple, i)) i = end(code, triple, i + 3);
                else {
                    for (i++; i < n && code.charAt(i) != c && (code.charAt(i) != '\n' || c == '`'); i++) if (code.charAt(i) == '\\') i++;
                    i = Math.min(n, i + 1);
                }
                out.add(new Span(from, i, STRING, ""));
                i--;
                continue;
            }
            if (Character.isDigit(c)) {
                while (i < n && (Character.isLetterOrDigit(code.charAt(i)) || code.charAt(i) == '.' && i + 1 < n && Character.isDigit(code.charAt(i + 1)))) i++;
                out.add(new Span(from, i, DIGIT, ""));
                i--;
                continue;
            }
            if (Character.isLetter(c) || c == '_' || c == '$') {
                while (i < n && (Character.isLetterOrDigit(code.charAt(i)) || code.charAt(i) == '_' || code.charAt(i) == '$')) i++;
                String word = code.substring(from, i);
                if (markup ? from > 0 && (code.charAt(from - 1) == '<' || code.charAt(from - 1) == '/') : WORDS.contains(sql ? word.toLowerCase(java.util.Locale.ROOT) : word))
                    out.add(new Span(from, i, KEYWORD, ""));
                else if (i < n && code.charAt(i) == (markup ? '=' : '(')) out.add(new Span(from, i, CALL, ""));
                i--;
            }
        }
        return out;
    }

    private static int end(String code, String mark, int from) {
        int at = code.indexOf(mark, from);
        return at < 0 ? code.length() : at + mark.length();
    }

    /** Sesli okunacak metin: işaretler atılır, kod ve tablo okunmaz. */
    public static String speakable(String source) {
        StringBuilder out = new StringBuilder();
        boolean code = false;
        for (Block b : parse(source)) {
            if (b.kind == RULE) continue;
            String line = b.kind == CODE ? code ? "" : "Kodu ekrana yazdım." : b.kind == TABLE ? "Tabloyu ekrana yazdım."
                    : (b.kind == NUMBER ? b.label + ". " : "") + inline(b.text, new ArrayList<Span>());
            code |= b.kind == CODE;
            if (line.isEmpty()) continue;
            if (out.length() > 0) out.append('\n');
            out.append(line);
        }
        return out.length() == 0 ? source : out.toString();
    }
}
