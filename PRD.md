# PRD — Rzfan's Heroes

Dokumen ini adalah sumber kebenaran tunggal proyek. Jika ada konflik antara PRD ini dan
asumsi lain, PRD menang. Jangan mengubah keputusan yang tertulis di sini tanpa persetujuan
pemilik proyek (Rzfan03).

**Revisi 1.2 (terbaru):** kostum hero **boleh dipakai siapa saja dengan atau tanpa
kekuatan** — armor tetap armor biasa; kekuatan (skill Gundala) baru menyala jika ada
**Daya** yang didapat dari sambaran petir. Memakai full set tanpa Daya = penampilan hero
dengan HUD redup dan tanpa satu pun skill aktif.

**Revisi 1.1:** ability aktif dipersempit mengikuti film (Lightning Fist,
Sambaran Dua Tangan, Sambaran Badai); Lightning Dash dan Overdrive manual **dihapus**
dari MVP. Ditambahkan panel daftar skill di sisi kiri layar dengan icon sayap untuk
semua skill, VFX selimut listrik sekujur tubuh saat tersambar, icon armor wajib model
3D serong, dan creative tab khusus dengan logo tameng emas.

---

## 1. Ringkasan Produk

- **Nama mod:** Rzfan's Heroes
- **Platform:** Minecraft **1.21.1**, **NeoForge** 21.1.x, **Java 21**, build system
  **ModDevGradle (NeoForge MDK)**
- **Mod ID:** `rzfanheroes` (huruf kecil, tanpa apostrof/spasi — permanen setelah rilis)
- **Package:** `id.rzfan.heroes`
- **Hero pertama:** Gundala (Sancaka). Hero lokal lain menyusul di masa depan; arsitektur
  harus membuka ruang itu tanpa over-engineering di MVP.
- **Bahasa:** file lang `id_id` dan `en_us` sejak awal.

## 2. ATURAN KERAS PROSES (PALING PENTING)

### 2.1 Repo GitHub

- Repo wajib bernama sama dengan folder lokal: **`Rzfan03/Rzfan-Heroes`**
  (lokal: `/home/void/Projects/Rzfan-Heroes`).
- Akun GitHub pemilik: `Rzfan03`, sudah login via `gh` dengan scope `repo` + `workflow`.
- Pada commit pertama, salin PRD ini ke root repo sebagai `PRD.md` dan simpan file master
  logo (tameng emas + sayap Gundala, diterima dari pemilik lewat lampiran chat) ke
  `design/gundala/` di repo. Icon flat 2D draft dari sesi percobaan sebelumnya **tidak**
  menjadi acuan — lihat §5.

### 2.2 Build HANYA di GitHub Actions — build lokal DILARANG KERAS

- **Dilarang menjalankan build secara lokal dalam bentuk apa pun**, termasuk tetapi tidak
  terbatas pada: `./gradlew build`, `./gradlew runClient`, `./gradlew runServer`,
  `./gradlew runClientData`, `./gradlew runGameTestServer`.
- Satu-satunya jalur build: **GitHub Actions** pada repo `Rzfan03/Rzfan-Heroes`.
- Yang boleh dilakukan di lokal: mengedit source, membuat/memproses aset gambar dengan
  skrip (bukan Gradle), `git add/commit/push`, memicu workflow (`gh workflow run`),
  memantau run (`gh run watch`), dan **mengunduh artifact hasil CI** (mengunduh artifact
  bukan build lokal).
- Workflow file: `.github/workflows/build.yml`
  - Trigger: `push` ke `main` + `workflow_dispatch` (tombol manual).
  - Runner `ubuntu-latest`, setup Java **21 (Temurin)**, cache Gradle.
  - Step build: `./gradlew build` (hanya di CI).
  - Step upload artifact bernama **`rzfan-heroes-deploy`** berisi jar mod utama dari
    `build/libs/` (hanya jar utama `rzfanheroes-<version>.jar`, **bukan** `-sources.jar`).
- Konsekuensi: setiap perubahan kode wajib di-commit dan di-push untuk bisa diverifikasi.
  Tidak ada verifikasi "jalan di mesin saya" sebagai pengganti CI hijau.

### 2.3 Deploy hasil CI langsung ke instance FreesmLauncher untuk dites

Setelah run sukses, jar hasil CI **langsung disalin** ke folder mods instance XMEN:

```
/home/void/.var/app/org.freesmlauncher.FreesmLauncher/data/FreesmLauncher/instances/XMEN/minecraft/mods
```

Prosedur deploy (setelah agent pindah dari mode plan):

```bash
MODS="/home/void/.var/app/org.freesmlauncher.FreesmLauncher/data/FreesmLauncher/instances/XMEN/minecraft/mods"
RUN_ID=$(gh run list --repo Rzfan03/Rzfan-Heroes --workflow build.yml --status success --limit 1 --json databaseId --jq '.[0].databaseId')
gh run download "$RUN_ID" --repo Rzfan03/Rzfan-Heroes -n rzfan-heroes-deploy -D /tmp/opencode/rzfan-deploy
rm -f "$MODS"/rzfanheroes-*.jar
cp /tmp/opencode/rzfan-deploy/rzfanheroes-*.jar "$MODS"/
```

