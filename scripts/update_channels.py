import urllib.request
import concurrent.futures
import re

SOURCES = [
    "https://raw.githubusercontent.com/Free-TV/IPTV/master/playlist.m3u8",
    "https://iptv-org.github.io/iptv/countries/dz.m3u",
    "https://iptv-org.github.io/iptv/languages/ara.m3u",
    "https://iptv-org.github.io/iptv/categories/sports.m3u"
]

ARABIC_KEYWORDS = [
    "alger", "dz", "echorouk", "ennahar", "elbilad", "samira", "heddaf", "al24", "entv",
    "bein", "sport", "رياض", "ssc", "kass", "dubai", "sharjah", "abu dhabi", "mbc",
    "spacetoon", "سبيستون", "cartoon", "jazeera", "arabiya", "quran", "قرآن", "rotana",
    "مصر", "السعودية", "المغرب", "تونس", "الجزائر", "العربية", "الجزيرة", "أفلام", "أطفال"
]

def fetch_text(url):
    try:
        req = urllib.request.Request(url, headers={"User-Agent": "VLC/3.0.18 LibVLC/3.0.18"})
        with urllib.request.urlopen(req, timeout=12) as resp:
            return resp.read().decode("utf-8", errors="ignore")
    except Exception:
        return ""

def check_stream(item):
    meta, url = item
    try:
        req = urllib.request.Request(url, headers={"User-Agent": "VLC/3.0.18 LibVLC/3.0.18"})
        with urllib.request.urlopen(req, timeout=5) as resp:
            if resp.status in (200, 206, 301, 302):
                chunk = resp.read(256)
                if chunk:
                    return (meta, url)
    except Exception:
        pass
    return None

def main():
    raw_items = []
    seen_urls = set()

    for src in SOURCES:
        content = fetch_text(src)
        lines = content.splitlines()
        meta = None
        for line in lines:
            line = line.strip()
            if line.startswith("#EXTINF:"):
                meta = line
            elif line.startswith("http") and meta:
                if line not in seen_urls:
                    low = (meta + " " + line).lower()
                    if any(k in low for k in ARABIC_KEYWORDS):
                        seen_urls.add(line)
                        raw_items.append((meta, line))
                meta = None

    print(f"Found {len(raw_items)} candidate channels. Testing streams...")

    working = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=25) as executor:
        for res in executor.map(check_stream, raw_items[:450]):
            if res:
                working.append(res)

    with open("auto_channels.m3u", "w", encoding="utf-8") as f:
        f.write("#EXTM3U\n")
        for meta, url in working:
            f.write(f"{meta}\n{url}\n")

    print(f"Saved {len(working)} working channels to auto_channels.m3u")

if __name__ == "__main__":
    main()
