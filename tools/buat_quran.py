"""Menyusun app/src/main/assets/quran.sqlite: teks Uthmani Tanzil + warna tajwid + halaman mushaf Madinah.

Pakai: python3 tools/buat_quran.py <folder berisi berkas unduhan>
  tanzil.txt    https://tanzil.net/download (Uthmani, semua tanda, "text with aya numbers")
  tz2017.txt    https://github.com/cpfair/quran-tajweed/files/7281388/quran-uthmani.txt
  cpfair.json   https://github.com/cpfair/quran-tajweed output/tajweed.hafs.uthmani-pause-sajdah.json
  meta.xml      https://tanzil.net/res/text/metadata/quran-data.xml
Tabel chapters (ejaan imla'i, untuk kuis dan pencocokan suara) tidak diubah kecuali nama latinnya.
"""
import difflib, json, os, re, sqlite3, sys, unicodedata
from bisect import bisect_right

DB = os.path.join(os.path.dirname(__file__), '../app/src/main/assets/quran.sqlite')
# Sama dengan enum Tajwid di Mushaf.kt
KODE = dict(hamzat_wasl='s', lam_shamsiyyah='s', silent='s', madd_2='2', madd_246='a', madd_munfasil='w',
            madd_muttasil='w', madd_6='l', ghunnah='g', idghaam_ghunnah='b', idghaam_shafawi='b',
            idghaam_no_ghunnah='n', idghaam_mutajanisayn='n', idghaam_mutaqaribayn='n',
            ikhfa='i', ikhfa_shafawi='i', iqlab='q', qalqalah='k')
NAMA = """Al-Fatihah|Al-Baqarah|Ali 'Imran|An-Nisa'|Al-Ma'idah|Al-An'am|Al-A'raf|Al-Anfal|At-Taubah|Yunus|Hud|Yusuf|Ar-Ra'd|Ibrahim|Al-Hijr|An-Nahl|Al-Isra'|Al-Kahf|Maryam|Taha|Al-Anbiya'|Al-Hajj|Al-Mu'minun|An-Nur|Al-Furqan|Asy-Syu'ara'|An-Naml|Al-Qasas|Al-'Ankabut|Ar-Rum|Luqman|As-Sajdah|Al-Ahzab|Saba'|Fatir|Yasin|As-Saffat|Sad|Az-Zumar|Gafir|Fussilat|Asy-Syura|Az-Zukhruf|Ad-Dukhan|Al-Jasiyah|Al-Ahqaf|Muhammad|Al-Fath|Al-Hujurat|Qaf|Az-Zariyat|At-Tur|An-Najm|Al-Qamar|Ar-Rahman|Al-Waqi'ah|Al-Hadid|Al-Mujadalah|Al-Hasyr|Al-Mumtahanah|As-Saff|Al-Jumu'ah|Al-Munafiqun|At-Tagabun|At-Talaq|At-Tahrim|Al-Mulk|Al-Qalam|Al-Haqqah|Al-Ma'arij|Nuh|Al-Jinn|Al-Muzzammil|Al-Muddassir|Al-Qiyamah|Al-Insan|Al-Mursalat|An-Naba'|An-Nazi'at|'Abasa|At-Takwir|Al-Infitar|Al-Mutaffifin|Al-Insyiqaq|Al-Buruj|At-Tariq|Al-A'la|Al-Gasyiyah|Al-Fajr|Al-Balad|Asy-Syams|Al-Lail|Ad-Duha|Asy-Syarh|At-Tin|Al-'Alaq|Al-Qadr|Al-Bayyinah|Az-Zalzalah|Al-'Adiyat|Al-Qari'ah|At-Takasur|Al-'Asr|Al-Humazah|Al-Fil|Quraisy|Al-Ma'un|Al-Kausar|Al-Kafirun|An-Nasr|Al-Lahab|Al-Ikhlas|Al-Falaq|An-Nas""".split('|')

