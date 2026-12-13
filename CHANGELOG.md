# Changelog remind+

Semua perubahan penting pada remind+ (dulu Poin Mandiri), dari yang terbaru.

## 3.16.0 — 14 Desember 2026
### Jadikan kegiatan sebagai pelajaran biasa
- Di Jadwal, ketuk istirahat atau kegiatan (misalnya "Student Presentation Preparation") lalu pilih **Jadikan pelajaran**.
- Pilih mata pelajarannya, atau buat mata pelajaran baru dengan nama kegiatan itu. Durasinya tetap sama, dan sesudah itu bisa diberi catatan, dijadikan ujian, dan ikut dihitung sebagai pelajaran.
- Tersedia di versi web/iPhone dan aplikasi Android.

## 4.0.0 — 12 Desember 2026
### Aplikasi Android ditulis ulang jadi native
- Aplikasi Android sekarang aplikasi native (Kotlin + Jetpack Compose). Tidak ada lagi tampilan web di dalamnya, jadi membuka aplikasi, pindah halaman, dan menggulir terasa lebih cepat.
- Akun dan data tetap sama: masuk dengan akun yang sama (email atau Google), dan semua tugas, ujian, jadwal, kas, pengingat, poin, dan riwayat tersinkron dengan versi web dan iPhone.
- Semua fitur ikut: Beranda (Utama, Kalender, Agenda, Statistik), Tugas, Ujian & Nilai, Jadwal (salin, bagikan QR, terima jadwal teman, impor PDF), Kas, Pengingat, Riwayat, dan semua bagian Pengaturan.
- Pembaca PDF jadwal sekolah ikut ditulis ulang di Kotlin dan dibaca langsung di perangkat. Hasilnya sama persis dengan versi web untuk jadwal biasa, jadwal 23–27 Nov, dan jadwal ASAS. Format lain tetap bisa dibaca Gemini dengan kunci API sendiri.
- Screensaver sekarang layar native: jam, cuaca, pelajaran sekarang + progres, sisa jadwal, agenda, hitung mundur, dan poin.
- Widget kecil dan widget besar tetap sama.
- Pasang di atas aplikasi lama: data, sesi masuk, tema, bahasa, dan kunci Gemini dipindahkan otomatis sekali saat pertama dibuka.
- Terima jadwal teman: buka link jadwal (atau bagikan link-nya ke remind+), atau tempel link-nya di menu Jadwal → Terima jadwal teman. Memindai QR langsung dari dalam aplikasi belum ada; pakai aplikasi Kamera atau Google Lens.
- Proyek bisa dibuka dan dijalankan langsung di Android Studio (folder `android/`).

## 3.15.0 — 26 November 2026
### Impor jadwal ujian dari PDF (mis. ASAS 30 Nov–3 Des)
- Pembaca PDF bawaan sekarang mengenali jadwal ujian sekolah:
  - judul kelas "Year 9" dianggap sama dengan Y9;
  - judul hari bertanggal seperti "Monday, 30 November 2026 (Lower Secondary)" ikut dibaca;
  - sel yang digabung untuk Year 7–9 juga terbaca.
- PDF yang hari-harinya bertanggal memakai tanggal dari PDF itu sendiri. Pilihan "Minggu ini/depan" dan "Ulangi" tidak dipakai.
- Untuk jadwal ujian (Assessment/ASAS/ujian/exam), setiap mata pelajaran ikut ditambahkan ke **Ujian**, lengkap dengan tanggal, jam mulai, dan pengingat belajar malam sebelumnya. Kamu bisa mematikannya di layar hasil baca.
- "Preparation/Persiapan" dicatat sebagai kegiatan, bukan pelajaran.
- Hasil untuk PDF jadwal biasa (lama dan baru) tetap sama.

## 3.14.2 — 22 November 2026
### Pembaca PDF bawaan mengenali jadwal versi baru
- Jadwal sekolah versi baru (satu halaman A4 berisi Senin–Jumat, hasil ekspor Google Sheets/Chrome, misalnya *Regular Schedule 23–27 Nov*) sekarang dibaca langsung di perangkat. Sebelumnya pembaca bawaan tidak mengenali file ini, jadi PDF-nya dikirim ke Gemini dan hasilnya berantakan.
- Perbaikan di pembaca PDF:
  - isi halaman yang disimpan sebagai daftar beberapa bagian;
  - posisi teks dan garis yang memakai skala atau dibalik;
  - teks yang ditulis huruf per huruf;
  - garis tabel yang digambar sebagai garis, bukan kotak tipis.
