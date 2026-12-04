# SaveBite

## Aplikasi desktop

Di Windows, klik dua kali `Jalankan-SaveBite-GUI.cmd` dari folder proyek. Launcher membutuhkan JDK 17 atau lebih baru di PATH dan MySQL dengan database `savebite_db` sudah berjalan. Letakkan MySQL Connector/J di folder `lib/`; tabel dibuat otomatis saat aplikasi terhubung. Untuk menjalankan GUI dari terminal setelah kompilasi, gunakan `java -cp "out;lib/*" com.unsil.foodrescue.DesktopMain`.

GUI dan CLI membaca serta menyimpan data ke database MySQL yang sama. Kredensial default adalah `root` tanpa password; dapat diubah lewat environment variable `SAVEBITE_DB_URL`, `SAVEBITE_DB_USER`, dan `SAVEBITE_DB_PASS`. Setiap perubahan GUI langsung disinkronkan, dan tombol **Simpan data** tetap tersedia untuk penyimpanan manual. Gunakan tab **Stok**, **Donor**, **Penerima**, **Distribusi**, dan **Dampak** untuk menjalankan alur kerja. Waktu pada form menggunakan UTC dalam format ISO-8601.

## Aplikasi konsol

Kerangka proyek UAS PBO D22 dengan Java 17. Paket `model` menyimpan entitas, `service` menangani aturan dan penyimpanan MySQL, `ui` menangani konsol, dan `exception` menyimpan pengecualian domain.

Jalankan perintah berikut melalui PowerShell dari akar repositori dengan JDK 17 atau lebih baru. Menu CLI menyediakan pencatatan donasi, alokasi, konfirmasi, pembatalan, laporan dampak, serta penyimpanan data ke MySQL. Pilihan menu `9` menyimpan data, dan `0` keluar.

```powershell
$src = @(Get-ChildItem src,test -Recurse -Filter *.java | ForEach-Object FullName)
javac --release 17 -encoding UTF-8 -d out $src
java -cp "out;lib/*" com.unsil.foodrescue.Main
java -cp out com.unsil.foodrescue.TestRunner
```

TestRunner menjalankan 13 skenario domain dan CLI menggunakan fixture terisolasi. Tes tidak memerlukan MySQL yang berjalan.

Ikuti [Panduan Pengerjaan](PANDUAN_PENGERJAAN.md) untuk spesifikasi pengujian dan pelaporan.