- Jar versi lama wajib dihapus dulu agar tidak ada dua versi mod ter-load bersamaan.
- **owo-lib wajib ikut tersedia di folder mods yang sama.** Pada saat PRD awal ditulis
  instance XMEN belum berisi owo-lib; langkah deploy juga memastikan jar
  `owo-lib-neoforge` versi ter-pin sudah ada di folder tersebut (unduh dari Maven Wisp
  Forest), bukan dari build lokal.
- Setelah jar terpasang, pemilik langsung bisa mengetesnya di FreesmLauncher instance XMEN.

## 3. Keputusan Desain yang Terkunci

### 3.1 Kostum bisa dipakai siapa saja — kekuatan butuh Daya

**Armor Gundala adalah item armor biasa yang boleh dipakai siapa saja, kapan saja, dengan
atau tanpa kekuatan.** Pemain bisa memakai kostum hanya sebagai pakaian/pertahanan, bahkan
saat Daya 0 dan cuaca cerah, tanpa efek samping apa pun.

Pemisahan yang wajib dijaga di kode:

| Kondisi | Yang berlaku |
|---|---|
| Memakai armor Gundala sebagian | Hanya armor biasa (defense/durability). Tidak ada skill, tidak ada HUD hero, tidak bisa menyerap Daya |
| **Full set Gundala** tapi Daya 0 | Identitas hero aktif: HUD hero tampil (bar Daya, sayap, panel skill) dalam keadaan redup. **Tidak ada satu pun skill yang bisa dipakai** dan tidak ada VFX kekuatan. Armor tetap berfungsi sebagai armor biasa |
| Full set + Daya ≥ biaya skill | Skill yang Daya-nya cukup bisa dipakai; VFX tangan menyala mengikuti isi Daya |
| Full set + Daya penuh | Bonus damage maksimum + status "DAYA PENUH" |

Jadi **kostum bukan gerbang kekuatan**: memakai kostum hanya menentukan *hero siapa* yang
kamu pakai. Yang menggerakkan kekuatan adalah **Daya**, dan Daya hanya datang dari sambaran
petir (lihat §3.2). Skill tidak pernah "keluar" hanya karena armor terpasang.

Catatan perilaku Daya terhadap armor: Daya adalah energi yang tersimpan di tubuh pemain,
bukan di dalam item. Melepas armor tidak menghapus Daya yang sudah terkumpul — hanya
menonaktifkan pemakaiannya. Daya tetap menyusut mengikuti §3.2 walaupun armor dilepas, dan
bisa langsung dipakai lagi begitu full set terpasang kembali.

### 3.2 Daya Petir — satu-satunya sumber adalah sambaran petir

- Variabel inti bernama **Daya** (0–100), disimpan di AttachmentType per-player yang
  persistent dan tersinkron ke pemilik + pemain yang sedang melihatnya (tracking player).
- **Daya HANYA diperoleh ketika player tersambar `lightning_bolt`**, yaitu:
  1. petir alami saat thunderstorm yang tepat mengenai player, atau
  2. trident dengan enchantment Channeling yang mengenai player saat badai
     (termasuk melempar trident ke diri sendiri ke atas, dan PvP).
  Keduanya melewati handler sambaran yang sama. Perintah/perkakas admin yang memanggil
  petir tepat ke player (mis. untuk testing) masuk jalur yang sama — itu tetap "tersambar
  petir", bukan sumber baru.
- **Dilarang** sumber daya lain: tidak ada charging pasif saat badai, tidak ada item
  pemanggil petir, tidak ada pengisian dari lightning rod yang berdiri, tidak ada regen
  daya dari membunuh mob.
- Syarat memperoleh: **full set Gundala terpakai saat tersambar** (kostum adalah konduktor
  penyalur energi). Tersambar tanpa full set = damage petir normal, Daya tetap 0. Memakai
  full set tetapi tidak tersambar juga tetap Daya 0.
- Efek sambaran: damage petir dibatalkan, **+50 Daya** (default, dapat diatur di config),
  heal kecil. Sambaran saat Daya sudah 100 menjadi heal tambahan (tidak terbuang).
- Daya **menyusut 0,5/detik** secara default (dapat diatur di config). 100 Daya habis
  dalam ±3 menit.
- **Tidak ada mode Overdrive.** Pada Daya penuh, ketiga ability aktif menerima bonus
  damage (berskala mengikuti Daya saat cast, maksimum pada 100) dan indikator menampilkan
  status "DAYA PENUH". Overdrive manual yang direncanakan sebelumnya dihapus dari MVP.
- Konsekuensi yang disadari dan diterima pemilik: di cuaca cerah Gundala adalah manusia
  normal berarmor; gameplay-nya bergantung pada badai.

### 3.3 Daftar ability FINAL untuk sekarang

Sesuai film, ability **aktif hanya tiga**. Tidak ada skill yang menyala hanya karena armor
terpasang: **setiap skill butuh Daya yang cukup**, dan Daya hanya didapat dari sambaran
petir (§3.2). Server otoritatif: client hanya mengirim payload ID skill; server memeriksa
full set, Daya minimum, biaya, dan cooldown; penolakan tidak memotong apa pun dan memberi
pesan actionbar singkat (di-throttle anti-spam). Pada Daya 0 seluruh skill aktif ditolak.
Lightning Fist dan Sambaran Dua Tangan tetap melepaskan efek visualnya saat tidak ada
mob yang kena (pukulan menghantam udara, beam menyasar titik bidik) dan tetap memotong
Daya; hanya Sambaran Badai yang ditolak tanpa memotong Daya bila tidak ada target (§3.4).

