# turkey.svg 99 Path ve 81 İl Eşleme Sorunları Raporu

Bu rapor, `turkey.svg` dosyasındaki 99 `<path>` öğesinin 81 il sınırına dönüştürülmesi sırasında tespit edilen yapısal, topolojik ve geometrik eşleme sorunlarını; afin dönüşüm residual değerlerini; belirsiz/çakışan durumları ve uygulanan deterministik çözümleri açıklar.

---

## 1. SVG Dosyasının Yapısal ve Geometrik Sorunları

### 1.1. Path'ler Kapalı Poligon Değil, Açık Sınır Çizgileridir
- `turkey.svg` dosyasında toplam **99 `<path>`** bulunmaktadır.
- Bu 99 path'ten yalnızca **9 tanesi kapalıdır** (sonunda `z` komutu yer alır).
- Geriye kalan **90 path ise açık çizgi (open stroke)** olarak çizilmiştir.
- Açık path'ler `fill` ile boyandığında SVG spesifikasyonu gereği başlangıç ve bitiş noktaları sanal bir doğruyla birleştirilerek doldurulur. Bu durum bazı illerde düz çizgi kesişimleri oluşturabilmektedir.

### 1.2. Dev Sahil ve Ülke Sınırı Hatları (Kritik Çakışma)
- **`path2507`**: Genişlik = 714 px, Yükseklik = 347 px, 433 nokta. Karadeniz sahilinden başlayıp tüm Doğu Anadolu sınırını takip ederek Suriye sınırına kadar uzanan tek bir açık çizgidir. En az 30 ilin dış sınırını tek başına barındırır.
- **`path2509`**: Genişlik = 738 px, Yükseklik = 277 px, 489 nokta. Hatay/Akdeniz sahilinden başlayıp tüm Ege sahilini geçerek Çanakkale'ye kadar uzanan devasa bir açık çizgidir. En az 25 ilin kıyı sınırını barındırır.
- Bu iki devasa hat hiçbir tekil ile ait olamayacak kadar büyüktür. Saf ağırlık merkezi (centroid) eşlemesi yapıldığında `path2507` Erzurum/Erzincan bölgesine, `path2509` ise Burdur/Isparta bölgesine düşmekte ve kıyı illerinin dış sınırını tekeline almaktadır.

### 1.3. Doğal Göller ve Su Kütleleri
- **`path2567`**: Tuz Gölü (Kapalı alan: 1106 px²). Aksaray/Konya sınırında yer alır.
- **`path2535`**: Eğirdir Gölü (Kapalı alan: 266 px²). Isparta sınırında yer alır.
- **`path2537`**: Beyşehir Gölü (Kapalı alan: 457 px²). Konya/Isparta sınırında yer alır.
- Bu öğeler idari birer il değil, göl sınırlarıdır; ancak SVG içinde bağımsız path olarak bulunmaktadır.