folder = sys.argv[1]
buka = lambda n: open(os.path.join(folder, n), encoding='utf-8-sig')
def teks(n):
    return {(int(s), int(a)): t.rstrip('\r\n') for s, a, t in (b.split('|') for b in buka(n) if b[:1].isdigit())}

tanda = lambda c: unicodedata.category(c) == 'Mn'
WAQAF = re.compile('[ ][\u06D6-\u06DC]')

def gugus(t):
    """Potongan terkecil yang boleh berbeda warna: huruf beserta harakatnya, tanda waqaf, dan ligatur lam-alif."""
    batas = [0]
    for i in range(1, len(t)):
        if tanda(t[i]) or WAQAF.match(t, i): continue
        if t[i] in 'اأإآٱ' and t[batas[-1]] == 'ل': continue
        batas.append(i)
    return batas + [len(t)]

lama, baru = teks('tz2017.txt'), teks('tanzil.txt')
anotasi = {(v['surah'], v['ayah']): v['annotations'] for v in json.load(buka('cpfair.json'))}
hal = [(int(s), int(a)) for s, a in re.findall(r'<page index="\d+" sura="(\d+)" aya="(\d+)"', buka('meta.xml').read())]
assert len(lama) == len(baru) == len(anotasi) == 6236 and len(hal) == 604 and len(NAMA) == 114

baris, dipakai = [], 0
for k in sorted(baru):
    a, b = lama[k], baru[k]
    peta = {}
    for _, i, j, x, y in difflib.SequenceMatcher(None, a, b, False).get_opcodes():
        for n in range(i, j): peta[n] = min(x + n - i, y - 1) if y > x else None
    # Bismillah menempel di ayat 1 semua surat; di aplikasi ia digambar terpisah
    potong = len(' '.join(b.split(' ')[:4])) + 1 if k[1] == 1 and k[0] not in (1, 9) else 0
    if potong: assert re.sub('[^ء-غف-ي ]', '', b[:potong].replace('ٱ', 'ا')) == 'بسم الله الرحمن الرحيم ', k
    isi = b[potong:]
    warna = [None] * len(isi)
    batas = gugus(isi)
    # Yang pendek menimpa yang panjang, supaya hukum di dalam hukum lain tetap terlihat
    for r in sorted(anotasi[k], key=lambda r: r['start'] - r['end']):
        awal, akhir = peta[r['start']], peta[r['end'] - 1]
        assert awal is not None and akhir is not None, (k, r)
        # Huruf yang ditandai harus tetap huruf yang sama di teks baru (kecuali hamzah yang kini ditulis di atas tatwil)
        assert b[awal] == a[r['start']] or a[r['start']] in 'ءىۦ', (k, r, b[awal], a[r['start']])
        dipakai += 1
        if akhir < potong: continue
        awal, akhir = max(awal - potong, 0), akhir - potong
        for n in range(batas[bisect_right(batas, awal) - 1], batas[bisect_right(batas, akhir)]): warna[n] = KODE[r['rule']]
    ruas, n = [], 0
    while n < len(isi):
        m = n
        while m < len(isi) and warna[m] == warna[n]: m += 1
        if warna[n]: ruas.append(f'{n},{m},{warna[n]}')
        n = m
    baris.append((*k, bisect_right(hal, k), isi, ' '.join(ruas)))
assert dipakai == sum(map(len, anotasi.values()))

c = sqlite3.connect(DB)
c.executescript('DROP TABLE IF EXISTS ayat; CREATE TABLE ayat (surat INTEGER, ayat INTEGER, halaman INTEGER, teks TEXT, tajwid TEXT, PRIMARY KEY (surat, ayat)) WITHOUT ROWID; CREATE INDEX ayat_halaman ON ayat (halaman);')
c.executemany('INSERT INTO ayat VALUES (?,?,?,?,?)', baris)
c.executemany('UPDATE chapters SET name_pron_en = ? WHERE id = ?', [(n, i + 1) for i, n in enumerate(NAMA)])
c.commit(); c.execute('VACUUM'); c.close()
print('ayat', len(baris), 'anotasi', dipakai)
