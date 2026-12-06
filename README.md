# FoodRescue

## Aplikasi desktop

Di Windows, klik dua kali `Jalankan-FoodRescue-GUI.cmd` dari folder proyek. Launcher membutuhkan JDK 17 atau lebih baru di PATH dan driver SQLite JDBC `sqlite-jdbc-3.54.1.0.jar` di folder `lib/`. Database lokal dibuat otomatis di `data/foodrescue.db` saat aplikasi pertama kali dijalankan; folder tersebut harus dapat ditulis. Untuk menjalankan GUI dari terminal setelah kompilasi, gunakan `java -cp "out;lib/*" com.unsil.foodrescue.DesktopMain`.

GUI dan CLI membaca serta menyimpan data ke file SQLite yang sama. Path database dapat diubah lewat environment variable `FOODRESCUE_DB_PATH`. Tabel dan foreign key dibuat otomatis; nilai desimal disimpan sebagai teks agar presisi `BigDecimal` tetap terjaga. Setiap perubahan GUI langsung disinkronkan, dan tombol **Simpan data** tetap tersedia untuk penyimpanan manual. Gunakan tab **Stok**, **Donor**, **Penerima**, **Distribusi**, dan **Dampak** untuk menjalankan alur kerja. Waktu pada form menggunakan UTC dalam format ISO-8601.

## Aplikasi konsol

Kerangka proyek UAS PBO D22 dengan Java 17. Paket `model` menyimpan entitas, `service` menangani aturan dan penyimpanan SQLite, `ui` menangani konsol, dan `exception` menyimpan pengecualian domain.

Jalankan perintah berikut melalui PowerShell dari akar repositori dengan JDK 17 atau lebih baru. Menu CLI menyediakan pencatatan donasi, alokasi, konfirmasi, pembatalan, laporan dampak, serta penyimpanan data ke SQLite. Pilihan menu `9` menyimpan data, dan `0` keluar.

```powershell
$src = @(Get-ChildItem src,test -Recurse -Filter *.java | ForEach-Object FullName)
javac --release 17 -encoding UTF-8 -cp "lib/*" -d out $src
java -cp "out;lib/*" com.unsil.foodrescue.Main
java -cp "out;lib/*" com.unsil.foodrescue.TestRunner
```

TestRunner menjalankan 13 skenario domain, SQLite, dan CLI menggunakan fixture terisolasi. Tes tidak memerlukan server database.

Ikuti [Panduan Pengerjaan](PANDUAN_PENGERJAAN.md) untuk spesifikasi pengujian dan pelaporan.