- Kolom jam yang dipakai sekarang kolom jam terdekat di kiri kelasmu. Baris pertama di bawah judul kelas juga ikut terbaca walaupun tertutup sel gabungan (misalnya Flag Ceremony untuk Y10–Y12).
- Saat mengubah hasil baca menjadi jadwal:
  - sel kosong dianggap lanjutan sel di atasnya, bukan istirahat;
  - blok yang sama yang terpecah beberapa baris (misalnya Flag Ceremony 15 + 70 menit) digabung jadi satu.
- Hasil untuk PDF jadwal yang lama tetap sama persis.

## 3.14.1 — 22 November 2026
### Perbaikan impor jadwal dari PDF: pelajaran terpotong jadi "Istirahat"
- Kalau hasil baca PDF punya celah kosong di antara dua sel, celah itu sekarang dianggap lanjutan blok sebelumnya (sel yang memanjang beberapa baris), bukan istirahat. Contohnya, Biology 08.40–09.15 lalu kosong sampai 09.50 sekarang menjadi Biology 08.40–09.50 (2 sesi). Sebelumnya hasilnya Biology 1 sesi + "Istirahat 35 menit".
- Masalah ini muncul dari hasil baca Gemini (3.13.0–3.13.1), yang kadang hanya mengambil baris pertama dari sel pelajaran yang memanjang. Instruksi untuk Gemini juga diperjelas.
- Jadwal yang sudah telanjur salah bisa diperbaiki dengan impor ulang PDF, lalu pilih **Timpa semua**.

## 3.14.0 — 15 November 2026
### Masuk dengan Google
- Di layar **Masuk** dan **Daftar** sekarang ada tombol **Lanjut dengan Google**. Tidak perlu membuat password; nama diambil dari akun Google.
- Kalau email Google-mu sama dengan akun remind+ yang sudah ada, kamu masuk ke akun yang sama dan datanya tetap.
- Di aplikasi Android, login Google dibuka di browser lalu otomatis kembali ke remind+.

## 3.13.2 — 8 November 2026
### Perbaikan: impor PDF jadwal sekolah akurat lagi
- Gemini salah membaca jadwal sekolah yang padat (kolom Y9 tercampur dengan Y10, jam ngawur). Jadwal sekolah (*Regular Program Schedule*) sekarang kembali dibaca oleh pembaca bawaan di perangkat: tepat, instan, dan tanpa internet.
- Gemini hanya dipakai untuk PDF dengan format lain. Kunci API Gemini sekarang opsional.
- Kalau jadwalmu sudah diimpor dan hasilnya salah, impor ulang PDF-nya lalu pilih **Timpa semua**.

## 3.13.1 — 8 November 2026
### Perbaikan
- Jam di seluruh aplikasi (jadwal, pengingat, ujian) sempat tampil sebagai angka menit, mis. **420** bukan **07.00**. Sudah diperbaiki; data jadwalmu tidak berubah.