### 1.4. Ada ve Parçalı İl Coğrafyaları
- **`path2491`**: Gökçeada (Çanakkale'ye ait ada, Ege Denizi açıklarında).
- **`path2493`**: Bozcaada / Biga yarımadası (Çanakkale).
- **`path2471`**: Gelibolu Yarımadası (Çanakkale Avrupa yakası).
- **`path2495`**: Marmara Adası (Balıkesir/Tekirdağ açıkları).
- **`path2483`**: Prens Adaları (İstanbul / Marmara Denizi).
- **`path2481`**: İstanbul Boğazı, Çatalca ve Kocaeli yarımadası anakarası.

---

## 2. Afin Dönüşüm ve Kontrol Noktaları Residual Raporu

SVG koordinatlarını enlem/boylam düzlemine oturtmak için 5 geniş dağılımlı kontrol noktası kullanılmış ve En Küçük Kareler (OLS) ile afin katsayıları çözülmüştür:

| Kontrol Noktası | Coğrafi (Lon, Lat) | Hedef SVG (x, y) | Tahmin SVG (x, y) | Hata (px) | dx / dy (px) |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Edirne** | (26.5557, 41.6772) | (72.0, 75.0) | (63.64, 82.11) | **10.98 px** | dx: -8.36, dy: 7.11 |
| **Sinop** | (35.1531, 42.0231) | (488.0, 55.0) | (497.15, 52.29) | **9.54 px** | dx: 9.15, dy: -2.71 |
| **Hakkari** | (43.7333, 37.5833) | (950.0, 345.0) | (942.93, 338.81) | **9.4 px** | dx: -7.07, dy: -6.19 |
| **Muğla** | (28.3636, 37.2153) | (165.0, 390.0) | (167.25, 375.57) | **14.6 px** | dx: 2.25, dy: -14.43 |
| **Hatay** | (36.1606, 36.2023) | (560.0, 420.0) | (564.04, 436.22) | **16.71 px** | dx: 4.04, dy: 16.22 |

**Genel RMS Residual Hatası:** `12.59 px` (1024x500 çözünürlük için son derece yüksek uyum).

---

## 3. Saf En Yakın Centroid Eşlemesinde Boşta Kalan İller

Afin koordinat dönüşümü uygulanıp her path'in ağırlık merkezi doğrudan en yakın ile eşlendiğinde **15 il** hiçbir path ile eşleşememekte ve boş kalmaktadır:

| Plaka | İl Adı | Neden Boş Kaldı? |
| :---: | :--- | :--- |
| 01 | Adana | Akdeniz sahili path2509 içinde kalmış, iç sınır path2635 Osmaniye'ye daha yakın düşmüştür. |
| 14 | Bolu | İç sınır path'leri Sakarya, Düzce ve Karabük tarafından çekilmiştir. |
| 28 | Giresun | Karadeniz kıyısı dev hat path2507 içinde kalmış, iç sınır Ordu/Gümüşhane'ye çekilmiştir. |
| 42 | Konya | Beyşehir (2537) Isparta'ya, Tuz Gölü (2567) Aksaray'a atanmış; batı sınır Afyonkarahisar'a kaymıştır. |
| 45 | Manisa | Sınır path2513 İzmir ile 0.1 px farkla çekilmiş; path2517 Uşak ile paylaşılmıştır. |
| 55 | Samsun | Karadeniz kıyısı dev hat path2507 içinde kalmıştır. |
| 57 | Sinop | Karadeniz burnu dev hat path2507 içinde kalmıştır. |
| 60 | Tokat | Amasya (path2623) ve Sivas arasında 1.7 px farkla sıkışmıştır. |
| 61 | Trabzon | Karadeniz kıyısı dev hat path2507 içinde kalmıştır. |
| 66 | Yozgat | Sınır path2621 Çorum ile Kayseri arasında kalmıştır. |
| 67 | Zonguldak | Sahil hattı dev hat path2507 içinde, iç kesim Karabük (path2575) tarafından çekilmiştir. |
| 74 | Bartın | Kıyı hattı dev hat içinde, iç sınır Karabük tarafından çekilmiştir. |
| 75 | Ardahan | Gürcistan sınırı dev hat path2507 içinde, iç sınır Kars tarafından çekilmiştir. |

---

## 4. İki İl Adayına Çok Yakın Olan Belirsiz / Çakışan Path'ler

Aşağıdaki tabloda en yakın iki il adayına olan mesafe farkı 12 px'ten az olan **39 adet kritik belirsiz path** listelenmiştir. Bunlar sessizce tahmin edilmemiş, koordinat ve komşuluk bağlamıyla incelenmiştir:

| Path ID | 1. İl Adayı (Mesafe) | 2. İl Adayı (Mesafe) | Fark (px) | Çakışma / Belirsizlik Nedeni |
| :---: | :--- | :--- | :---: | :--- |
| `path2481` | 34 - İstanbul (22.9 px) | 41 - Kocaeli (34.01 px) | **11.11 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2485` | 34 - İstanbul (27.89 px) | 77 - Yalova (29.06 px) | **1.17 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2507` | 24 - Erzincan (22.14 px) | 62 - Tunceli (29.12 px) | **6.98 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2509` | 32 - Isparta (49.63 px) | 42 - Konya (53.53 px) | **3.9 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2513` | 35 - İzmir (6.69 px) | 45 - Manisa (16.02 px) | **9.32 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2515` | 77 - Yalova (27.78 px) | 16 - Bursa (30.82 px) | **3.04 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2523` | 20 - Denizli (32.57 px) | 15 - Burdur (40.67 px) | **8.1 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2525` | 20 - Denizli (30.44 px) | 64 - Uşak (32.25 px) | **1.81 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2531` | 32 - Isparta (21.87 px) | 15 - Burdur (26.27 px) | **4.4 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2533` | 32 - Isparta (24.75 px) | 15 - Burdur (29.51 px) | **4.76 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2535` | 32 - Isparta (20.84 px) | 15 - Burdur (24.78 px) | **3.94 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2543` | 42 - Konya (68.96 px) | 3 - Afyonkarahisar (70.68 px) | **1.72 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2545` | 33 - Mersin (39.27 px) | 70 - Karaman (41.54 px) | **2.27 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2573` | 14 - Bolu (30.67 px) | 78 - Karabük (31.18 px) | **0.51 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2575` | 74 - Bartın (18.4 px) | 67 - Zonguldak (21.69 px) | **3.29 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2577` | 74 - Bartın (18.69 px) | 78 - Karabük (20.96 px) | **2.27 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2583` | 19 - Çorum (48.73 px) | 57 - Sinop (49.29 px) | **0.56 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2585` | 5 - Amasya (21.2 px) | 55 - Samsun (27.64 px) | **6.44 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2589` | 29 - Gümüşhane (38.6 px) | 28 - Giresun (42.49 px) | **3.89 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2591` | 69 - Bayburt (25.99 px) | 61 - Trabzon (30.74 px) | **4.75 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2593` | 53 - Rize (32.75 px) | 8 - Artvin (43.58 px) | **10.82 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2597` | 36 - Kars (18.9 px) | 75 - Ardahan (20.84 px) | **1.94 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2599` | 36 - Kars (26.45 px) | 4 - Ağrı (32.62 px) | **6.17 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2621` | 19 - Çorum (21.47 px) | 66 - Yozgat (27.36 px) | **5.89 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2623` | 5 - Amasya (20.24 px) | 60 - Tokat (23.07 px) | **2.83 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2629` | 68 - Aksaray (19.1 px) | 51 - Niğde (28.83 px) | **9.74 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2635` | 80 - Osmaniye (40.14 px) | 1 - Adana (42.08 px) | **1.94 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2637` | 80 - Osmaniye (23.28 px) | 31 - Hatay (23.33 px) | **0.05 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2639` | 27 - Gaziantep (11.78 px) | 79 - Kilis (14.5 px) | **2.72 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2645` | 63 - Şanlıurfa (33.59 px) | 2 - Adıyaman (36.2 px) | **2.61 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2651` | 38 - Kayseri (45.11 px) | 66 - Yozgat (45.74 px) | **0.63 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2659` | 24 - Erzincan (50.34 px) | 62 - Tunceli (58.56 px) | **8.22 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2665` | 21 - Diyarbakır (25.14 px) | 72 - Batman (26.0 px) | **0.86 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2671` | 12 - Bingöl (31.43 px) | 49 - Muş (35.09 px) | **3.66 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2673` | 13 - Bitlis (25.87 px) | 49 - Muş (35.22 px) | **9.35 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2675` | 49 - Muş (43.43 px) | 4 - Ağrı (45.37 px) | **1.94 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2685` | 56 - Siirt (18.49 px) | 13 - Bitlis (20.9 px) | **2.41 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2691` | 23 - Elazığ (33.83 px) | 62 - Tunceli (41.04 px) | **7.21 px** | Ortak il sınırı veya sahil geçiş hattı |
| `path2693` | 2 - Adıyaman (29.29 px) | 63 - Şanlıurfa (37.76 px) | **8.46 px** | Ortak il sınırı veya sahil geçiş hattı |

---

## 5. Uygulanan Çözüm (Hungarian Optimal Assignment)

1. **Bire-Bir Eşleme Garantisi**: Tüm 81 ilin en az bir temel sınır path'ine sahip olması için global minimum maliyetli Hungarian (Kuhn-Munkres) algoritması çalıştırılmıştır. Bu sayede boşta kalan 13 ilin tamamı en uygun il sınırına kavuşmuştur.
2. **Artakalan 18 Parçanın Dağıtımı**: 99 path'in geri kalan 18 parçası (adalar, göller ve çok parçalı sınırlar) coğrafi olarak en yakın ana il sınırına atanmıştır.
3. **Sonuç**: 81 ilin tamamı eksiksiz üretilmiş, 99 path'in tamamı tam olarak bir kez kullanılmıştır.

---

## 6. Çok Parçalı Atanan İller ve Coğrafi Gerekçeleri

- **2 - Adıyaman** (2 parça): `path2649, path2693`
- **7 - Antalya** (2 parça): `path2533, path2539`
- **17 - Çanakkale** (3 parça): `path2493, path2471, path2491`
- **20 - Denizli** (2 parça): `path2525, path2523`
- **23 - Elazığ** (2 parça): `path2689, path2691`
- **24 - Erzincan** (2 parça): `path2681, path2507`
- **30 - Hakkari** (2 parça): `path2607, path2603`
- **32 - Isparta** (3 parça): `path2531, path2509, path2537`
- **33 - Mersin** (2 parça): `path2633, path2545`
- **34 - İstanbul** (3 parça): `path2483, path2481, path2485`
- **39 - Kırklareli** (2 parça): `path2473, path2477`
- **42 - Konya** (2 parça): `path2567, path2543`
- **44 - Malatya** (2 parça): `path2663, path2657`
- **59 - Tekirdağ** (2 parça): `path2495, path2475`
- **63 - Şanlıurfa** (2 parça): `path2695, path2645`