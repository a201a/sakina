"""ينزّل خطوط اللوحة (Aref Ruqaa, Amiri, Reem Kufi, Readex Pro) إلى assets/fonts ويولّد fonts.css محلياً."""
import os
import re
import sys
import urllib.request

URL = ("https://fonts.googleapis.com/css2?family=Aref+Ruqaa:wght@400;700&family=Amiri:wght@400;700"
       "&family=Reem+Kufi:wght@400;700&family=Readex+Pro:wght@300;400;500&display=swap")
UA = ("Mozilla/5.0 (Linux; U; Android 4.0.3; en-us) AppleWebKit/534.30 "
      "(KHTML, like Gecko) Version/4.0 Mobile Safari/534.30")
OUT = "app/src/main/assets/fonts"


def get(url):
    req = urllib.request.Request(url, headers={"User-Agent": UA})
    return urllib.request.urlopen(req, timeout=60).read()


def main():
    os.makedirs(OUT, exist_ok=True)
    css = get(URL).decode("utf-8")
    seen = {}

    def fix(m):
        u = m.group(1)
        if u not in seen:
            ext = u.split("?")[0].rsplit(".", 1)[-1]
            if len(ext) > 5:
                ext = "ttf"
            name = "f%d.%s" % (len(seen), ext)
            with open(os.path.join(OUT, name), "wb") as f:
                f.write(get(u))
            seen[u] = name
        return "url(" + seen[u] + ")"

    css = re.sub(r"url\((https://[^)]+)\)", fix, css)
    with open(os.path.join(OUT, "fonts.css"), "w", encoding="utf-8") as f:
        f.write(css)
    print("fonts downloaded:", len(seen))


try:
    main()
except Exception as e:
    print("WARNING: fonts download failed:", e)
    sys.exit(0)