| # | Ability | Key default | Syarat Daya | Biaya | Cooldown | Efek |
|---|---|---|---|---|---|---|
| 1 | **Lightning Fist** | `R` | ≥ 15 | 15 | 1 dtk | Pukulan petir satu tangan jarak dekat; damage naik mengikuti sisa Daya; busur listrik dari kepalan ke target. Bonus saat tangan utama kosong |
| 2 | **Sambaran Dua Tangan** | `X` | ≥ 30 | 30 | 8 dtk | Kedua tangan terangkat sambil menembakkan petir ke depan (kerucut ±12 blok, maks ±8 mob hostile terdekat, line-of-sight untuk titik dampak); damage berkurang mengikuti jarak + slow sesaat. Tangan utama wajib kosong |
| 3 | **Sambaran Badai** (area) | `H` | ≥ 40 | 40 | 10 dtk | Area attack: setiap mob hostile dalam radius 7 blok (maks 16 target terdekat) disambar `lightning_bolt` asli secara berurutan (lihat §3.4) |

**Skill pasif (tidak butuh tombol):**

| # | Ability | Trigger | Efek |
|---|---|---|---|
| 4 | **Serapan Petir** | Tersambar petir sesuai §3.2 dengan full set | Damage petir dibatalkan, +50 Daya, heal kecil, memicu VFX selimut listrik (§3.6) |
| 5 | **Fall Recovery** | Mengalami fall damage saat Daya > 0 | Fall damage diredam hingga 75%; konsumsi Daya proporsional dengan damage yang dicegah. Daya 0 = fall damage normal |
| 6 | **Fatal Save** | Akan menerima damage fatal (non-void) saat Daya ≥ 50 | Konsumsi 50 Daya, selamat dengan 4 HP + ledakan listrik; cooldown 60 dtk |

**Yang dihapus dari MVP:** Lightning Dash dan Overdrive manual. Key `V` dan `G` menjadi
cadangan (lihat §3.5), bukan ability.

### 3.4 Skill area — Sambaran Badai

- Setiap mob bermusuhan (`Enemy`) dalam radius **7 blok** (default config) disambar
  **entity `lightning_bolt` vanilla** yang di-spawn tepat di posisi mob.
  Catatan implementasi: bolt di-spawn **visual-only** dan damage listrik diterapkan oleh
  server. Alasannya, bolt vanilla ikut menyambar entity dalam radius ±3 blok; kalau caster
  berdiri dekat target, Sambaran Badai bisa mengisi Daya sendiri lewat Serapan Petir —
  eksploit yang harus ditutup. Efek visualnya identik.
- Maksimal **16 target terdekat**. Sambaran dibuat berurutan dengan jeda 2 tick per mob
  (antrean di server), bukan semua pada tick yang sama.
- Damage: damage listrik tambahan bersumber dari caster (bolt visual) + slow sesaat.
- Yang **tidak** ikut tersambar: player lain, penduduk desa, hewan jinak, spectator.
- Jika tidak ada target hostile dalam radius, skill ditolak tanpa memotong Daya.
- Efek samping petir vanilla (bisa memicu api di tanah kering) diterima sebagai perilaku
  asli permainan.

### 3.5 Keybind

- Semua skill memakai `KeyMapping` NeoForge dalam satu kategori **"Rzfan's Heroes"**,
  sehingga pemain dapat me-rebind bebas di Options → Controls → Key Binds (termasuk ke
  tombol mouse). Kode **dilarang** memeriksa kode tombol mentah; hanya boleh membaca
  `KeyMapping` terdaftar. Label tombol di semua UI selalu dibaca dari mapping aktif.
- Pool huruf yang disepakati: `R F G H V X Z B N M`.
  - Default terpakai: `R` = Lightning Fist, `X` = Sambaran Dua Tangan, `H` = Sambaran Badai.
  - `F` sengaja **tidak** di-assign default karena itu tombol vanilla swap offhand.
  - `F G V Z B N M` cadangan untuk hero/ability berikutnya.

### 3.6 VFX — busur tangan, selimut listrik sekujur tubuh, dan beam dua tangan

Dasar bersama: satu generator busur listrik (`LightningArcRenderer`) yang membuat jalur
polyline bergerigi, digambar sebagai quad additive fullbright (bukan garis 1px),
di-regenerate per tick dari seed waktu game sehingga flicker konsisten antar client tanpa
network tambahan. **Intensitas busur proporsional dengan Daya**: Daya 0 = tangan bersih
tanpa listrik; bar di tangan makin kuat mengikuti isi Daya; maksimum saat Daya penuh.

**A. Busur di tangan (selalu, sebagai indikator berdaya visual)**

- **TPS:** custom `RenderLayer` pada renderer player (kedua skin default & slim) via
  `EntityRenderersEvent.AddLayers`; transformasi `rightArm` diterapkan ke PoseStack lalu
  busur digambar di ruang lokal lengan. Depth test aktif.
- Model armor suit mengikuti model pemain: lengan slim 3px vs wide 4px
  (`IClientItemExtensions` per item suit, definisi bersama di `SuitArmorModels`),
  dengan inflate selapis di atas outer layer skin (body 0.5 di atas jacket 0.25,
  helmet 0.75 di atas hat 0.5) agar costum ramping mengikuti skin asal tapi tetap
  terlihat di atas skin, bukan inflate armor vanilla. Semua suit hero berikutnya
  mewarisi ini.
