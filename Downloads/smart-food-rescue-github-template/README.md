# SaveBite

Kerangka proyek UAS PBO D22 dengan Java 17 dan data contoh CSV. Paket `model` menyimpan entitas, `service` menangani aturan dan CSV, `ui` menangani konsol, dan `exception` menyimpan pengecualian domain.

Jalankan perintah berikut melalui PowerShell dari akar repositori dengan JDK 17 atau lebih baru. Program mula-mula menampilkan banner. TestRunner menandai semua uji sebagai belum diimplementasikan.

```powershell
$src = @(Get-ChildItem src,test -Recurse -Filter *.java | ForEach-Object FullName)
javac --release 17 -encoding UTF-8 -d out $src
java -cp out com.unsil.foodrescue.Main
java -cp out com.unsil.foodrescue.TestRunner
```

Ikuti [Panduan Pengerjaan](PANDUAN_PENGERJAAN.md) hingga seluruh skenario benar-benar dijalankan. Data F01 memakai tanggal simulasi. Gunakan `Clock.fixed` dalam pengujian sesuai panduan.
