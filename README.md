# SaveBite

## Aplikasi desktop

Di Windows, klik dua kali `Jalankan-SaveBite-GUI.cmd` dari folder proyek. Launcher membutuhkan JDK 17 atau lebih baru di PATH. Untuk menjalankan GUI dari terminal setelah kompilasi, gunakan `java -cp out com.unsil.foodrescue.DesktopMain`. Direktori data selain `data` dapat diberikan sebagai argumen pertama.

Gunakan tab **Stok**, **Donor**, **Penerima**, **Distribusi**, dan **Dampak** untuk menjalankan alur kerja. Pilih batch pada tabel untuk melihat detail, mengonfirmasi penerimaan, atau membatalkan alokasi. Tombol **Simpan data** menulis snapshot CSV. Waktu pada form menggunakan UTC dalam format ISO-8601, misalnya `2026-12-05T07:00:00Z`.

## Aplikasi konsol

Kerangka proyek UAS PBO D22 dengan Java 17 dan data contoh CSV. Paket `model` menyimpan entitas, `service` menangani aturan dan CSV, `ui` menangani konsol, dan `exception` menyimpan pengecualian domain.

Jalankan perintah berikut melalui PowerShell dari akar repositori dengan JDK 17 atau lebih baru. Menu CLI menyediakan pencatatan donasi, alokasi, konfirmasi, pembatalan, laporan dampak, serta penyimpanan snapshot. Pilihan menu `9` menyimpan data, dan `0` keluar. Direktori data default adalah `data`; direktori lain dapat diberikan sebagai argumen pertama ke `Main`.

```powershell
$src = @(Get-ChildItem src,test -Recurse -Filter *.java | ForEach-Object FullName)
javac --release 17 -encoding UTF-8 -d out $src
java -cp out com.unsil.foodrescue.Main
java -cp out com.unsil.foodrescue.TestRunner
```

TestRunner menjalankan 12 skenario domain dengan fixture terisolasi dan waktu simulasi tetap, serta satu uji integrasi input CLI dan simpan/muat ulang; T11 memajukan clock untuk menguji pembatalan kedaluwarsa. Data F01 memakai tanggal simulasi, bukan tanggal kalender saat program dijalankan. Jika pemuatan snapshot gagal, kesalahan dilaporkan dan CLI dibuka dengan state kosong tanpa mengubah sumber data. Kesalahan penyimpanan tidak menghapus state sesi sehingga pengguna dapat mencoba lagi.

Ikuti [Panduan Pengerjaan](PANDUAN_PENGERJAAN.md) untuk spesifikasi pengujian dan pelaporan.