- **FPS:** satu Mixin kecil yang menyisipkan gambar busur setelah lengan kanan digambar
  di `renderArmWithItem`, sehingga busur mewarisi bobbing & animasi pukulan persis.
  Depth test mati di jalur ini.
- State pemicu: idle berdaya (busur tipis melingkar), burst saat Lightning Fist
  (+ busur loncat kepalan → target).

**B. Selimut listrik sekujur tubuh — khusus saat baru tersambar petir (±20 tick / 1 dtk)**

Dipicu timestamp sambaran yang tersinkron di attachment; pemain lain yang melihat juga
melihat efek yang sama pada tubuh pemain yang tersambar. Urutan:

| Waktu | Efek |
|---|---|
| Tick 0 | Kilau putih sesaat di tubuh, busur vertikal langit → kepala/torso, ledakan spark, cincin listrik membesar di tanah lalu memudar |
| Tick 0–6 | Busur bergerigi membelit seluruh tubuh (kepala, torso, kedua lengan, kedua kaki) **di atas armor**, plus sheath plasma additive flicker di permukaan tubuh |
| Tick 6–12 | Kepadatan berkurang; busur terlihat mengalir turun menuju tangan/kaki (energi terserap) |
| Tick 12–20 | Sisa crackle di lengan/tangan, lalu menyambung ke busur tangan idle berdaya |

- Hanya aktif saat full set terpakai (tersambar tanpa kostum = damage normal, tanpa VFX ini).
- Sambaran kedua saat efek berjalan: intensitas restart ke penuh. Sambaran hingga Daya 100:
  flare lebih terang (penanda Daya penuh, bukan mode terpisah).
- **TPS:** `BodyElectricLayer` — busur di ruang lokal tiap bagian tubuh + lapisan model
  kedua yang sedikit lebih besar (inflate) digambar additive di atas armor & kulit.
- **FPS:** busur padat di lengan yang tampil (Mixin tangan yang sama) + ledakan spark di
  sekitar pandangan + **bingkai listrik di tepi layar (HUD layer)** yang flicker dan
  memudar mengikuti kurva yang sama.
- Dapat diatur di config: durasi efek, kepadatan partikel, dan opsi mematikan kilau tepi
  layar (sensitivitas kedipan).

**C. Beam Sambaran Dua Tangan**

- Pose: kedua lengan terangkat ke depan/atas selama jendela casting (±14 tick, timestamp
  cast tersinkron ke tracking player). Vanilla hanya menganimasikan satu tangan, jadi pose
  dua tangan diterapkan khusus di client (route implementasi — Mixin pose pada model
  player — adalah spike terverifikasi screenshot; fallback minimum adalah beam dari
  posisi kedua tangan aktual + animasi swing).
- Urutan: busur kecil berkumpul di kedua telapak (charge) → dua beam bergerigi bercabang
  dari telapak ke titik dampak (target/tanah/dinding hasil raycast server) → ledakan
  spark + busur lompat antar target yang kena → lengan turun, sisa crackle di tangan.
- FPS: beam berasal dari tangan yang tampil dan posisi tangan satunya, mengarah ke titik
  tengah pandangan; TPS: beam dari ujung lengan model masing-masing secara presisi.

Partikel spark (custom `ParticleType`) menjadi lapisan pendukung di semua momen di atas.
Suara memakai petir vanilla dulu; sound crackle custom adalah aset fase lanjut.

## 4. GUI — owo-lib, rombak total gaya Minecraft

### 4.1 Integrasi owo

- GUI library yang dipakai adalah **owo-lib** (Wisp Forest), docs:
  https://docs.wispforest.io/owo/setup
- Untuk proyek ModDevGradle NeoForge, dependency mengikuti jalur "Moddev Projects -
  Neoforge" di docs tersebut:
  - repository `https://maven.wispforest.io/releases/`, `https://maven.su5ed.dev/releases`
    (transitive `org.sinytra:forgified-fabric-api`), dan `https://jitpack.io`
  - `implementation "io.wispforest:owo-lib-neoforge:${owo_version}"`
  - Catatan implementasi: MDG 2.0.91 tidak punya konfigurasi `accessTransformer` /
    `interfaceInjectionData`; AT/aw owo sudah dibawa jar-nya sendiri, jadi baris itu
    dihapus dan hanya `implementation` yang dipakai (CI sudah membuktikan resolusi ini).
- Kandidat versi ter-pin: **`0.12.15.6-beta.1+1.21`** (line `+1.21` terbaru di Maven
  Wisp Forest; statusnya beta). Verifikasi kompatibilitas 1.21.1 adalah gerbang Fase 0.
- Dependency owo dideklarasikan **mandatory** di `neoforge.mods.toml`.
- **Deviasi tercatat:** config **tidak** memakai owo-config. Alasan: annotation processor
  owo-config adalah risiko build buta lewat CI, sementara owo-ui adalah inti kebutuhan.
  Config memakai **NeoForge `ModConfigSpec`**: `HeroesConfig` (COMMON, balance gameplay)
  dan `ClientConfig` (CLIENT, preferensi HUD: bar, panel, pasif, posisi panel, skala).
  owo-ui tetap menjadi satu-satunya GUI library mod.
- **Cloth Config tidak dipakai.** JEI hanya opsional (`compileOnly`) untuk integrasi resep.
- Disclaimer versi: docs terbaru sering menargetkan MC > 1.21.1 (mis. API
  `GuiGraphicsExtractor`/`SubmitNodeCollector` bukan API 1.21.1). Setiap API wajib dicek
  terhadap javadoc **1.21.1** NeoForge.

