# Panduan Pengerjaan FoodRescue
Gunakan paket yang telah ditentukan. Buka file Java melalui src/com/unsil/foodrescue/ kecuali petunjuk menyebut path lengkap. Pada akhir setiap langkah, jalankan ulang perintah PowerShell berikut dari akar repo.

```powershell
$src = @(Get-ChildItem src,test -Recurse -Filter *.java | ForEach-Object FullName)
javac --release 17 -encoding UTF-8 -cp "lib/*" -d out $src
java -cp "out;lib/*" com.unsil.foodrescue.Main
java -cp "out;lib/*" com.unsil.foodrescue.TestRunner
```
## Step 0 — Inisialisasi Git
**File** README.md, .gitignore

**Konsep** Struktur paket dan reproduksibilitas

Jalankan kompilasi awal. Buat repositori kosong dari akun Anda, lalu jalankan git init, git add ., git commit -m "Template FoodRescue", git branch -M main, git remote add origin <URL_REPO>, dan git push -u origin main.

**Verifikasi** Jalankan Main dan periksa banner. Jalankan git status.

## Step 1 — Custom exception
**File** src/com/unsil/foodrescue/exception/

**Konsep** Exception dan pemisahan kegagalan domain

Pertahankan konstruktor yang meneruskan pesan ke super. Gunakan ExpiredFoodException untuk batas waktu, InsufficientStockException untuk stok yang tidak cukup, dan InvalidAllocationException untuk ID, status, kebutuhan atau kecocokan yang tidak sah.

**Verifikasi** Uji pesan exception di TestRunner dengan assertThrows.

## Step 2 — Donor dan penerima
**File** model/Donor.java, kelas turunannya, model/Recipient.java

**Konsep** Inheritance, constructor overloading dan enkapsulasi

Validasi ID dan nama, pilih subtype donor dari type, periksa level 1–5, dan salin set penyimpanan. Kebutuhan tersisa harus nonnegatif dan sesuai unit. Saat restore, gunakan kuantitas dari detail batch.

**Verifikasi** Buat donor dengan dua konstruktor dan pastikan type serta getter sesuai.

## Step 3 — Hierarki makanan
**File** model/FoodItem.java, PreparedMeal.java, PackagedFood.java, FreshProduce.java

**Konsep** Abstraksi, interface dan overriding

Gunakan BigDecimal dan Instant. Implementasikan buffer 2/0/1 jam sebagai parameter simulasi. Hitung safeUntil dan urgensi. Jadikan batas waktu eksklusif dan validasi kondisi terverifikasi.

**Verifikasi** Dengan F01, safeUntil adalah 05:00Z. Uji waktu 04:59Z dan 05:00Z.

## Step 4 — Relasi dan koleksi
**File** model/DistributionBatch.java, AllocationItem.java, DistributionCenter.java

**Konsep** Komposisi, agregasi, asosiasi

Buat rincian melalui addItem, dan jangan berikan akses menjadikan item milik batch lain. Gunakan map per ID. Snapshot getter koleksi melindungi struktur map atau list. Pastikan transisi batch searah.

**Verifikasi** Coba duplikat ID, tambah detail sah, lalu pastikan getItems tidak dapat dimodifikasi.

## Step 5 — Pemeringkatan
**File** service/PriorityCalculator.java

**Konsep** Comparator, polymorphism dan PriorityQueue

Gunakan rumus Bab IV. Filter dulu kandidat yang tidak cocok. Skor memakai jumlah sebelum reservasi. Comparator skor turun dan ID naik. Gunakan poll untuk mengambil urutan, karena iterator antrean tidak menjamin urutan.

**Verifikasi** Uji data F01/R01/R02 dan buat dua kandidat dengan skor sama.

## Step 6 — Layanan dan SQLite
**File** service/FoodRescueService.java, DatabaseService.java

**Konsep** Pemisahan tanggung jawab, JDBC, transaksi dan penanganan kegagalan

Gunakan Clock. Validasi semua sebelum commit reservasi. Saat batal, cek PLANNED sebelum pemulihan. Simpan entitas dan relasi dalam transaksi SQLite dengan foreign key aktif. Load batch dan alokasi tanpa menjalankan ulang reservasi. Gunakan fixture terpisah untuk data uji.