## 3.13.0 — 8 November 2026
### Impor jadwal dari PDF sekarang dibaca oleh Google Gemini
- **Jadwal → ⋯ → Impor dari PDF** sekarang membaca PDF dengan AI Google Gemini, jadi **format jadwal apa saja** bisa dibaca, tidak hanya *Regular Program Schedule*. Maksimal 14 MB.
- Butuh **kunci API Gemini** milikmu sendiri (gratis di [aistudio.google.com/apikey](https://aistudio.google.com/apikey)). Tempel sekali di jendela impor; kunci hanya disimpan di perangkat ini dan bisa diganti atau dihapus kapan saja.
- PDF dikirim ke Google hanya untuk dibaca, jadi fitur ini butuh internet. Hasilnya tetap dipratinjau dulu sebelum disimpan, lengkap dengan nama guru dan istirahat.
- Kalau model Gemini utama sedang sibuk, remind+ otomatis pindah ke model yang lebih cepat.
- Kalau nama kelas salah, aplikasi menampilkan daftar kelas yang ditemukan Gemini di PDF untuk dipilih.

## 3.12.0 — 6 November 2026
### Screensaver Android
- remind+ sekarang bisa jadi **screensaver** tablet: **Pengaturan → Tampilan → Screen saver → remind+**. Biasanya muncul saat tablet diisi daya.
- Screensaver menampilkan:
  - jam besar dan tanggal;
  - cuaca dan lokasi;
  - pelajaran sekarang dengan progres dan sisa menit, atau mode liburan kalau sedang libur;
  - sisa jadwal hari ini, atau jadwal hari sekolah berikutnya;
  - agenda terdekat (tugas, ujian, kas, pengingat);
  - hitung mundur;
  - poin, level, streak, dan tugas aktif.
- Tampilannya menyesuaikan posisi tablet (mendatar/tegak), diperbarui tiap 20 detik, dan isinya bergeser sedikit tiap menit supaya layar tidak *burn-in*. Mulai pukul 22.00 tampilannya diredupkan.
- Screensaver hanya membaca data dan tidak mengubah apa pun. Sentuh layar untuk menutupnya.
- Di **Atur → Widget & cuaca** ada tombol **Lihat screensaver** untuk pratinjau, dan **Buka pengaturan screen saver**.
- Perbaikan kecil: tugas yang baru lewat deadline kurang dari 1 jam sekarang tertulis "Terlambat X mnt", bukan "Terlambat 0 jam".

## 3.11.0 — 5 November 2026
### Aplikasi Android berjalan dari file di perangkat
- Semua file remind+ (halaman, kode, tampilan, ikon, dan font Plus Jakarta Sans) sekarang ada di dalam APK. Aplikasi Android terbuka tanpa mengunduh apa pun, jadi tetap jalan walau tidak ada internet atau GitHub Pages sedang bermasalah.
- File tetap dibuka di alamat yang sama dengan website, jadi data lokal, akun yang sudah masuk, link, dan QR jadwal tetap jalan. Tidak perlu masuk ulang dan tidak ada data yang pindah.
- Internet hanya dipakai untuk sinkron akun, cuaca, dan pencarian kota.
- Pembaruan aplikasi Android sekarang lewat APK baru. remind+ mengecek sekali sehari dan memberi tahu kalau ada build baru, dengan tombol **Unduh**. Kamu juga bisa mengeceknya sendiri di **Atur → Tentang → Cek pembaruan aplikasi**.
- Setiap perubahan aplikasi otomatis menghasilkan APK baru di Releases.

## 3.10.1 — 5 November 2026
### Pratinjau widget besar lebih lengkap
- Pratinjau di **Atur → Widget & cuaca** sekarang juga menampilkan blok pelajaran sekarang/berikutnya, lengkap dengan garis progres dan "sisa X menit", persis seperti di widget.
- Ada tombol **Contoh saat pelajaran** untuk melihat tampilan widget di tengah pelajaran, walaupun sedang di luar jam sekolah.
- Di luar jam sekolah ada penjelasan bahwa progres dan sisa menit hanya muncul saat pelajaran sedang berlangsung.

## 3.10.0 — 5 November 2026
### Widget besar Android: cuaca, lokasi, dan sisa jadwal hari ini
- Widget baru **"Jadwal hari ini + cuaca"** (4×4, bisa diubah ukurannya) untuk layar utama dan layar kunci:
  - tanggal, lokasi, dan cuaca sekarang (suhu, kondisi, suhu terendah/tertinggi, peluang hujan);
  - pelajaran sekarang atau berikutnya, dengan progres dan sisa menit seperti widget kecil;
  - sisa jadwal hari ini, termasuk istirahat. Jumlah baris menyesuaikan tinggi widget; setelah pulang sekolah, widget menampilkan jadwal besok.
- Lokasi cuaca bisa **Otomatis** (lokasi tablet, diperbarui saat aplikasi dibuka), **Pilih kota**, atau **Mati**. Pengaturannya ada di **Atur → Widget & cuaca**, lengkap dengan pratinjau widget. Ketuk cuaca di widget untuk langsung membukanya.
- Data cuaca dari Open-Meteo, gratis tanpa kunci API, diperbarui tiap 30 menit. Lokasi hanya disimpan di tablet.
- Widget kecil "Jadwal berikutnya" tetap ada dan tidak berubah. Kedua widget memakai data dan waktu pembaruan yang sama.
- Widget layar kunci hanya bisa dipasang kalau One UI tabletmu mengizinkan widget aplikasi lain di layar kunci.
- Butuh APK Android terbaru dari halaman Releases.

## 3.9.3 — 5 November 2026
### Hapus semua jadwal minggu ini
- Menu **Jadwal → ⋯ → Hapus semua jadwal minggu ini** mengosongkan semua hari di minggu yang sedang dibuka, setelah konfirmasi.
- Ujian dan tugas tidak ikut terhapus, dan ada tombol **Batalkan** kalau berubah pikiran.

## 3.9.2 — 5 November 2026
### Perbaikan impor PDF: durasi pelajaran sesuai PDF
- Pelajaran yang tidak sepanjang 1 sesi, seperti HRT 15 menit, sekarang tetap 15 menit. Sebelumnya dibulatkan jadi 1 sesi (35 menit), sehingga semua jam setelahnya mundur 20 menit.
- Pelajaran seperti ini ditandai dengan menit (mis. *15′*), dan tombol −/+ mengubahnya per 5 menit.
- Durasinya ikut terbawa saat jadwal dibagikan lewat QR atau link.
- Kalau jadwalmu sudah diimpor sebelumnya, impor ulang PDF-nya lalu pilih **Timpa semua**.

## 3.9.1 — 1 November 2026
### Impor jadwal dari PDF, dibaca langsung di perangkat
- Menu **Jadwal → ⋯ → Impor dari PDF**: pilih PDF jadwal sekolah (format *Regular Program Schedule*), tulis kelasmu (mis. Y9), pilih mulai minggu ini/depan dan berapa minggu diulang (1–16).
- PDF dibaca oleh pembaca buatan sendiri di dalam aplikasi: tanpa server, tanpa AI, tanpa biaya, dan file tidak dikirim ke mana pun.
- Membaca mata pelajaran, kode guru, jam, istirahat, dan kegiatan, termasuk pelajaran beberapa jam dan sel gabungan (upacara, istirahat, makan siang).
- Nama mapel dicocokkan dengan yang sudah ada, termasuk ejaan yang sedikit berbeda. Kalau nama kelas salah, aplikasi menampilkan daftar kelas di PDF untuk dipilih.
- Hasilnya tampil sebagai pratinjau sebelum disimpan.
- Menggantikan versi AI di 3.9.0, yang dihapus beserta fungsi server `parse-schedule`.

## 3.8.0 — 20 Oktober 2026
### Beranda dibagi jadi tab
- Beranda sekarang punya menu **Utama | Kalender | Agenda | Statistik** di paling atas, dengan sorotan cair yang bergeser saat pindah tab. Tab terakhir diingat.
- **Utama:** peringatan, jadwal berikutnya, saldo poin, level & streak, rencana belajar hari ini.
- **Kalender:** kalender bulanan dan rincian hari.
- **Agenda:** hitung mundur dan agenda terdekat, dengan angka merah untuk agenda 3 hari ke depan.
- **Statistik:** poin 7 hari, ujian mendatang, tugas, dan aktivitas terbaru.

## 3.7.0 — 20 Oktober 2026
### Kalender bulanan pindah ke Beranda
- Kalender bulanan sekarang ada langsung di **Beranda**, lengkap dengan rincian hari yang dipilih. Halaman Jadwal kembali hanya tampilan mingguan.

### Timer belajar dihapus
- Menu **Belajar** (timer dan catat manual) dihapus dari navigasi, dan tombol "Mulai belajar" / "Belajar" di Beranda, Ujian, dan peringatan ujian ikut dihapus.
- Poin sekarang didapat dari tugas, belajar sebelum ujian (tombol **Sudah belajar**), rencana belajar, uang kas, dan pengingat.
- Pencapaian berbasis waktu belajar dihapus. Ringkasan mingguan menampilkan **hari aktif** sebagai pengganti waktu belajar.
- Riwayat belajar lama tetap tersimpan di Riwayat.

## 3.6.0 — 20 Oktober 2026
### Kalender bulanan
- Halaman Jadwal punya pilihan **Mingguan | Bulanan**. Pilihan terakhir diingat.
- Kalender sebulan penuh dengan penanda ujian, acara sekolah, deadline tugas, uang kas, dan hitung mundur. Hari libur ditandai pita hijau.
- Di tablet, nama agendanya langsung tampil di dalam kotak tanggal. Di HP berupa titik warna.
- Ketuk tanggal untuk melihat pelajaran dan semua agenda hari itu. Ketuk agenda untuk membuka menunya, atau **Buka jadwal** untuk langsung ke jadwal hari itu.
- Geser kiri/kanan untuk pindah bulan, dan tombol **Hari ini** untuk kembali ke tanggal hari ini.

## 3.5.1 — 19 Oktober 2026
- Perbaikan: di tablet, judul ujian bisa terjepit jadi satu huruf per baris saat tombolnya banyak (Alarm HP, Kalender, Rencana, Belajar…). Sekarang judul selalu kebagian ruang dan tombol turun ke baris bawah bila tidak muat. Berlaku juga untuk daftar tugas, pengingat, dan kas.

## 3.5.0 — 18 Oktober 2026
### Warna aksen
- Atur → Tampilan → **Warna aksen**: pilih Ungu, Biru, Hijau, Pink, Oranye, atau Merah.
- Mengubah warna tombol, sorotan, gradasi saldo poin, cincin level, dan latar aurora di seluruh aplikasi, di tema terang maupun gelap, dengan animasi transisi melingkar.

## 3.4.0 — 18 Oktober 2026
### Mode libur
- Atur → **Mode libur**: catat libur semester atau hari raya (nama + tanggal mulai–selesai), bisa direncanakan jauh hari.
- Selama libur, pengingat pelajaran, pertanyaan PR, tagihan uang kas, dan pengingat kategori Sekolah berhenti. Ujian, tugas, acara, dan pengingat pribadi tetap jalan.
- Streak tidak putus selama libur. Widget jadwal menampilkan sisa hari libur, dan hari libur ditandai di Jadwal.

### Hitung mundur
- Kartu **Hitung mundur** di Beranda: ujian, acara sekolah, awal/akhir libur, dan hitung mundur buatan sendiri (misalnya study tour) dengan pilihan warna.

### Bagikan jadwal lewat QR
- Tombol QR di Jadwal membuat QR code dan link untuk minggu ini, minggu depan, atau 2 minggu, bisa termasuk jadwal ujian.
- Teman cukup memindai QR dengan kamera HP. remind+ terbuka dan menampilkan jadwalnya, lalu bisa diterima ke hari yang masih kosong atau menimpa semua. Mata pelajaran dan guru yang belum ada ikut ditambahkan.
- Bisa juga lewat Jadwal → ⋯ → Terima jadwal teman (pindai kamera bila didukung browser, atau tempel link).
- Pembuat QR ditulis sendiri untuk remind+, tanpa library luar.

## Android build 4 — 18 Oktober 2026
- Tombol Bagikan link memakai lembar bagikan Android.
- Izin kamera untuk memindai QR jadwal di dalam aplikasi.

## 3.3.0 — 18 Oktober 2026
### Panduan untuk pengguna baru
- Saat pertama kali masuk, muncul panduan singkat 7 langkah (bisa digeser) tentang poin, tugas, ujian, jadwal, pengingat, dan kas, lengkap dengan tombol izinkan notifikasi.
- Kartu **Mulai di sini** di Beranda: daftar 6 langkah pertama (notifikasi, foto profil, jadwal, tugas, ujian, timer) yang tercentang otomatis dan langsung membuka menu terkait.
- Panduan bisa dibuka lagi dari Atur → Tentang → Lihat panduan.

## 3.2.0 — 18 Oktober 2026
### Acara sekolah di Pengingat
- Kategori baru **Acara sekolah** di samping Sekolah dan Pribadi, lengkap dengan tab filternya.
- Contoh siap pakai: upacara bendera, class meeting, pentas seni, study tour, lomba, rapat orang tua, pembagian rapor, peringatan hari besar, libur sekolah.
- Acara satu kali bisa diberi tanggal **Sampai** untuk acara beberapa hari (mis. 22–24 Okt).

## 3.1.2 — 18 Oktober 2026
### Saran mata pelajaran ber-liquid glass
- Daftar saran mata pelajaran di Ujian dan Belajar kini berupa popover kaca dengan titik warna mapel dan nama guru, menggantikan daftar abu-abu bawaan Android.
- Saran tersaring sambil mengetik dan keyboard tidak tertutup saat memilih.

## Android build 3 — 18 Oktober 2026
### Widget di layar kunci
- Widget **Jadwal berikutnya** kini juga boleh dipasang di layar kunci, di perangkat yang mendukung widget layar kunci dari aplikasi lain.

## 3.1.1 — 18 Oktober 2026
### Animasi lebih lancar di aplikasi Android
- **Mode lancar** (default di aplikasi Android): latar aurora dibuat diam dan efek kaca diringankan, karena latar yang bergerak membuat kaca buram digambar ulang terus-menerus.
- Bisa dinyalakan/dimatikan di Atur → Tampilan.
- Aplikasi Android memakai akselerasi GPU dan pra-render agar animasi dan gulir lebih mulus.

## 3.1.0 — 18 Oktober 2026
### Aplikasi Android dengan widget layar utama
- remind+ kini tersedia sebagai aplikasi Android (APK) di halaman Releases GitHub.
- Widget layar utama **Jadwal berikutnya**: pelajaran sekarang dengan progres dan sisa waktu; setelah lewat setengah jalan, pelajaran berikutnya ikut tampil.
- Widget memperbarui dirinya sendiri di tiap pergantian pelajaran, walau aplikasi ditutup. Ketuk widget untuk membuka Jadwal.
- Pengingat dan alarm dijadwalkan langsung oleh Android, jadi tetap berbunyi walau aplikasi ditutup atau tablet baru dinyalakan ulang.
- Tombol unduh aplikasi Android di Atur → Tentang.

## 3.0.0 — 18 Oktober 2026
### Widget jadwal berikutnya
- Kartu baru di paling atas Beranda: pelajaran yang sedang berlangsung, lengkap dengan guru, catatan, dan sisa waktunya.
- Setelah pelajaran lewat setengah jalan, pelajaran berikutnya ikut tampil di bawahnya.
- Saat istirahat tampil "sampai jam …" dan pelajaran berikutnya; sebelum sekolah tampil pelajaran pertama; setelah sekolah tampil hari sekolah berikutnya.

### Rencana belajar ujian
- Tombol **Rencana** di tiap ujian: tulis bab atau topik, lalu remind+ membaginya ke hari-hari sebelum ujian.
- Hitung mundur H-n dan progres topik di daftar ujian.
- Kartu **Rencana belajar hari ini** di Beranda; tiap topik selesai +5 poin.

### PR dari jadwal
- Setelah pelajaran selesai, remind+ bertanya "Ada PR?" dengan pilihan pelajaran hari itu.
- Deadline PR otomatis diisi dengan pelajaran yang sama berikutnya di jadwal.

### Catatan pelajaran
- Tambahkan catatan di tiap pelajaran (mis. bawa kalkulator); tampil di jadwal dan di widget.

### Ringkasan mingguan
- Tiap Minggu sore dan Senin muncul ringkasan minggu: poin, waktu belajar, tugas, dan ujian minggu depan.
- Ringkasan lengkap (belajar per mata pelajaran, hari terbaik) bisa dibuka kapan saja dari Riwayat.

### Pencapaian
- 19 lencana, dari "Langkah pertama" sampai "Sebulan konsisten", di Atur → Pencapaian dan di kartu level Beranda.

### Pembeku streak
- Lindungi streak dengan 50 poin di hari kamu tidak sempat belajar (maksimal 2 kali per minggu).

### Pelacak nilai (opsional)
- Aktifkan nilai per mata pelajaran lewat tombol **Nilai** di daftar mata pelajaran & guru.
- Tab **Nilai** di menu Ujian: rata-rata, tren naik/turun, dan grafik kecil tiap mapel.
- Ujian yang sudah lewat bisa langsung diisi nilainya.

## 2.12.0 — 18 Oktober 2026
### 🥚 Rahasia
- Ada kejutan tersembunyi di Atur → Tentang. Petunjuk: logonya suka disentuh.

## 2.11.1 — 18 Oktober 2026
### Update lebih cepat masuk
- Aplikasi selalu mengecek versi terbaru ke server, tidak lagi memakai salinan lama hingga 10 menit.
- Saat versi baru siap, muncul tombol **Muat ulang** untuk langsung memakainya.

## 2.11.0 — 18 Oktober 2026
### Pengaturan dipisah per bagian
- Halaman Atur kini berupa menu ringkas: kartu profil dan 5 bagian (Tampilan, Pengingat & alarm, Poin & level, Data & cadangan, Tentang).
- Tiap bagian terbuka di halamannya sendiri dengan tombol kembali, dan isinya meluncur masuk dengan animasi liquid glass.
- Tiap baris menu menampilkan ringkasan pengaturannya (mis. tema dan bahasa yang dipakai).
- Ketuk kartu profil untuk foto, nama, password, sinkron, keluar, dan hapus akun.
- Ketuk Atur di menu bawah untuk kembali ke menu pengaturan dari bagian mana pun.

## 2.10.0 — 18 Oktober 2026
### Ujian terhubung dengan jadwal
- Ujian tampil langsung di Jadwal pada tanggal dan jamnya.
- Ujian yang jamnya jatuh di dalam satu pelajaran menempel ke pelajaran itu, dengan tanda **Ujian** berwarna oranye.
- Ujian di luar jam pelajaran tampil sebagai baris sendiri.
- Titik oranye di deretan tanggal menandai hari yang ada ujiannya.
- Tombol **Jadikan ujian** pada pelajaran langsung membuat ujian di tanggal dan jam itu, lengkap dengan pengingat belajar.
- Di menu Ujian, pilih pelajaran **dari jadwal** untuk mengisi nama dan jam ujian otomatis.
- Tombol kalender di tiap ujian membuka jadwal di tanggal ujian itu.
- Kartu jadwal di Beranda menandai pelajaran yang ada ujiannya.

## 2.9.0 — 18 Oktober 2026
### Foto profil
- Foto profil sekarang bisa diganti dari Atur: ketuk foto di kartu paling atas.
- Pilih foto dari galeri, lalu geser dan zoom untuk mengatur bagian yang dipakai.
- Atau pilih salah satu dari 24 emoji dengan 8 pilihan warna latar.
- "Pakai inisial" mengembalikan huruf depan nama seperti semula.
- Foto disimpan kecil (256 piksel) dan ikut tersinkron di akun.

## 2.8.1 — 18 Oktober 2026
### Jadwal: liquid glass & tampilan ringkas
- Sorotan kaca meluncur dan memantul saat pindah tanggal, seperti menu bawah.
- Isi hari bergeser masuk dengan efek buram, tanpa memuat ulang halaman.
- Geser jari ke kiri/kanan di area jadwal untuk pindah hari.
- Baris pelajaran lebih bersih; ketuk satu pelajaran untuk membuka tombol ubah.
- Istirahat tampil sebagai garis tipis, bukan kotak.
- Mata pelajaran & guru serta pengaturan jadwal pindah ke ikon di pojok kanan atas.
- Menu ⋯ berisi salin dari hari lain, salin minggu lalu, dan kosongkan hari.

## 2.8.0 — 18 Oktober 2026
### Jadwal pelajaran
- Menu baru **Jadwal**: jadwal diisi per tanggal karena berubah tiap minggu.
- Mata pelajaran dan guru Year 9 sudah terisi dari jadwal sekolah.
- Jam mulai berbeda tiap hari; 1 sesi = 35 menit, jam pelajaran dihitung otomatis.
- Istirahat dengan durasi bebas.
- Salin jadwal dari hari yang sama minggu lalu atau dari hari mana pun.
- Kartu jadwal hari ini (sekarang & berikutnya) di Beranda.
- Saran nama mata pelajaran di Ujian dan Belajar.
- Pengingat sebelum pelajaran (opsional, notifikasi biasa).
- Label "Jadwal" di Kas menjadi "Jadwal bayar".

## 2.7.0 — 18 Oktober 2026
### Sistem reward dihapus
- Menu Reward, reward tetap, dan kurs poin ke Rupiah dihapus.
- Poin, saldo, level, streak, riwayat, dan koreksi poin tetap utuh.
- Tombol Beranda menjadi "Tambah tugas" dan "Mulai belajar".
- Riwayat penukaran lama tetap tersimpan.

## 2.6.0 — 18 Oktober 2026
### Bahasa Inggris
- Pilihan bahasa di Atur → Tampilan → Bahasa / Language.
- Tombol EN / ID di layar masuk.
- Semua layar, notifikasi, dan alarm ikut diterjemahkan; format tanggal & angka menyesuaikan.
- Riwayat lama diterjemahkan saat ditampilkan.
- Perbaikan: tulisan "Setiap Setiap hari" dan tombol tema yang tertutup kartu di layar masuk (HP).

## 2.5.0 — 17 Oktober 2026
### Menu Pengingat
- Pengingat non-akademik: kategori Sekolah dan Pribadi.
- Contoh siap pakai (bawa baju olahraga, piket, ulang tahun teman, dll.).
- Berulang: sekali, harian, mingguan, bulanan, tahunan.
- Hanya notifikasi biasa (getar), tanpa sirene, agar beda dari alarm akademik.

## 2.4.0 — 17 Oktober 2026
### Pemilih kaca
- Dropdown, kalender, dan pemilih jam dibuat ulang dengan gaya kaca agar senada dengan desain.

## 2.3.0 — 17 Oktober 2026
### Dukungan iPhone/iPad
- Tombol "Pengingat iPhone" menyimpan pengingat ke Kalender (file .ics), karena Safari tidak bisa membuat alarm.
- Petunjuk memasang remind+ ke Layar Utama di iPhone/iPad.

## 2.2.0 — 17 Oktober 2026
### Liquid glass
- Kartu, menu, dialog, dan notifikasi transparan dengan latar buram.
- Latar aurora yang bergerak pelan.
- Sorotan menu cair dan animasi pegas di seluruh aplikasi.
- Angka +poin melayang, saldo menghitung naik, ganti tema dengan lingkaran meluas.
- Efek kaca dan animasi bisa dimatikan di Atur.

## 2.1.0 — 17 Oktober 2026
### Menu Kas
- Pengingat bayar uang kas: mingguan, harian (hari sekolah), atau bulanan.
- Catat tunggakan, bayar semua sekaligus, dan bonus poin bayar tepat waktu.
- Pengingat di hari bayar dan malam sebelumnya.

## 2.0.0 — 17 Oktober 2026
### Poin Mandiri menjadi remind+
- Nama, logo, dan desain baru dengan mode terang/gelap.
- Akun online (daftar, masuk, lupa password, hapus akun) lewat server Supabase.
- Data tersinkron di semua perangkat; data lama Poin Mandiri bisa dipindahkan ke akun.
- Mode tanpa akun tetap tersedia.

## 1.2.0 — 17 Oktober 2026
### Alarm darurat
- Alarm layar penuh dengan sirene dan getar untuk pengingat penting.
- Tombol "Alarm HP" untuk memasang alarm di aplikasi Jam Android.
- Notifikasi prioritas tinggi.

## 1.1.0 — 17 Oktober 2026
### Ujian & deadline
- Menu Ujian dengan pengingat belajar malam sebelum ujian dan bonus poin.
- Deadline tugas, pengingat sebelum deadline, dan potongan poin jika terlambat.

## 1.0.0 — 17 Oktober 2026
### Poin Mandiri
- Rilis pertama sebagai aplikasi web yang bisa dipasang di tablet.
- Tugas dengan tingkat kesulitan sendiri, poin saat selesai.
- Timer belajar dan catat belajar manual.
- Level, riwayat poin, dan koreksi poin.
- Reward tetap dan penukaran poin dengan kurs Rupiah.
- Cadangan dan pulihkan data.