### 4.2 Design system "Stormforge UI" — bukan gaya Minecraft

Seluruh UI milik mod ini memakai bahasa desain baru; permukaan & tombol bawaan vanilla
(`VANILLA_TRANSLUCENT`, `DARK_PANEL`, tekstur tombol batu) **dilarang** sebagai tampilan
akhir (hanya boleh untuk debugging sementara):

- Palet: latar `#070B14`, panel `#0D1422`, border nonaktif `#24344D`, aksen cyan listrik
  `#63D8FF`, aksen petir `#FFE45C`, teks `#E8F1FF`, teks redup `#8EA3BF`, bahaya `#FF6970`.
- Bentuk: panel datar border 1px + aksen sudut (goresan L) + bar aksen kiri 3px, digambar
  lewat custom `Surface` lambda owo. Bentuk kotak tegas, tanpa sudut membulat.
- Komponen kustom: tombol, kartu ability, slider, dan toggle digambar sendiri di atas
  komponen owo (fill datar, border menyala saat hover, label bergeser 1px saat ditekan).
- Motion: panel masuk dengan fade/slide singkat (animasi owo), bar beranimasi lerp,
  shine menyapu saat penuh.
- Font tetap font bitmap bawaan game demi keterbacaan di semua skala GUI — yang dirombak
  total adalah layout, warna, bentuk, surface, dan motion. Penggantian font adalah opsi
  fase lanjut yang butuh lisensi font tersendiri.
- Scope: yang dirombak adalah semua layar milik mod ini. Layar bawaan game (Controls,
  pause) tidak diubah.

### 4.3 HUD in-game: bar Daya, logo sayap, dan panel daftar skill kiri

**Catatan batasan owo-ui:** owo-ui adalah framework **Screen** yang mengambil alih input,
sehingga HUD yang harus terlihat *saat bermain* digambar via `GuiLayer` NeoForge dengan
**kode gambar dan token desain yang sama** dengan komponen owo. Identitas visualnya satu.

**A. Cluster tengah — progress bar Daya + logo sayap di bawahnya**

- Progress bar horizontal tepat di atas hotbar, lebar 182px (mengikuti hotbar), tinggi 12px
  termasuk border. Track gelap bersegmen tiap 10 Daya; isi bergradasi cyan → putih-kuning;
  tekstur energi mengalir; ikon petir di kiri; label `DAYA xx%` di kanan.
- State: 0 = redup + pengingat "tersambar petir untuk mengisi Daya" (armor tetap dipakai,
  hanya tanpa kekuatan); 1–99 = isi normal; **100 = border berdenyut kuning + teks
  "DAYA PENUH"** (bukan mode Overdrive). Isi ter-interpolasi halus
  di client menuju nilai server; lonjakan sambaran menampilkan teks melayang `+50 DAYA`;
  percobaan skill tanpa daya membuat bar bergetar + border merah.
- **Logo sayap Gundala dipasang tepat di bawah bar**, sejajar tengah terhadap bar
  (±36×20px pada skala normal), dengan cluster digeser cukup ke atas agar tidak menabrak
  baris hearts/hunger/armor vanilla. Warna sayap mengikuti isi Daya: redup saat 0, makin
  terang seiring terisi, menyala berdenyut saat penuh. Sembunyi bersama bar saat
  spectator/mati/F1 atau saat full set tidak terpakai — tetapi **tetap tampil (redup) saat
  full set terpakai dengan Daya 0**, supaya pemain tahu cara mengisi Daya.
- Chip ability di samping bar **dihapus** — fungsinya dipindah ke panel kiri (poin B).

**B. Panel daftar skill hero — sisi kiri layar**

Panel vertikal Stormforge (non-interaktif; tidak pernah mengambil alih mouse/keyboard),
menempel di tepi kiri, default **tengah kiri** (`LEFT_CENTER`).

- Header: teks `GUNDALA` (emblem ada di tiap baris, jadi header tidak memakai emblem lagi).
- Baris ability aktif (3): slot icon 24px berisi **logo sayap Gundala yang sama untuk
  semua skill** (`textures/gui/gundala_emblem.png`), nama skill, keycap berisi label
  `KeyMapping` aktif (mengikuti rebind pemain, lebar keycap mengikuti teks), dan baris
  kecil berisi biaya Daya + status cooldown.
  - Status per baris mengikuti server: redup + biaya merah bila Daya kurang; tertutup
    lapisan gelap proporsional + sisa detik bila cooldown; menyala penuh bila dapat dipakai.
  - Icon sayap yang sama untuk semua skill adalah keputusan final — **tidak** memakai foto
    per skill dan tidak memakai sprite berbeda per skill. Pembeda baris adalah nama,
    keycap, dan angka biaya/cooldown.
- Bagian pasif di bawah garis pemisah, lebih kecil, ditandai `PASIF` tanpa keycap:
  Serapan Petir, Fall Recovery, Fatal Save.
- Hanya tampil saat full set terpakai (termasuk saat Daya 0, dengan semua baris redup);
  ikut sembunyi saat spectator/mati/F1 atau saat full set tidak lengkap.