**Verifikasi** Jalankan T03–T12 bertahap, termasuk simpan/muat ulang, proses restart, dan penolakan foreign key yang tidak valid.

## Step 7 — Antarmuka CLI
**File** ui/ConsoleMenu.java dan Main.java

**Konsep** Komposisi dependensi dan exception handling

Baca input sebaris, lalu parse secara eksplisit. Jalankan refresh sebelum aksi yang bergantung pada waktu. Laporkan IOException saat load atau save dan pertahankan state agar pengguna dapat mengulang simpan.

**Verifikasi** Jalankan Main, masukkan pilihan keliru, ulangi input, lalu simpan dan restart.

## Step 8 — Pengujian dan tangkapan layar
**File** test/com/unsil/foodrescue/TestRunner.java, laporan Word

**Konsep** Verifikasi dan ketertelusuran

Isi setiap metode uji dengan fixture baru dan Clock.fixed. Tangkap keluaran nyata untuk Bab IV. Isi hasil aktual Bab V dari observasi dan cantumkan lingkungan serta tanggal pengujian.

**Verifikasi** Jalankan TestRunner. Ganti seluruh BELUM DIIMPLEMENTASIKAN dengan hasil eksekusi nyata.

## Fixture dan target pengujian
Atur Clock.fixed(Instant.parse("2026-12-05T01:00:00Z"), ZoneOffset.UTC). Untuk kasus terlambat, buat Clock yang memajukan waktu simulasi. Gunakan data salinan agar seed asli tetap dapat dipakai. Periksa keseimbangan stok dan kebutuhan sebelum serta sesudah tiap operasi.

- T01 **Registrasi dan donasi valid**. Daftarkan D01 dan F01 berisi 40 PORTION, CHILLED terverifikasi. Jam 01:00Z. Target: F01 AVAILABLE dengan stok 40.
- T02 **Identitas duplikat**. Daftarkan D01 dua kali dengan nama berbeda. Target: InvalidAllocationException. Data D01 pertama bertahan.
- T03 **Batas persis**. Validasi F01 pada 05:00Z, tepat safeUntil. Target: ExpiredFoodException. Stok aktif tidak bertambah.
- T04 **Penyimpanan tidak terverifikasi**. Ubah storageVerified menjadi false pada lot baru. Target: Status REJECTED dan InvalidAllocationException. Lot tidak tampil di stok aktif.
- T05 **Kuantitas nol atau pecahan porsi**. Coba 0 dan 1,5 PORTION pada dua input. Target: Keduanya ditolak sebelum perubahan persediaan.
- T06 **Kapasitas unit terlampaui**. Stok PORTION 190 lalu masukkan 11 PORTION. Target: Donasi ditolak. Stok sebelumnya tetap 190.
- T07 **Prioritas deterministik**. Gunakan F01, R01 dan R02 pada 01:00Z, ETA 03:00Z. Target: R01 mendahului R02. Untuk skor identik, ID terkecil lebih dulu.
- T08 **Alokasi parsial**. Alokasikan 40 PORTION F01 dengan R01 butuh 30 dan R02 butuh 50. Target: Detail 30 dan 10. Stok 0, kebutuhan sisa 0 dan 40.
- T09 **Satuan tidak cocok**. Sediakan hanya R03 dengan kebutuhan KG untuk F01. Target: InvalidAllocationException. Batch dan reservasi tidak terbentuk.
- T10 **Konfirmasi dan pengulangan**. Konfirmasi batch 40 porsi sebelum batas, lalu ulangi. Target: 40 PORTION dilaporkan sekali. Pengulangan ditolak.
- T11 **Pembatalan karena terlambat**. Majukan Clock ke 05:00Z sebelum konfirmasi F01. Target: Batch CANCELLED, kebutuhan pulih, lot EXPIRED dan dampak 0.
- T12 **Simpan dan muat ulang**. Simpan batch diterima, restart, lalu coba generasi dengan foreign key rusak. Target: State dan dampak konsisten setelah restart. Snapshot rusak ditolak seluruhnya.

## Publikasi dan bukti
Perbarui tautan repository pada Lampiran A. Perbarui placeholder bukti pada Bab IV dan hasil aktual Bab V. Ekspor Word ke PDF setelah identitas dan bukti lengkap.
