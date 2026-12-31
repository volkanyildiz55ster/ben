#!/usr/bin/env python3
"""Yıldız Asistan bilgisayar yardımcısı. Kurulum gerektirmez: python3 yildiz_bilgisayar.py
Yalnızca dört eylem yapar: deneme, web bağlantısı açma, panoya kopyalama, ekranı kilitleme.
Kapatmak için Ctrl+C."""
import hashlib, hmac, json, os, secrets, socket, subprocess, sys, time, webbrowser
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

PORT = 8756
FILE = os.path.join(os.path.expanduser("~"), ".yildiz_kod")
seen = {}


def load_code():
    if os.path.exists(FILE):
        with open(FILE) as f:
            code = f.read().strip()
        if len(code) >= 12:
            return code
    code = "".join(secrets.choice("ABCDEFGHJKLMNPQRSTUVWXYZ23456789") for _ in range(12))
    with os.fdopen(os.open(FILE, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600), "w") as f:
        f.write(code)
    return code


CODE = load_code()


def run(command, data=None):
    subprocess.run(command, input=data, check=True, timeout=10)


def act(action, value):
    if action == "ping":
        return
    if action == "open" and value.startswith(("http://", "https://")):
        webbrowser.open(value)
    elif action == "copy":
        if sys.platform == "win32":
            run(["clip"], value.encode("utf-16"))
        elif sys.platform == "darwin":
            run(["pbcopy"], value.encode("utf-8"))
        elif os.environ.get("WAYLAND_DISPLAY"):
            run(["wl-copy"], value.encode("utf-8"))
        else:
            run(["xclip", "-selection", "clipboard"], value.encode("utf-8"))
    elif action == "lock":
        if sys.platform == "win32":
            run(["rundll32.exe", "user32.dll,LockWorkStation"])
        elif sys.platform == "darwin":
            run(["pmset", "displaysleepnow"])
        else:
            run(["loginctl", "lock-session"])
    else:
        raise ValueError("bilinmeyen eylem")


class Handler(BaseHTTPRequestHandler):
    timeout = 10

    def do_POST(self):
        try:
            length = int(self.headers.get("Content-Length", 0))
            if not 0 < length <= 8192:
                return self.reply(400)
            body = self.rfile.read(length).decode("utf-8")
            stamp, nonce = self.headers.get("X-Time", ""), self.headers.get("X-Nonce", "")
            expected = hmac.new(CODE.encode(), f"{stamp}\n{nonce}\n{body}".encode(), hashlib.sha256).hexdigest()
            now = time.time()
            if not hmac.compare_digest(expected, self.headers.get("X-Sign", "")) or abs(now - int(stamp)) > 90:
                return self.reply(403)
            for old in [n for n, t in seen.items() if now - t > 200]:
                seen.pop(old, None)
            if nonce in seen:  # aynı istek ikinci kez çalışmaz
                return self.reply(403)
            seen[nonce] = now
            data = json.loads(body)
            act(str(data["action"]), str(data.get("value", "")))
            print("Yapıldı:", data["action"])
            self.reply(200)
        except Exception as error:
            print("Hata:", error)
            self.reply(500)

    def reply(self, status):
        self.send_response(status)
        self.send_header("Content-Length", "0")
        self.end_headers()

    def log_message(self, *args):
        pass


def address():
    s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    try:
        s.connect(("192.168.0.1", 9))
        return s.getsockname()[0]
    except OSError:
        return "bulunamadı (ağ ayarlarından bakın)"
    finally:
        s.close()


if __name__ == "__main__":
    print("Telefona girilecek adres:", address())
    print("Eşleştirme kodu:", CODE)
    print("Kodu kimseyle paylaşmayın. Kapatmak için Ctrl+C.")
    try:
        ThreadingHTTPServer(("0.0.0.0", PORT), Handler).serve_forever()
    except KeyboardInterrupt:
        pass