- Config sisi client (`ClientConfig`, ModConfigSpec CLIENT): tampil/sembunyi bar, tampil/
  sembunyi panel, tampilkan pasif atau tidak, preset posisi (`LEFT_CENTER`, `TOP_LEFT`,
  `BOTTOM_LEFT`), dan skala cluster HUD. Tombol HUD di layar detail membalik panel dan
  menyimpan file config.

### 4.4 Layar detail hero — `GundalaDetailScreen`

Code-driven (`BaseOwoScreen<FlowLayout>`), dibuka dari item buku "Catatan Sancaka":

- **Rail kiri:** potret Gundala, **logo sayap Gundala**, checklist kelengkapan full set yang
  terbaca live dari equipment pemain, dan `PowerBarComponent` (turunan `BaseComponent`
  owo, bar horizontal besar) **dengan logo sayap di bawahnya** — konsisten dengan HUD.
- **Area kanan:** scroll container berisi kartu tiap skill (aktif + pasif): icon sayap,
  nama, biaya Daya, cooldown, deskripsi, label keybind dinamis dari mapping aktif, dan
  status terkunci/terbuka berdasarkan Daya tersinkron.
- Tombol membuka layar config owo-config, tombol tutup gaya Stormforge.
- Logo tameng utuh mod (§5.4) dipakai sebagai header branding layar-layar milik mod.

## 5. Kostum, Model 3D, dan Creative Tab

### 5.1 Sumber kostum

- Skin sumber adalah file 64×64 milik pemilik: `/home/void/Downloads/gundala-costum.png`
  (salinan repo: `design/gundala/source-skin.png`). Skin ini memuat layer dasar **dan**
  layer luar/overlay (hat, jacket, sleeve, legguards) — **keduanya wajib ikut**.
- Pemotongan dilakukan dengan skrip gambar (Python/Pillow, bukan build Gradle) dari
  salinan repo tersebut, memakai definisi kotak UV skin standar 64×64: untuk setiap
  bagian tubuh, wajah kotak dasar+overlay digabung per wajah (alpha composite overlay di
  atas dasar) lalu ditulis ke atlas armor 64×32.

### 5.2 Atlas armor hasil potongan

Dua file bersama untuk satu `ArmorMaterial` `gundala`:

| File | Isi (UV armor vanilla) |
|---|---|
| `gundala_layer_1.png` (64×32) | Kepala (0,0 32×16) untuk helmet; badan (16,16) + lengan kanan (40,16) untuk chestplate; kaki kanan (4,16) bagian bawah untuk boots |
| `gundala_layer_2.png` (64×32) | Badan bagian bawah/pinggang + kaki (leggings) |

Catatan jujur: model armor vanilla memakai texture lengan/kaki kanan yang dicerminkan
untuk sisi kiri, jadi detail asimetris sisi kiri skin bisa hilang — untuk kostum ini
(kombinasi berdasarkan composite per wajah tetap diterapkan) dapat diterima; migrasi ke
model 3D khusus pemain adalah pekerjaan fase GeckoLib nanti, bukan MVP.

### 5.3 Item armor wajib model 3D asli, serong miring

- Keempat item (helmet, chestplate, leggings, boots) terdaftar sebagai item terpisah
  dengan material yang sama, tetapi model itemnya adalah **model 3D sungguhan** yang
  dibangun dari definisi kotak yang sama dengan armor yang dipakai player (kepala hollow,
  torso + sleeve, pinggang + dua kaki, dua boots; tanduk menjadi geometri melengkung
  samping kepala). Texture model menunjuk atlas §5.2.
- Transformasi konteks **GUI** memutar model secara three-quarter serong (depan + sisi +
  atas terlihat, miring jelas — bukan frontal tegak); transformasi tangan/tanah/item-frame
  dituning terpisah agar tidak terdistorsi. Sudut GUI adalah satu set angka yang dituning
  dari screenshot inventory setelah jar CI terpasang di XMEN.
- Route implementasi model 3D (item model JSON dari definisi kotak vs custom item
  renderer berbasis ArmorModel) dipilih pada **spike Fase kostum** dengan bukti
  screenshot inventory; yang terlarang adalah gambar datar.
- **Icon flat 2D frontal dari sesi percobaan sebelumnya (`textures/item/gundala_*.png`
  hasil crop wajah) ditolak dan tidak boleh direferensikan model final.** File draft
  tersebut dihapus/diganti saat fase kostum dikerjakan; skrip generator di
  `design/gundala/tools/` diperbarui mengikuti aturan baru ini.

### 5.4 Creative tab khusus + logo

- Satu `CreativeModeTab` khusus mod (judul terjemahan `creativetab.rzfanheroes.main`,
  ID/EN "Rzfan's Heroes"), isinya: 4 armor Gundala, `charged_coil`, buku Catatan Sancaka.
  Registrasi lewat `DeferredRegister<CreativeModeTab>` / event NeoForge 1.21.1.
- **Icon tab = tameng emas logo mod** (gambar perisai+pedang emas di atas latar gelap):
  karena slot tab kecil (±20px), yang dipakai adalah **crop emblem perisai saja**, diturunkan
  menjadi texture item 32×32/64×64 dengan downscale halus. Logo utuh (termasuk teks
  RZFAN'S HEROES) disimpan sebagai `textures/gui/mod_logo.png` untuk branding layar detail/config.
- Icon tab hanya bisa berupa ItemStack: dibuat satu item khusus `rzfan_heroes_logo`
  (texture emblem di atas) yang hanya berfungsi sebagai icon tab — **tidak** dimasukkan ke
  isi tab mana pun dan tidak diperoleh dari creative inventory.
- **Sayap petir merah-biru adalah logo karakter Gundala**: diturunkan menjadi
  `textures/gui/gundala_emblem.png` transparan (latar terang dibuang, outline dipertegas
  untuk ukuran kecil) dan dipakai di: bawah bar Daya (§4.3A), icon semua skill di panel
  kiri (§4.3B), dan layar detail (§4.4). Bukan icon item armor dan bukan icon tab.

### 5.5 Bahan & resep

- Bahan konduktif bertema elektronik bikinan Sancaka: copper, lightning rod, amethyst
  shard, redstone. Item antara: `charged_coil` (rangkaian penyalur energi).
- Resep memakai datagen (jalur `data/<modid>/recipe/` pada 1.21.x).
- Statistik `ArmorMaterial` (defense/toughness/durability) cukup kuat untuk hero survival,
  dapat diatur lewat config bila perlu.

## 6. Arsitektur yang Dianjurkan

```
id.rzfan.heroes
├── RzfanHeroes.java               ← @Mod entry point, registrasi DeferredRegister
├── init/
│   ├── ModItems.java              ← 4 armor + charged_coil + buku + item logo tab
│   ├── ModCreativeTabs.java       ← tab khusus mod, icon tameng emas (§5.4)
│   └── ModAttachments.java        ← AttachmentType hero (Daya, cooldown, timestamp sambaran/cast)
├── hero/
│   ├── GundalaPowers.java         ← 3 skill aktif + gerbang Daya + antrean sambaran AoE
│   └── HeroData.java              ← data tersinkron: Daya, cooldown, strikeTick, castTick
├── network/                       ← payload generik AbilityPacket(id) + sync attachment
├── event/                         ← handler sambaran petir, equipment change, tick decay
├── config/                        ← model owo-config + wrapper ter-generate
└── client/
    ├── gui/
    │   ├── GundalaDetailScreen.java        ← BaseOwoScreen code-driven
    │   ├── component/PowerBarComponent.java
    │   └── style/StormUi.java              ← palet, surface & komponen kustom
    ├── hud/
    │   ├── PowerBarHudLayer.java           ← bar Daya + logo sayap di bawahnya
    │   ├── HeroSkillListHudLayer.java      ← panel kiri daftar skill + key (§4.3B)
    │   └── StrikeFlashHudLayer.java        ← bingkai listrik tepi layar (§3.6B, FPS)
    ├── key/ModKeyMappings.java             ← R/X/H (+ cadangan), kategori Rzfan's Heroes
    └── render/
        ├── LightningArcRenderer.java       ← generator busur & beam bersama
        ├── HandLightningLayer.java         ← busur tangan TPS (+ Mixin FPS)
        ├── BodyElectricLayer.java          ← selimut listrik sekujur tubuh (TPS)
        └── FirstPersonHandLightningMixin.java ← sisipan FPS di ItemInHandRenderer
```

Prinsip: semua keputusan damage/biaya/cooldown di server; client hanya mengirim intent.
Attachment serializable dan disinkronkan ke pemilik + tracking player (agar VFX dan
timestamp sambaran/cast pemain lain terlihat oleh yang melihatnya).

## 7. Lingkungan Pengujian

- Instance uji pemilik: **XMEN** di FreesmLauncher, path mods pada §2.3.
- Skenario uji manual minimum setelah jar dari CI terpasang:
  1. `/weather thunder` lalu `/summon lightning_bolt` tepat di posisi pemain full set →
     Daya naik +50, selimut listrik sekujur tubuh muncul (cek FPS: lengan + tepi layar;
     TPS/F5: seluruh tubuh), bar terisi, sayap di bawah bar menyala mengikuti Daya.
  2. Trident Channeling dilempar ke pemain saat badai → jalur yang sama memberi Daya.
  3. Ketiga skill gagal saat Daya 0 (pesan actionbar, bar bergetar, tanpa potongan Daya);
     panel kiri menampilkan biaya merah dan keycap yang benar.
  3b. **Memakai full set dengan Daya 0 di cuaca cerah**: armor berfungsi sebagai armor
     biasa (defense/durability normal), HUD hero tampil redup, TIDAK ada skill maupun VFX
     kekuatan yang aktif. Ini harus terasa wajar, bukan seperti bug.
  3c. Memakai armor Gundala sebagian (mis. hanya chestplate): armor tetap berfungsi normal,
     HUD hero dan semua skill tidak muncul.
  4. Lightning Fist: busur kepalan→target terlihat di FPS dan TPS.
  5. Sambaran Dua Tangan: kedua tangan terangkat, dua beam dari telapak terlihat di FPS
     dan TPS, pemain lain melihat pose+beam yang sama.
  6. Sambaran Badai di arena mob kecil → tiap mob hostile tersambar berurutan.
  7. Panel kiri: rebind satu skill di Controls → label keycap panel ikut berubah; ganti
     preset posisi panel di config berfungsi.
  8. Inventory: keempat armor tampil sebagai **model 3D serong miring** (bukan gambar
     datar), visor emas helmet terbaca; item dipegang/dijatuhkan tetap 3D.
  9. Creative inventory: tab "Rzfan's Heroes" ada dengan icon tameng emas, isinya benar,
     item logo tab tidak muncul sebagai item yang bisa diambil.
  10. Lepas satu bagian armor → panel, bar, sayap, dan semua skill hilang/nonaktif, tetapi
      sisa armor yang masih terpasang tetap berfungsi sebagai armor biasa.
  11. Server: pastikan tidak ada pemuatan class client di dedicated server (owo terpasang).
- GameTest NeoForge di CI adalah pekerjaan fase lanjut, bukan syarat MVP.

## 8. Tahapan Eksekusi

1. **Fase 0 — Repositori & gerbang verifikasi:** buat repo `Rzfan03/Rzfan-Heroes`; commit
   PRD ini sebagai `PRD.md` root + simpan master logo (tameng & sayap) ke `design/gundala/`;
   scaffold MDK 1.21.1 + integrasi owo (versi ter-pin, runtime library, config processor);
   workflow GitHub Actions; buktikan run CI hijau dan artifact `rzfan-heroes-deploy` bisa
   diunduh dan terpasang di instance XMEN. **Tidak ada build lokal di fase mana pun.**
2. **Fase 1 — Kostum dulu:** potong skin (§5.1–5.2) menjadi atlas armor; bangun model 3D
   serong (§5.3, spike route + screenshot); `ArmorMaterial` + 4 item + `charged_coil` +
   buku; **creative tab + icon tameng** (§5.4); resep datagen; lang `id_id`/`en_us`.
   Hapus referensi icon flat draft lama. Deploy ke XMEN dan verifikasi visual (inventory,
   creative tab, dipakai di player) sebelum lanjut.
3. **Fase 2 — Sistem Daya:** Attachment + sync, handler sambaran petir (satu-satunya
   sumber Daya), decay, deteksi full set sebagai identitas hero (bukan gerbang kekuatan —
   lihat §3.1), Fall Recovery & Fatal Save.
4. **Fase 3 — Skill aktif:** Lightning Fist, Sambaran Dua Tangan (pose + beam), Sambaran
   Badai (AoE + antrean petir); networking server-authoritative; keybind `R/X/H`.
5. **Fase 4 — VFX:** busur tangan TPS/FPS, selimut listrik sekujur tubuh + bingkai tepi
   layar FPS, beam dua tangan, partikel spark.
6. **Fase 5 — UI:** HUD bar Daya + sayap di bawahnya, panel kiri daftar skill (§4.3B),
   `GundalaDetailScreen` owo dengan Stormforge UI, layar config owo-config, JEI opsional.
7. **Fase 6 — Kostum 3D pemain (setelah skin/model final siap):** migrasi armor yang
   dipakai player ke GeckoLib; gameplay dan icon item tidak berubah konsepnya.

## 9. Risiko dan Keputusan yang Masih Terbuka

- Versi owo line `+1.21` berstatus beta — bila bermasalah, pilihan mundur terbatas pada
  jalur integrasi owo-config saja; owo-ui sebagai GUI library tetap dipertahankan.
- Route model 3D item armor (§5.3) dan pose dua tangan (§3.6C) adalah dua spike teknis
  dengan gerbang bukti berupa screenshot di XMEN; fallback minimum masing-masing adalah
  model renderer berdasar ArmorModel vanilla dan beam dari posisi tangan aktual.
- Kelangkaan sambaran alami (diterima pemilik): tidak ada jalan pintas selain badai &
  Channeling.
- Angka balance awal (Daya per sambaran, decay, biaya/cooldown skill, radius/jangkauan)
  adalah default yang dapat diubah lewat config tanpa mengubah kode.
- File master kedua logo harus tersedia di repo (§2.1); bila lampiran chat tidak dapat
  diakses agent build, minta pemilik menaruhnya di `design/gundala/`.
- Gundala adalah karakter BumiLangit; proyek ini fan-made non-komersial. Jangan menjual
  mod atau asetnya tanpa lisensi.

## 10. Kriteria Selesai MVP

- Repo `Rzfan03/Rzfan-Heroes` ada, PRD ini ada di root repo, workflow CI hijau dari push,
  artifact `rzfan-heroes-deploy` terunduh dan **jar terpasang di folder mods XMEN** §2.3.
- Di dalam game, dengan full set Gundala:
  - Kostum bisa dipakai siapa saja sebagai armor biasa, **dengan atau tanpa kekuatan**;
    memakainya tidak otomatis memberi skill.
  - Daya hanya naik lewat sambaran petir (alami/Channeling) saat full set; tanpa Daya
    semua skill aktif tertolak tanpa penalti, HUD tampil redup.
  - **Hanya 3 ability aktif** yang berfungsi: Lightning Fist, Sambaran Dua Tangan
    (kedua tangan terangkat + beam), Sambaran Badai (petir langit ke banyak musuh).
  - Busur tangan terlihat di FPS & TPS proporsional dengan Daya; sambaran memicu selimut
    listrik sekujur tubuh ±1 detik.
  - HUD: progress bar Daya horizontal dengan **logo sayap di bawahnya**; **panel kiri**
    menampilkan daftar skill + label key aktif/icon sayap/status biaya-cooldown.
  - Layar detail owo menampilkan detail Gundala dengan Stormforge UI.
- Kostum: 4 armor item ber-**model 3D serong** memakai atlas hasil potongan
  base+overlay skin; **creative tab "Rzfan's Heroes"** ada dengan icon tameng emas dan
  isi yang benar; tidak ada icon flat 2D yang terpakai.
- Tidak pernah ada build yang dijalankan di lokal selama pengembangan.
