# LAPORAN TUGAS AKHIR
# PEMROGRAMAN BERORIENTASI OBJEK

## SaveBite: Smart Food Rescue and Distribution System (Tema D22)

**Dosen Pengampu:**
Rohmat Gunawan, M.T.

**Disusun Oleh:**
- Ghefira Aulia Azzahra (257006111041)
- Samara Shifa Novlindra (257006111042)
- Syayid Nur Fadillah (257006111062)

**PROGRAM STUDI INFORMATIKA**
**FAKULTAS TEKNIK**
**UNIVERSITAS SILIWANGI**
**2026**

---

## DAFTAR ISI

*(Di Microsoft Word, klik kanan pada bagian Daftar Isi lalu pilih **Update Field** setelah seluruh isi dan gambar dimasukkan.)*

---

## BAB I — PENDAHULUAN

### 1.1 Latar Belakang

Di sektor kuliner dan ritel—seperti restoran, hotel, maupun supermarket—sering kali tersisa makanan yang sebenarnya masih sangat layak konsumsi setelah jam operasional berakhir. Jenis makanannya pun beragam, mulai dari makanan siap saji, makanan kemasan, hingga bahan pangan segar. Di sisi lain, panti asuhan, dapur umum, dan komunitas masyarakat prasejahtera justru membutuhkan pasokan makanan tersebut. Masalahnya, tanpa pencatatan yang teratur, pengelola bantuan sering kewalahan mengecek makanan mana yang masih aman disalurkan, berapa stok tersisa, dan siapa penerima yang paling membutuhkan saat itu juga.

Persoalan pemborosan pangan ini bukan masalah kecil. Laporan *Food Waste Index Report 2024* dari United Nations Environment Programme (UNEP, 2024) mencatat sekitar 1,05 miliar ton sampah makanan dihasilkan secara global pada 2022, dengan 27% berasal dari layanan makanan dan 13% dari sektor ritel. Di Indonesia sendiri, kajian operasi *food bank* di Jakarta oleh Khairunisa et al. (2023) menunjukkan bahwa penyaluran surplus pangan dapat membantu kebutuhan masyarakat rentan, tetapi membutuhkan alur pemeriksaan kualitas, penyimpanan, serta pencatatan serah terima yang jelas agar makanan tetap aman dikonsumsi. Studi terbaru tentang program *food rescue* di perkotaan oleh Kurniawan et al. (2026) serta analisis penggunaan aplikasi penyelamatan pangan oleh Eitiveni et al. (2025) juga menegaskan pentingnya dukungan sistem informasi dalam menjembatani donatur dan penerima secara cepat dan transparan.

Dari kebutuhan tersebut, kami mengembangkan aplikasi **SaveBite** (dengan judul jendela desktop **FoodRescue**) pada paket Java `com.unsil.foodrescue`. Aplikasi ini membantu operator pusat distribusi mencatat data donor, penerima, dan stok makanan berlebih, memvalidasi batas kelayakan konsumsinya, menghitung urutan prioritas penerima secara otomatis, serta menyimpan seluruh riwayat penyaluran ke dalam database lokal SQLite. Seluruh logika bisnis dan entitasnya dibangun dengan pendekatan Pemrograman Berorientasi Objek (PBO) agar aturan tiap jenis makanan dan sumber donasi mudah dikelola.

### 1.2 Rumusan Masalah

1. Bagaimana mencatat stok makanan berlebih sesuai satuannya (`PORTION` dan `KG`) sekaligus memastikan makanan tersebut masih layak dan aman saat akan disalurkan?
2. Bagaimana menentukan urutan prioritas penerima bantuan dan membagi stok secara konsisten agar tidak terjadi pemakaian stok ganda?
3. Bagaimana menerapkan konsep PBO pada bahasa Java serta menyimpan data distribusi secara persisten menggunakan database SQLite?

### 1.3 Tujuan Pengembangan Aplikasi

1. Memudahkan pencatatan donasi makanan berlebih dari restoran, hotel, dan supermarket.
2. Menyediakan pemantauan stok makanan yang masih layak salur lengkap dengan batas waktu amannya.
3. Menyalurkan bantuan secara tepat sasaran melalui perhitungan prioritas otomatis yang mempertimbangkan waktu kedaluwarsa, tingkat kerentanan/urgensi penerima, dan kecukupan stok.
4. Menyediakan laporan dampak penyaluran berdasarkan makanan yang benar-benar sudah diterima.

### 1.4 Batasan Masalah dan Asumsi Sistem

Agar lingkup pengembangan tetap terfokus sesuai kebutuhan tugas akhir, sistem dibangun dengan batasan berikut:

- Aplikasi dioperasikan oleh satu admin koordinator pada satu pusat distribusi melalui antarmuka desktop Swing (`DesktopMain`) atau menu konsol (`Main`).
- Sistem belum menyediakan fitur autentikasi/login maupun portal terpisah untuk donatur dan penerima; permintaan dari donatur maupun penerima dicatat oleh admin koordinator.
- Data disimpan secara lokal pada database SQLite (`data/savebite.db`), sedangkan seluruh pencatatan waktu menggunakan zona UTC dalam format ISO-8601.
- Satuan `PORTION` hanya menerima bilangan bulat positif, sedangkan `KG` menerima bilangan desimal hingga tiga angka di belakang koma. Perhitungan laporan dampak dipisahkan per satuan.
- Status verifikasi kondisi penyimpanan diisi oleh admin saat pencatatan donasi, dan nilai *buffer* keamanan tiap jenis makanan merupakan parameter simulasi akademik.

---

## BAB II — OBJECT-ORIENTED ANALYSIS (OOA)

### 2.1 Analisis Permasalahan dan Solusi Sistem

Pada proses penyaluran makanan secara manual, ada tiga kendala utama yang sering muncul: makanan terlanjur melewati batas aman karena tidak dipantau waktunya, stok yang sama tidak sengaja dijanjikan ke dua penerima sekaligus, serta pembagian bantuan yang kurang adil karena tidak memakai kriteria prioritas yang jelas.

Sebagai solusinya, SaveBite membagi alur kerja menjadi empat tahap berurutan:
1. **Pencatatan master & donasi:** Admin mendaftarkan mitra donor, penerima bantuan (beserta kebutuhan dan kondisi penyimpanan yang sanggup mereka terima), serta stok makanan yang masuk.
2. **Pemeriksaan kelayakan otomatis:** Setiap makanan dihitung batas amannya berdasarkan jenis makanan dan status verifikasi penyimpanan. Jika penyimpanan belum terverifikasi, statusnya langsung ditolak (`REJECTED`). Jika melewati batas aman, statusnya otomatis berubah menjadi kedaluwarsa (`EXPIRED`).
3. **Alokasi berbasis prioritas:** Saat admin membuat rencana distribusi (*batch*), sistem hanya memilih penerima yang satuannya cocok dan fasilitas penyimpanannya sesuai, lalu mengurutkan mereka berdasarkan skor prioritas. Stok dan kebutuhan penerima langsung dikurangi saat *batch* berstatus `PLANNED`.
4. **Konfirmasi atau pembatalan:** Jika makanan sampai sebelum batas aman, status *batch* diubah menjadi `RECEIVED` dan masuk ke laporan dampak. Jika dibatalkan atau terlambat, stok dan sisa kebutuhan penerima dikembalikan seperti semula.

### 2.2 Aktor dan Aturan Bisnis

**Aktor yang Terlibat:**

| Aktor | Peran dalam Sistem |
| :--- | :--- |
| **Admin (Koordinator)** | Operator utama aplikasi (CLI maupun desktop GUI). Mengelola data donor, penerima, stok makanan, alokasi distribusi, konfirmasi penerimaan, pembatalan, hingga memantau laporan dampak. |
| **Donatur (Mitra Donor)** | Pihak penyedia makanan berlebih (restoran, hotel, dan supermarket) yang memberikan informasi jenis, jumlah, batas kedaluwarsa, dan kondisi penyimpanan makanan kepada admin. |
| **Penerima Bantuan** | Panti asuhan, dapur umum, atau komunitas masyarakat prasejahtera yang menerima bantuan sesuai kapasitas kebutuhan dan fasilitas penyimpanan mereka. |

*(Catatan: Kurir atau relawan berperan di lapangan untuk menyampaikan perkiraan waktu tiba/ETA dan kabar serah terima, lalu dicatat oleh admin di aplikasi sehingga tidak digambarkan sebagai aktor terpisah pada use case diagram.)*

**Aturan Bisnis Sistem:**

1. Setiap ID donor, penerima, stok makanan (*lot*), dan *batch* distribusi harus unik.
2. Jumlah makanan yang didonasikan harus lebih dari nol. Kapasitas stok aktif pusat dibatasi maksimal `200 PORTION` dan `100 KG` (termasuk stok yang sedang direservasi pada *batch* `PLANNED`).
3. Batas waktu aman penyaluran (`safeUntil`) dihitung dari waktu kedaluwarsa dikurangi *buffer* keamanan: makanan siap saji (`PreparedMeal`) memiliki *buffer* 2 jam, bahan segar (`FreshProduce`) 1 jam, dan makanan kemasan (`PackagedFood`) 0 jam.
4. Makanan hanya boleh masuk stok aktif (`AVAILABLE`) jika penyimpanannya sudah terverifikasi dan waktu sekarang maupun ETA pengiriman masih sebelum `safeUntil`. Jika waktu sudah mencapai atau melewati `safeUntil`, statusnya berubah menjadi `EXPIRED` dan *batch* `PLANNED` yang memakainya otomatis dibatalkan.
5. Penerima hanya masuk kandidat alokasi apabila satuannya sama dengan stok, masih memiliki sisa kebutuhan (`remainingDemand > 0`), dan menerima kondisi penyimpanan makanan tersebut (`AMBIENT` atau `CHILLED`). Skala kerentanan dan urgensi bernilai 1–5.
6. Satu *batch* distribusi hanya mengambil satu *lot* makanan, tetapi dapat dibagi ke satu atau beberapa penerima sekaligus. Status *batch* hanya dapat berubah satu arah dari `PLANNED` menjadi `RECEIVED` atau `CANCELLED`.
7. Pembatalan mengembalikan jumlah stok makanan dan sisa kebutuhan penerima sesuai jumlah yang dialokasikan. Laporan dampak hanya menjumlahkan *batch* yang berstatus `RECEIVED`.

### 2.3 Kebutuhan Sistem

**Kebutuhan Fungsional:**

| Kode | Nama Kebutuhan | Deskripsi Singkat |
| :--- | :--- | :--- |
| **F01** | Registrasi donor | Menyimpan data donor (`RESTAURANT`, `HOTEL`, `SUPERMARKET`) dengan ID unik. |
| **F02** | Registrasi penerima | Menyimpan kategori, skor kerentanan & urgensi (1–5), satuan, kebutuhan, dan kondisi penyimpanan yang diterima. |
| **F03** | Input donasi makanan | Mencatat *lot* makanan baru beserta donor asal, jenis, satuan, jumlah, kedaluwarsa, dan status verifikasi penyimpanan. |
| **F04** | Validasi kelayakan | Menolak makanan yang penyimpanannya belum terverifikasi (`REJECTED`) atau melewati batas aman (`EXPIRED`). |
| **F05** | Pencarian stok aktif | Menampilkan daftar makanan berstatus `AVAILABLE` yang masih layak salur (bisa disaring berdasarkan satuan). |
| **F06** | Pembaruan status otomatis | Memperbarui status makanan yang kedaluwarsa dan membatalkan *batch* `PLANNED` terkait secara otomatis. |
| **F07** | Pemeringkatan prioritas | Mengurutkan kandidat penerima yang memenuhi syarat menggunakan rumus skor berbobot. |
| **F08** | Alokasi otomatis | Membentuk *batch* distribusi dari satu *lot* makanan ke satu atau beberapa penerima tanpa melebihi stok maupun kebutuhan. |
| **F09** | Konfirmasi penerimaan | Mengubah status *batch* `PLANNED` menjadi `RECEIVED` jika waktu konfirmasi masih sebelum batas aman. |
| **F10** | Pembatalan alokasi | Membatalkan *batch* `PLANNED` serta mengembalikan stok makanan dan sisa kebutuhan penerima. |
| **F11** | Laporan dampak | Menghitung total makanan yang berhasil diterima (`RECEIVED`) per satuan (`PORTION` dan `KG`). |
| **F12** | Penyimpanan database | Memuat dan menyimpan seluruh data secara relasional ke database lokal SQLite. |

**Kebutuhan Nonfungsional:**

| Kode | Aspek | Kriteria |
| :--- | :--- | :--- |
| **NF01** | Portabilitas | Dibangun dengan Java 17 (Swing standar JDK) dan driver `sqlite-jdbc-3.54.1.0.jar` tanpa perlu menginstal server database terpisah. |
| **NF02** | Kemudahan penggunaan | Tersedia antarmuka desktop bertab yang jelas sekaligus menu konsol bernomor; kesalahan input ditangani dengan pesan peringatan tanpa menutup program. |
| **NF03** | Integritas data | Penyimpanan ke SQLite menggunakan transaksi database (`commit`/`rollback`) dan `PRAGMA foreign_keys = ON` agar relasi antar tabel tidak rusak. |
| **NF04** | Reproduksibilitas uji | Perhitungan waktu memakai abstraksi `Clock` sehingga skenario pengujian dapat dijalankan ulang dengan waktu simulasi tetap dan hasil konsisten. |
| **NF05** | Konsistensi antarmuka | Antarmuka konsol dan desktop GUI menggunakan layanan bisnis (`FoodRescueService`) dan lapisan penyimpanan (`DataStore`) yang sama. |

### 2.4 Use Case Diagram

*(Tempelkan gambar `docs/diagrams/01-use-case.png` dari repository di sini.)*

**Gambar 2.1.** *Use case diagram* sistem FoodRescue / SaveBite untuk aktor Admin, Donatur, dan Penerima Bantuan.

Diagram di atas menggambarkan cakupan analisis sistem secara menyeluruh. Admin mengelola data donatur, makanan, penerima, memverifikasi donasi, menentukan prioritas, mengelola distribusi, dan melihat laporan. Donatur berperan dalam pengajuan donasi, sedangkan Penerima Bantuan memantau informasi bantuan serta status distribusi.

Pada implementasi aplikasi saat ini, fungsi operasional utama (*Mengelola Data Donatur*, *Makanan*, *Penerima*, *Memverifikasi Donasi*, *Menentukan Prioritas*, *Mengelola Distribusi*, dan *Melihat Laporan*) telah berjalan penuh melalui menu konsol dan tab pada GUI. Sementara itu, beberapa fitur pada diagram analisis seperti *Login*, *Mengelola Profil*, *Memperbarui Data Donasi*, dan *Meminta Perbaikan Data Donasi* belum diimplementasikan karena aplikasi dijalankan langsung oleh satu operator koordinator.

### 2.5 Use Case Scenario

Berikut enam skenario utama yang merepresentasikan alur kerja sistem:

**1. UC01 — Registrasi Donor, Penerima, dan Input Donasi**
- **Aktor:** Admin, Donatur
- **Tujuan:** Mendaftarkan mitra donor, penerima bantuan, dan mencatat stok makanan baru.
- **Prakondisi:** Data identitas donor atau rincian makanan telah tersedia.
- **Alur Utama:**
  1. Admin memilih jenis donor (`RESTAURANT`/`HOTEL`/`SUPERMARKET`) lalu memasukkan ID, nama, dan kontak.
  2. Jika diperlukan, admin juga mendaftarkan penerima beserta kategori, tingkat kerentanan, urgensi, satuan, jumlah kebutuhan, dan kondisi penyimpanan yang diterima.
  3. Admin mencatat donasi makanan dengan memilih ID donor terdaftar, jenis makanan, satuan, jumlah, batas kedaluwarsa (UTC), kondisi penyimpanan, dan status verifikasi.
  4. Sistem memvalidasi kelayakan dan kapasitas stok pusat, lalu menyimpan data ke database.
- **Alur Alternatif:** Jika ID sudah dipakai, jumlah tidak sesuai satuan, atau kapasitas melebihi batas (`200 PORTION` / `100 KG`), sistem menampilkan pesan kesalahan dan menolak penyimpanan ke stok aktif.

**2. UC02 — Validasi Batas Kelayakan Konsumsi**
- **Aktor:** Admin
- **Tujuan:** Memastikan hanya makanan dengan penyimpanan terverifikasi dan waktu aman yang dapat didistribusikan.
- **Prakondisi:** Data *lot* makanan sudah memiliki jenis, waktu kedaluwarsa, dan status verifikasi penyimpanan.
- **Alur Utama:**
  1. Sistem menghitung `safeUntil` sesuai jenis makanan (dikurangi 2, 1, atau 0 jam).
  2. Sistem memeriksa apakah penyimpanan sudah terverifikasi (`true`).
  3. Sistem membandingkan waktu saat ini atau ETA distribusi dengan `safeUntil`.
- **Alur Alternatif:** Penyimpanan yang belum terverifikasi membuat status makanan menjadi `REJECTED`. Jika waktu sudah mencapai atau melewati `safeUntil`, status berubah menjadi `EXPIRED` dan *batch* `PLANNED` terkait dibatalkan otomatis.

**3. UC03 — Penentuan Prioritas dan Alokasi Distribusi**
- **Aktor:** Admin
- **Tujuan:** Membagikan stok makanan yang tersedia ke penerima yang paling membutuhkan secara otomatis.
- **Prakondisi:** Terdapat makanan berstatus `AVAILABLE` dan penerima dengan kebutuhan tersisa positif.
- **Alur Utama:**
  1. Admin memilih *lot* makanan yang tersedia, mengisi ID *batch* baru, dan memasukkan perkiraan tiba (ETA).
  2. Sistem memvalidasi kelayakan *lot* terhadap ETA, lalu menyaring penerima yang cocok satuan dan penyimpanannya.
  3. Sistem menghitung skor prioritas tiap kandidat dan mengurutkannya dari skor tertinggi.
  4. Sistem membagi stok ke kandidat secara berurutan hingga stok habis atau semua kandidat terpenuhi, lalu menyimpan *batch* berstatus `PLANNED`.
- **Alur Alternatif:** Jika ETA sudah melewati batas aman, ID *batch* duplikat, atau tidak ada penerima yang cocok, alokasi dibatalkan tanpa mengubah stok maupun kebutuhan penerima.

**4. UC04 — Konfirmasi Penerimaan dan Laporan Dampak**
- **Aktor:** Admin, Penerima Bantuan
- **Tujuan:** Mencatat bahwa makanan sudah benar-benar diterima dan memperbarui rekap dampak.
- **Prakondisi:** Terdapat *batch* berstatus `PLANNED`.
- **Alur Utama:**
  1. Admin memilih *batch* pada daftar distribusi dan menekan konfirmasi penerimaan.
  2. Sistem memeriksa ulang apakah makanan pada *batch* masih layak pada waktu konfirmasi.
  3. Status *batch* berubah menjadi `RECEIVED` beserta catatan waktu diterimanya.
  4. Tab/menu laporan dampak langsung menjumlahkan total kuantitas dari seluruh *batch* `RECEIVED`.
- **Alur Alternatif:** Jika makanan ternyata sudah melewati batas aman saat dikonfirmasi, konfirmasi ditolak, *batch* otomatis menjadi `CANCELLED`, dan makanan menjadi `EXPIRED`.

**5. UC05 — Pembatalan Alokasi**
- **Aktor:** Admin
- **Tujuan:** Membatalkan rencana distribusi yang belum diterima.
- **Prakondisi:** *Batch* masih berstatus `PLANNED`.
- **Alur Utama:** Admin memilih *batch* `PLANNED` lalu memilih aksi batalkan. Sistem mengubah status *batch* menjadi `CANCELLED`, mengembalikan jumlah stok makanan (status kembali `AVAILABLE` jika belum kedaluwarsa), dan mengembalikan sisa kebutuhan penerima.
- **Alur Alternatif:** Pembatalan terhadap *batch* yang sudah `RECEIVED` atau `CANCELLED` akan ditolak.

**6. UC06 — Pemantauan Stok Bantuan dan Status Distribusi**
- **Aktor:** Admin, Penerima Bantuan (melalui admin)
- **Tujuan:** Melihat daftar stok makanan yang tersedia dan memantau status penyaluran tiap *batch*.
- **Alur Utama:** Admin membuka tab **Stok** (dengan filter `Semua status` atau `Tersedia`) untuk melihat makanan layak salur, serta tab **Distribusi** untuk memeriksa status `PLANNED`, `RECEIVED`, atau `CANCELLED` beserta rincian penerima dan skornya.

### 2.6 Objek, Kelas Konseptual, dan Conceptual Class Diagram

*(Tempelkan gambar `docs/diagrams/02-conceptual.png` dari repository di sini.)*

**Gambar 2.2.** *Conceptual class diagram* sistem SaveBite.

Pada tahap analisis, domain masalah direpresentasikan ke dalam beberapa objek konseptual utama: `User` (diturunkan menjadi `Admin`, `Donatur`, dan `Penerima`), `Donasi`, `Makanan`, `Distribusi`, serta `DetailDistribusi`. Saat masuk ke tahap perancangan dan implementasi Java, konsep-konsep tersebut dipetakan menjadi kelas nyata yang lebih terstruktur: `Donatur` menjadi hierarki `Donor`, `Makanan` menjadi hierarki `FoodItem`, `Penerima` menjadi `Recipient`, `Distribusi` menjadi `DistributionBatch`, dan `DetailDistribusi` menjadi `AllocationItem`. Sementara itu, proses `Donasi` ditangani oleh metode `registerDonation` pada kelas layanan `FoodRescueService`, dan pengelolaan data terpusat ditangani oleh `DistributionCenter`.

---

## BAB III — OBJECT-ORIENTED DESIGN (OOD)

### 3.1 Design Class Diagram

*(Tempelkan gambar `docs/diagrams/12-class-diagram.png` dari repository di sini.)*

**Gambar 3.1.** *Design class diagram* sistem donasi dan distribusi.

Pada perancangan aplikasi, struktur kelas dibagi ke dalam empat lapisan paket (`model`, `service`, `exception`, dan `ui`) agar antarmuka terpisah dari logika bisnis dan penyimpanan database. Untuk memenuhi perancangan minimal enam kelas yang saling berhubungan, kelas utama pada sistem dirancang sebagai berikut:

1. **`Donor`** (abstrak) beserta turunannya `RestaurantDonor`, `HotelDonor`, dan `SupermarketDonor`.
2. **`FoodItem`** (abstrak, mengimplementasikan interface `Prioritizable` dan `Distributable`) beserta turunannya `PreparedMeal`, `PackagedFood`, dan `FreshProduce`.
3. **`Recipient`** untuk menyimpan data penerima bantuan dan kebutuhan tersisa.
4. **`DistributionBatch`** dan **`AllocationItem`** untuk mencatat transaksi *batch* distribusi beserta rincian alokasi per penerima.
5. **`DistributionCenter`** sebagai wadah koleksi seluruh data donor, penerima, stok makanan, dan *batch*.
6. **`PriorityCalculator`** untuk menghitung skor dan mengurutkan kandidat penerima.
7. **`FoodRescueService`** untuk menjalankan aturan validasi, alokasi, konfirmasi, pembatalan, dan laporan dampak.
8. **`DataStore`** (interface) dan **`DatabaseService`** sebagai lapisan akses database SQLite.

### 3.2 Perancangan Atribut, Method, Visibility, dan Hubungan Antarkelas

Untuk memudahkan pembacaan, perancangan atribut, metode utama, dan hak akses (*visibility*) dirangkum pada tabel berikut (tanda `-` berarti `private`, `#` berarti `protected`, dan `+` berarti `public`):

| Kelas / Interface | Atribut Utama (Visibility) | Method Utama | Peran dan Hubungan Antarkelas |
| :--- | :--- | :--- | :--- |
| **`Donor`** *(abstract)* | `-id: String`, `-name: String`, `-contact: String` | `+type(): String`, `+fromType(...)`, `+setName(...)` | Generalisasi oleh `RestaurantDonor`, `HotelDonor`, `SupermarketDonor`. |
| **`FoodItem`** *(abstract)* | `-id: String`, `-name: String`, `-donor: Donor`, `-unit: Unit`, `-quantity: BigDecimal`, `-declaredExpiry: Instant`, `-storage: StorageCondition`, `-storageVerified: boolean`, `-status: FoodStatus` | `#safetyBuffer(): Duration`, `+safeUntil(): Instant`, `+urgencyAt(now)`, `+canDistributeAt(eta)`, `+reserve(amount)`, `+restore(amount, now)` | Asosiasi ke `Donor`; realisasi `Prioritizable` dan `Distributable`; generalisasi oleh `PreparedMeal`, `PackagedFood`, `FreshProduce`. |
| **`Recipient`** | `-id: String`, `-name: String`, `-category: RecipientCategory`, `-vulnerability: int`, `-urgency: int`, `-unit: Unit`, `-remainingDemand: BigDecimal`, `-acceptedStorage: Set<StorageCondition>` | `+reserveDemand(qty)`, `+restoreDemand(qty)`, `+getAcceptedStorage()` | Menyimpan kapasitas kebutuhan dan syarat penyimpanan penerima. |
| **`DistributionBatch`** *(final)* | `-id: String`, `-eta: Instant`, `-status: BatchStatus`, `-receivedAt: Instant`, `-items: List<AllocationItem>` | `+addItem(...)`, `+confirm(receivedAt)`, `+cancel()`, `+getItems()` | Komposisi terhadap `AllocationItem` (rincian dibuat dan dimiliki penuh oleh *batch*). |
| **`AllocationItem`** *(final)* | `-food: FoodItem`, `-recipient: Recipient`, `-quantity: BigDecimal`, `-score: double` | *Getter* (`+getFood()`, `+getRecipient()`, `+getQuantity()`, `+getScore()`) | Asosiasi ke `FoodItem` dan `Recipient` untuk mencatat jumlah yang diterima dan skornya. |
| **`DistributionCenter`** | `-donors: Map<String, Donor>`, `-recipients: Map<String, Recipient>`, `-inventory: Map<String, FoodItem>`, `-batches: Map<String, DistributionBatch>` | `+addDonor(...)`, `+addRecipient(...)`, `+addFoodItem(...)`, `+addDistributionBatch(...)` | Agregasi seluruh entitas master, stok, dan riwayat *batch* dalam koleksi berbasis ID. |
| **`PriorityCalculator`** | `-ORDER: Comparator<Candidate>` | `+score(food, recipient, now)`, `+rank(food, recipients, now, eta)` | Menghasilkan `PriorityQueue<Candidate>` berdasarkan rumus bobot. |
| **`FoodRescueService`** | `-center: DistributionCenter`, `-calculator: PriorityCalculator`, `-clock: Clock` | `+registerDonor(...)`, `+registerRecipient(...)`, `+registerDonation(...)`, `+validateDonation(...)`, `+findStock(...)`, `+refreshEligibility()`, `+allocate(...)`, `+confirmReceipt(...)`, `+cancelAllocation(...)`, `+impactReport()` | Mengorkestrasi seluruh alur bisnis dan validasi lintas entitas. |
| **`DataStore`** *(interface)* & **`DatabaseService`** | `-databasePath: Path` | `+load(): DistributionCenter`, `+save(center)` | Membaca dan menyimpan seluruh isi `DistributionCenter` ke SQLite melalui JDBC. |

### 3.3 Sequence Diagram dan Activity Diagram

Berikut adalah rancangan alur interaksi (*sequence diagram*) dan alur aktivitas (*activity diagram*) utama dari folder `docs/diagrams`:

**A. Sequence Diagram**

1. **Sequence Diagram Donasi Makanan** *(Tempelkan `docs/diagrams/03-sequence-donasi.png`)*
   **Gambar 3.2.** Alur pencatatan donasi makanan baru.
   Menunjukkan proses pengisian data makanan, validasi kelayakan dan kapasitas, hingga penyimpanan data ke database atau penolakan jika data tidak valid.

2. **Sequence Diagram Distribusi Makanan** *(Tempelkan `docs/diagrams/04-sequence-distribusi.png`)*
   **Gambar 3.3.** Alur distribusi dan pengalokasian makanan.
   Menunjukkan pemanggilan `FoodRescueService.allocate` yang memvalidasi kelayakan *lot* terhadap ETA, memanggil `PriorityCalculator.rank` untuk mengurutkan penerima, mereservasi stok serta kebutuhan penerima, lalu membentuk *batch* `PLANNED`.

3. **Sequence Diagram Verifikasi Donasi** *(Tempelkan `docs/diagrams/05-sequence-verifikasi.png`)*
   **Gambar 3.4.** Alur pemeriksaan kelayakan makanan.
   Menunjukkan pemeriksaan status verifikasi penyimpanan dan batas aman (`safeUntil`). Jika gagal, *lot* diberi status `REJECTED` atau `EXPIRED`.

4. **Sequence Diagram Informasi Bantuan & Status Distribusi** *(Tempelkan `docs/diagrams/06-sequence-informasi-bantuan.png` dan `docs/diagrams/11-sequence-status distribusi.png`)*
   **Gambar 3.5 & 3.6.** Alur pengambilan data stok tersedia dan status *batch* distribusi dari database untuk ditampilkan kepada pengguna.

**B. Activity Diagram**

1. **Activity Diagram Pengelolaan Donasi Makanan** *(Tempelkan `docs/diagrams/07-activity-donasi.png`)*
   **Gambar 3.7.** Alur aktivitas input data donasi, pemeriksaan kelengkapan, dan penentuan status layak atau ditolak.

2. **Activity Diagram Distribusi Makanan** *(Tempelkan `docs/diagrams/08-activity-distribusi.png`)*
   **Gambar 3.8.** Alur aktivitas pengecekan kelayakan makanan, pengurutan prioritas penerima, pengecekan kecukupan stok, hingga pembaruan status distribusi.

3. **Activity Diagram Melihat Informasi Bantuan & Status Distribusi** *(Tempelkan `docs/diagrams/09-activity-informasi-bantuan.png` dan `docs/diagrams/10-activity-status-distribusi.png`)*
   **Gambar 3.9 & 3.10.** Alur aktivitas pengecekan ketersediaan data stok bantuan dan data status distribusi sebelum ditampilkan di layar.

### 3.4 Perancangan Antarmuka Aplikasi

Aplikasi dirancang dengan dua jenis antarmuka yang saling terhubung ke layanan yang sama:

1. **Antarmuka Desktop (Swing — `DesktopWindow`)**
   Tampilan utama memakai jendela bertab (`JTabbedPane`) agar operator bisa berpindah cepat antar fitur:
   - **Header & Status Bar:** Menampilkan judul **FoodRescue**, tombol **Segarkan** dan **Simpan data** di kanan atas, serta bar status di bagian bawah untuk memberi umpan balik hasil operasi.
   - **Tab Stok:** Menampilkan tabel daftar *lot* makanan (`ID lot`, `Makanan`, `Donor`, `Jumlah`, `Satuan`, `Batas aman (UTC)`, `Status`), pilihan filter `Semua status` / `Tersedia`, dan tombol **Catat donasi**.
   - **Tab Donor & Penerima:** Masing-masing menampilkan tabel data master serta tombol **Tambah donor** dan **Tambah penerima** dengan form *dialog* validasi input.
   - **Tab Distribusi:** Menggunakan *split pane*—bagian atas berisi daftar *batch* (`PLANNED`, `RECEIVED`, `CANCELLED`), sedangkan bagian bawah otomatis menampilkan rincian alokasi (`Lot`, `Penerima`, `Jumlah`, `Satuan`, `Skor`) ketika salah satu *batch* diklik. Tersedia tombol **Buat alokasi**, **Konfirmasi penerimaan**, dan **Batalkan batch**.
   - **Tab Dampak:** Menampilkan ringkasan total makanan yang telah diterima dalam satuan `porsi` dan `kg`.

2. **Antarmuka Konsol (CLI — `ConsoleMenu`)**
   Menyediakan menu bernomor `1` sampai `9` (serta `0` untuk keluar). Setiap input dibaca per baris dengan `nextLine()` agar tidak terjadi loncatan input, dan apabila pengguna salah memasukkan format angka atau tanggal ISO-8601, program menampilkan pesan kesalahan yang jelas tanpa keluar dari sesi.

*(Tempelkan mockup konsol dari `docs/diagrams/menu-utama.png` atau `input-donasi.png` bila diperlukan sebagai pelengkap rancangan awal antarmuka.)*

### 3.5 Perancangan Mekanisme Penyimpanan Data

Pada versi final proyek, sistem menggunakan database relasional **SQLite** yang disimpan secara lokal di `data/savebite.db` (lokasi ini dapat diubah melalui *environment variable* `SAVEBITE_DB_PATH`). Penyimpanan dikelola oleh kelas `DatabaseService` yang mengimplementasikan interface `DataStore` menggunakan driver `sqlite-jdbc-3.54.1.0.jar`.

Skema database dibuat otomatis saat aplikasi dijalankan (`CREATE TABLE IF NOT EXISTS`) dengan mengaktifkan *foreign key* (`PRAGMA foreign_keys = ON`):

| Nama Tabel | Kolom Utama | Relasi / Keterangan |
| :--- | :--- | :--- |
| **`donors`** | `id` (PK), `type`, `name`, `contact` | Menyimpan master donor. |
| **`recipients`** | `id` (PK), `name`, `category`, `vulnerability`, `urgency`, `unit`, `remaining_demand`, `accepted_storage` | `remaining_demand` disimpan sebagai `TEXT` untuk menjaga presisi `BigDecimal`; `accepted_storage` dipisah karakter `\|`. |
| **`food_inventory`** | `id` (PK), `type`, `name`, `donor_id` (FK), `unit`, `quantity`, `declared_expiry`, `storage`, `storage_verified`, `status` | `donor_id` merujuk ke `donors(id)`; `storage_verified` memakai `CHECK (storage_verified IN (0, 1))`. |
| **`batches`** | `id` (PK), `eta`, `status`, `received_at` | `received_at` bernilai `NULL` jika *batch* belum berstatus `RECEIVED`. |
| **`allocations`** | `batch_id` (PK, FK), `food_id` (PK, FK), `recipient_id` (PK, FK), `quantity`, `score` | Merujuk ke `batches(id)`, `food_inventory(id)`, dan `recipients(id)`. |

Saat menyimpan perubahan, `DatabaseService.save` menonaktifkan *auto-commit* (`conn.setAutoCommit(false)`), membersihkan tabel dari anak ke induk (`allocations` → `batches` → `food_inventory` → `recipients` → `donors`) agar tidak melanggar *foreign key*, lalu memasukkan ulang seluruh data dalam mode *batch* (`executeBatch()`), dan melakukan `commit()`. Jika terjadi gangguan SQL di tengah jalan, `rollback()` langsung dijalankan sehingga data lama di database tetap aman.

---

## BAB IV — OBJECT-ORIENTED PROGRAMMING (OOP)

### 4.1 Struktur Package dan Arsitektur

Seluruh kode sumber ditempatkan dalam paket `com.unsil.foodrescue` dan dibagi berdasarkan tanggung jawabnya:

| Package | Kelas / File | Tanggung Jawab |
| :--- | :--- | :--- |
| `com.unsil.foodrescue` | `Main`, `DesktopMain` | Titik masuk aplikasi CLI dan GUI Swing; merakit `DatabaseService`, `FoodRescueService`, `PriorityCalculator`, dan `Clock.systemUTC()`. |
| `com.unsil.foodrescue.model` | `Donor`, `HotelDonor`, `RestaurantDonor`, `SupermarketDonor`, `FoodItem`, `PreparedMeal`, `PackagedFood`, `FreshProduce`, `Recipient`, `DistributionBatch`, `AllocationItem`, `DistributionCenter`, `Prioritizable`, `Distributable`, dan 5 `enum` | Merepresentasikan entitas domain, aturan validasi internal, dan kontrak perilaku. |
| `com.unsil.foodrescue.service` | `DataStore`, `DatabaseService`, `FoodRescueService`, `PriorityCalculator` | Menjalankan logika bisnis, perhitungan prioritas, dan koneksi database SQLite. |
| `com.unsil.foodrescue.exception` | `ExpiredFoodException`, `InsufficientStockException`, `InvalidAllocationException` | Menangani kegagalan aturan bisnis secara spesifik. |
| `com.unsil.foodrescue.ui` | `ConsoleMenu`, `DesktopWindow` | Antarmuka pengguna berbasis terminal dan Swing desktop. |

### 4.2 Penerapan Prinsip Dasar OOP

1. **Class, Object, dan Constructor**
   Setiap entitas dimodelkan sebagai kelas, misalnya `RestaurantDonor` dan `PreparedMeal` yang diinstansiasi menjadi objek nyata saat aplikasi berjalan atau saat data dimuat dari SQLite. Kelas `Donor` juga menerapkan *constructor overloading* (konstruktor dua argumen untuk donor tanpa kontak yang memanggil konstruktor tiga argumen), sedangkan kelas turunan `FoodItem` menyediakan konstruktor *package-private* tambahan untuk memulihkan status dari database.
2. **Encapsulation**
   Seluruh atribut penting pada kelas model dibuat `private` agar tidak bisa diubah sembarangan dari UI. Pengurangan stok (`FoodItem.reserve`) dan kebutuhan (`Recipient.reserveDemand`) hanya boleh melewati method yang sudah memiliki validasi satuan, jumlah positif, dan kecukupan saldo. Selain itu, getter koleksi pada `DistributionBatch.getItems()` dan `Recipient.getAcceptedStorage()` mengembalikan salinan tak termodifikasi (`List.copyOf` / `Set.copyOf`).
3. **Inheritance**
   `HotelDonor`, `RestaurantDonor`, dan `SupermarketDonor` mewarisi atribut identitas serta validasi nama dari kelas abstrak `Donor`. Hal yang sama berlaku pada `PreparedMeal`, `PackagedFood`, dan `FreshProduce` yang mewarisi struktur umum `FoodItem`.
4. **Abstraction**
   `FoodItem` dan `Donor` dideklarasikan sebagai `abstract class` karena bentuk nyatanya selalu merujuk pada kategori spesifik. Selain itu, terdapat interface `Prioritizable`, `Distributable`, dan `DataStore` yang memisahkan kontrak perilaku dari detail implementasinya (misalnya `DesktopWindow` cukup bergantung pada `DataStore` tanpa harus terikat langsung pada implementasi teknis SQLite).
5. **Polymorphism**
   Masing-masing subkelas `FoodItem` melakukan *overriding* pada method `safetyBuffer()`: `PreparedMeal` mengembalikan 2 jam, `FreshProduce` 1 jam, dan `PackagedFood` 0 jam. Ketika `safeUntil()` atau `urgencyAt()` dipanggil melalui referensi `FoodItem`, Java otomatis memakai durasi *buffer* sesuai jenis objek aslinya. Bentuk *method overloading* juga diterapkan pada `FoodRescueService.findStock()` dan `findStock(Unit unit)`.

### 4.3 Relasi Antarkelas pada Implementasi

- **Association:** `FoodItem` menyimpan referensi ke `Donor` penyumbangnya, sedangkan `AllocationItem` menghubungkan satu `FoodItem` dengan satu `Recipient`.
- **Aggregation:** `DistributionCenter` menampung kumpulan `Donor` dan `Recipient` dalam `Map<String, ...>`, tetapi kedua objek tersebut tetap bisa dibuat dan berdiri sendiri di luar pusat distribusi.
- **Composition:** `DistributionBatch` memiliki siklus hidup penuh atas daftar `AllocationItem` miliknya. Objek `AllocationItem` hanya bisa dibuat lewat `DistributionBatch.addItem(...)` dan daftarnya dikembalikan dalam bentuk `List.copyOf(items)`.

### 4.4 Exception Handling dan Collection

Untuk memisahkan jenis kesalahan domain, proyek ini mendefinisikan tiga *checked exception* khusus:
- `ExpiredFoodException`: dilempar saat makanan atau rencana pengiriman sudah menyentuh/melewati batas `safeUntil`.
- `InsufficientStockException`: dilempar saat stok tidak cukup untuk direservasi.
- `InvalidAllocationException`: dilempar untuk pelanggaran aturan lain (seperti ID duplikat, kapasitas pusat penuh, satuan tidak cocok, atau konfirmasi ulang *batch* yang sudah selesai).

Sementara itu, `IOException` digunakan di lapisan `DataStore` dan `DatabaseService` untuk membungkus kesalahan SQL atau driver JDBC sehingga dapat ditangani dengan rapi di `ConsoleMenu` maupun `DesktopWindow`.

Pada struktur data, sistem memakai `HashMap` dan `LinkedHashMap` di `DistributionCenter` dan `DatabaseService` untuk pencarian cepat berdasarkan ID sekaligus mencegah duplikasi, `ArrayList` untuk menyimpan urutan item di `DistributionBatch`, `EnumSet` untuk menyimpan pilihan penyimpanan yang diterima penerima, serta `PriorityQueue` pada `PriorityCalculator` untuk mengambil penerima dengan skor tertinggi secara berurutan melalui `poll()`.

### 4.5 Implementasi Logika Bisnis dan Algoritma Prioritas

Saat `FoodRescueService.allocate(batchId, foodId, eta)` dipanggil, sistem lebih dulu mengecek kelayakan makanan pada waktu `eta`, lalu `PriorityCalculator` menyaring penerima yang satuannya cocok, memiliki kebutuhan tersisa positif, dan mendukung kondisi penyimpanan makanan tersebut.

Setiap kandidat yang lolos dihitung skor prioritasnya pada rentang 0–100 dengan rumus:

$$\text{Skor } S = 100 \times (0{,}45 \cdot U + 0{,}35 \cdot V + 0{,}20 \cdot C)$$

Keterangan komponen pembobotan:
- **$U$ — Urgensi Kedaluwarsa (bobot 45%):** dihitung dari sisa waktu menuju batas aman (`safeUntil`) dalam satuan jam, yaitu $\text{clamp}(1 - \text{sisa jam} / 24,\ 0,\ 1)$. Semakin dekat ke batas aman, nilainya makin mendekati 1.
- **$V$ — Kerentanan dan Urgensi Penerima (bobot 35%):** dihitung dari $(\text{vulnerability} + \text{urgency} - 2) / 8$ menggunakan skala input 1–5.
- **$C$ — Kecukupan Pemenuhan (bobot 20%):** dihitung dari $\min(\text{stok awal},\ \text{kebutuhan tersisa}) / \text{kebutuhan tersisa}$.

Hasil skor diurutkan menurun menggunakan `Comparator`. Jika dua penerima memiliki skor sama persis, pemecah seri mengurutkan berdasarkan ID penerima secara alfabetis menaik. Pengambilan kandidat memakai `poll()` secara berulang hingga stok *lot* habis atau semua kandidat selesai dialokasikan. Rincian disusun dan divalidasi lebih dulu sebelum saldo stok dan kebutuhan dikurangi; dengan begitu, jika alokasi gagal, tidak ada sisa reservasi setengah jalan. Kompleksitas proses penyaringan berjalan $O(n)$ dan pengurutan antrean prioritas berjalan $O((n + k) \log n)$ untuk $n$ penerima dan $k$ kandidat yang terpilih.

**Contoh Perhitungan:**
Misalkan terdapat makanan `F01` (`Nasi Kotak`, `40 PORTION`, batas aman `05:00Z`) yang dialokasikan pada jam simulasi `01:00Z` (`sisa jam = 4`, sehingga $U = 1 - 4/24 = 0{,}8333$) dengan ETA `03:00Z`:
- **Penerima `R01`** (butuh 30 porsi, kerentanan 5, urgensi 5): $V = (5+5-2)/8 = 1{,}0$ dan $C = \min(40,30)/30 = 1{,}0$. Skor $S = 100 \times (0{,}45 \times 0{,}8333 + 0{,}35 \times 1{,}0 + 0{,}20 \times 1{,}0) = \mathbf{92{,}50}$.
- **Penerima `R02`** (butuh 50 porsi, kerentanan 3, urgensi 4): $V = (3+4-2)/8 = 0{,}625$ dan $C = \min(40,50)/50 = 0{,}8$. Skor $S = 100 \times (0{,}45 \times 0{,}8333 + 0{,}35 \times 0{,}625 + 0{,}20 \times 0{,}8) = \mathbf{75{,}38}$.

Karena skor `R01` lebih tinggi, sistem memprioritaskan `R01` untuk menerima `30 PORTION` (kebutuhannya terpenuhi menjadi 0), lalu sisa `10 PORTION` diberikan ke `R02` (sisa kebutuhannya menjadi `40 PORTION`).

### 4.6 Tampilan Antarmuka Program

Berikut contoh keluaran eksekusi aplikasi versi SQLite pada terminal (`Main`) dan antarmuka desktop (`DesktopMain`):

**1. Tampilan Terminal (CLI):**

```text
Data berhasil dimuat dari database SQLite.

=== SaveBite ===
1. Lihat stok tersedia
2. Daftarkan donor
3. Daftarkan penerima
4. Catat donasi makanan
5. Buat alokasi distribusi
6. Konfirmasi penerimaan
7. Batalkan alokasi
8. Lihat laporan dampak
9. Simpan data
0. Keluar
Pilihan: 4
Tipe makanan (PREPARED_MEAL/PACKAGED_FOOD/FRESH_PRODUCE): PACKAGED_FOOD
ID lot: F02
Nama makanan: Beras Kemasan
ID donor terdaftar: D01
Satuan (PORTION/KG): KG
Kuantitas: 12.5
Batas kedaluwarsa (ISO-8601): 2026-12-20T00:00:00Z
Kondisi penyimpanan (AMBIENT/CHILLED): AMBIENT
Penyimpanan terverifikasi (true/false): true
Donasi F02 berhasil dicatat.

Pilihan: 1
F01 | Nasi Kotak | 40 PORTION | aman sampai 2026-12-06T10:00:00Z
F02 | Beras Kemasan | 12.5 KG | aman sampai 2026-12-20T00:00:00Z

Pilihan: 5
ID batch: B01
ID lot: F01
ETA distribusi (ISO-8601): 2026-12-06T08:00:00Z
Batch B01 dibuat:
  F01 -> R01: 30 PORTION (skor 72.24)
  F01 -> R02: 10 PORTION (skor 55.12)

Pilihan: 6
ID batch yang diterima: B01
Penerimaan batch B01 berhasil dikonfirmasi.

Pilihan: 8
PORTION: 40
KG: 0

Pilihan: 9
Data berhasil disimpan.
```

*(Catatan: Skor pada eksekusi terminal mengikuti jam sistem saat demo dijalankan, sehingga nilainya dapat berbeda dari contoh jam tetap `01:00Z`.)*

**2. Tampilan Desktop Swing (GUI):**

*(Tempelkan tangkapan layar aplikasi desktop untuk tab Stok, Donor, Penerima, Distribusi, dan Dampak di sini. Catatan: jika menggunakan tangkapan layar dari versi uji coba sebelumnya yang masih bertuliskan status MySQL di pojok kiri bawah, disarankan mengambil ulang tangkapan layar dari `Jalankan-FoodRescue-GUI.cmd` agar status bar menampilkan `"Data database SQLite berhasil dimuat."` sesuai versi final.)*

---

## BAB V — PENGUJIAN DAN PEMBAHASAN

### 5.1 Rencana dan Lingkungan Pengujian

Pengujian dijalankan melalui kelas `TestRunner` yang berisi 13 skenario otomatis (12 skenario aturan domain & persistensi SQLite serta 1 skenario interaksi menu CLI). Setiap skenario memakai *fixture* baru yang terisolasi dan menggunakan `Clock.fixed` pada waktu simulasi `2026-12-05T01:00:00Z` (serta `MutableClock` yang digeser ke `05:00Z` untuk kasus terlambat) agar hasil pengujian selalu konsisten dan tidak bergantung pada jam komputer. Untuk pengujian SQLite (`T12` dan `T13`), `TestRunner` membuat folder temporer khusus lalu menghapusnya kembali setelah pengujian selesai.

**Lingkungan Pengujian Aktual:**
- **Tanggal Pengujian:** 6 Desember 2026
- **Sistem Operasi:** Windows 11 (10.0)
- **Lingkungan Java:** Java 25.0.4 (dikompilasi dengan `javac --release 17 -encoding UTF-8 -cp "lib/*"`)
- **Library Eksternal:** `lib/sqlite-jdbc-3.54.1.0.jar`

### 5.2 Skenario dan Hasil Pengujian

| No | ID | Skenario Uji | Input / Langkah Uji | Hasil yang Diharapkan | Hasil Aktual (`TestRunner`) | Status |
| :---: | :---: | :--- | :--- | :--- | :--- | :---: |
| 1 | **T01** | Registrasi dan donasi valid | Daftarkan `D01` dan `F01` (40 `PORTION`, `CHILLED`, terverifikasi) pada `01:00Z`. | `F01` berstatus `AVAILABLE`, stok 40, dan tampil di stok aktif. | `F01` berstatus `AVAILABLE`, stok 40 `PORTION`, dan muncul di `findStock()`. | **Lulus** |
| 2 | **T02** | Identitas duplikat | Daftarkan donor `D01` kedua kalinya dengan nama berbeda. | `InvalidAllocationException` dilempar; nama `D01` awal tidak berubah. | Exception dilempar dan nama `"Donor Uji"` tetap bertahan. | **Lulus** |
| 3 | **T03** | Batas waktu tepat | Validasi `F01` pada `05:00Z` (tepat di `safeUntil`). | `ExpiredFoodException` dilempar dan `F01` tidak masuk persediaan. | Exception dilempar pada `05:00Z`; stok aktif tetap kosong. | **Lulus** |
| 4 | **T04** | Penyimpanan belum terverifikasi | Input `F01` dengan `storageVerified = false`. | Status menjadi `REJECTED`, `InvalidAllocationException` dilempar. | Status tercatat `REJECTED`, exception dilempar, tidak tampil di stok aktif. | **Lulus** |
| 5 | **T05** | Kuantitas nol atau pecahan porsi | Input `0` dan `1.5` untuk satuan `PORTION`. | Keduanya ditolak `IllegalArgumentException` sebelum masuk stok. | Keduanya ditolak dan persediaan tetap kosong. | **Lulus** |
| 6 | **T06** | Kapasitas unit terlampaui | Masukkan `190 PORTION`, lalu tambah `11 PORTION` (batas 200). | Donasi kedua ditolak; stok awal tetap 190. | `InvalidAllocationException` dilempar; `F02` tidak disimpan dan `F01` tetap 190. | **Lulus** |
| 7 | **T07** | Prioritas deterministik | Peringkatkan `R01` dan `R02` untuk `F01` pada `01:00Z` (ETA `03:00Z`), lalu uji skor kembar `R09` vs `R01`. | `R01` lebih dulu dari `R02`; pada skor kembar, ID terkecil (`R01`) didahulukan. | Urutan `R01` mendahului `R02`, dan pada skor kembar `R01` mendahului `R09`. | **Lulus** |
| 8 | **T08** | Alokasi parsial | Alokasi `40 PORTION` `F01` ke `R01` (butuh 30) dan `R02` (butuh 50). | Rincian `R01 = 30`, `R02 = 10`; stok `F01 = 0`; sisa kebutuhan `0` dan `40`. | Batch memiliki 2 item (`R01` 30, `R02` 10), stok `0`, sisa kebutuhan `R01 = 0` dan `R02 = 40`. | **Lulus** |
| 9 | **T09** | Satuan tidak cocok | Alokasi `F01` (`PORTION`) saat hanya ada `R03` (`KG`). | `InvalidAllocationException` dilempar tanpa membentuk *batch*. | Exception dilempar, stok `F01` tetap 40, kebutuhan `R03` tetap 20, *batch* kosong. | **Lulus** |
| 10 | **T10** | Konfirmasi & pengulangan | Konfirmasi `B01` (40 porsi), lalu konfirmasi lagi `B01`. | Pertama sukses (`RECEIVED`, dampak 40); pengulangan ditolak. | `B01` berstatus `RECEIVED`, konfirmasi kedua ditolak, dampak `40 PORTION` dan `0 KG`. | **Lulus** |
| 11 | **T11** | Pembatalan karena terlambat | Geser `Clock` ke `05:00Z` lalu konfirmasi `B01`. | `ExpiredFoodException`, `B01` `CANCELLED`, `F01` `EXPIRED`, kebutuhan pulih, dampak 0. | Exception dilempar, `B01` `CANCELLED`, `F01` `EXPIRED` (stok kembali 40), `R01 = 30`, `R02 = 50`, dampak 0. | **Lulus** |
| 12 | **T12** | Simpan & muat ulang SQLite | Simpan `B01` (`RECEIVED`), `F02` (`1.234 KG`), `R03` (`2.345 KG`) ke SQLite, muat ulang, lalu uji update *foreign key* ke `R99`. | State & angka desimal utuh setelah muat ulang; perubahan FK rusak ditolak `SQLException`. | Data utuh setelah muat ulang (`1.234` & `2.345` presisi, dampak `40`); update FK ke `R99` ditolak `SQLException`. | **Lulus** |
| 13 | **T13** | Ketahanan input CLI | Masukkan `"teks"`, `"99"`, `"9"` (simpan), lalu `"0"` (keluar) di `ConsoleMenu`. | Pesan salah input muncul, sesi lanjut, data `D01` tersimpan di SQLite. | Pesan kesalahan tampil, data berhasil disimpan, dan `D01` terbaca kembali saat dimuat ulang. | **Lulus** |

**Ringkasan Hasil Pengujian:** **13 lulus, 0 gagal.**

### 5.3 Pembahasan

Dari ke-13 skenario yang diuji, terlihat bahwa pemisahan tanggung jawab antara lapisan model, layanan (`FoodRescueService`), dan penyimpanan (`DatabaseService`) membuat sistem lebih mudah dikontrol:

1. **Konsistensi saldo dan status:** Pada kasus kegagalan seperti `T09` (satuan tidak cocok) atau `T11` (konfirmasi terlambat), tidak ada perubahan stok atau kebutuhan yang tertinggal setengah jalan. Seluruh validasi dijalankan sebelum transaksi diterapkan, dan pembatalan langsung mengembalikan stok serta sisa kebutuhan penerima secara bersamaan.
2. **Keakuratan angka desimal di SQLite:** Dengan menyimpan kuantitas bertipe `BigDecimal` sebagai `TEXT` pada SQLite (`T12`), angka pecahan tiga desimal seperti `1.234 KG` dan `2.345 KG` tidak mengalami pembulatan biner seperti tipe `FLOAT` biasa. Aktivasi `PRAGMA foreign_keys = ON` juga terbukti menjaga integritas relasi saat ada upaya perubahan referensi yang tidak valid.
3. **Kelebihan dan keterbatasan algoritma prioritas:** Rumus bobot 45% urgensi kedaluwarsa, 35% kerentanan/urgensi penerima, dan 20% kecukupan berhasil menyalurkan makanan ke penerima yang paling mendesak terlebih dahulu (`T07` dan `T08`). Namun, karena perhitungan dilakukan per *lot* secara *greedy*, pembagian lintas banyak *lot* sekaligus belum dioptimalkan secara global dan dapat menjadi bahan pengembangan selanjutnya.

---

## BAB VI — KESIMPULAN DAN SARAN

### 6.1 Kesimpulan

1. Tahap **OOA** berhasil memetakan permasalahan distribusi makanan berlebih ke dalam 3 aktor utama, 12 kebutuhan fungsional, 5 kebutuhan nonfungsional, 6 skenario penggunaan, serta model konseptual yang memisahkan peran donor, makanan, penerima, dan transaksi distribusi.
2. Tahap **OOD** menghasilkan rancangan struktur kelas berorientasi objek (minimal 6 kelas utama beserta interface dan turunannya), *sequence diagram*, *activity diagram*, rancangan antarmuka desktop Swing & CLI, serta skema relasional 5 tabel SQLite.
3. Tahap **OOP** mengimplementasikan seluruh rancangan tersebut ke dalam kode Java 17 pada paket `com.unsil.foodrescue` dengan menerapkan *encapsulation*, *inheritance*, *polymorphism*, *abstraction*, relasi *association/aggregation/composition*, *exception handling*, *collection* (`Map`, `List`, `Set`, `PriorityQueue`), algoritma skoring prioritas, serta persistensi SQLite melalui interface `DataStore` dan `DatabaseService`.
4. Hasil pengujian otomatis lewat `TestRunner` pada 6 Desember 2026 menunjukkan **13 dari 13 skenario pengujian lulus (0 gagal)**, mencakup validasi kelayakan, batas waktu, kapasitas, pemeringkatan prioritas, pembatalan, ketahanan CLI, serta penyimpanan SQLite.

### 6.2 Saran

1. Menambahkan manajemen akun pengguna (*login* dan hak akses) sehingga Donatur dan Penerima Bantuan pada diagram analisis dapat mengakses sistem secara langsung tanpa harus diinputkan oleh satu admin.
2. Menambahkan fitur konfirmasi penerimaan per rincian penerima (parsial per *item* dalam satu *batch*), bukan hanya konfirmasi untuk satu *batch* sekaligus.
3. Melengkapi pengujian antarmuka grafis (*GUI testing*) secara otomatis di samping pengujian logika bisnis dan CLI yang sudah ada, serta mengevaluasi algoritma alokasi untuk skenario banyak *lot* secara bersamaan.

---

## DAFTAR PUSTAKA

Eitiveni, I., Sunarso, F. P., Wirani, Y., & Harlim, S. (2025). Analysis of factors influencing use intention of food rescue applications: A case study of surplus Indonesia. *Sustainable Futures*, 10, 100948. https://doi.org/10.1016/j.sftr.2025.100948

Khairunisa, K., Setiawati, S., & Wulan, S. (2023). Food Bank Operation and Perceptions of Recipients on Food Surplus Redistribution in North and South Jakarta. *Jurnal Penelitian Pendidikan IPA*, 9(10), 8335–8340. https://doi.org/10.29303/jppipa.v9i10.4415

Kurniawan, I., Rohmatika, A. U., Ramadhani, F. H., & Rohmah, K. N. (2026). Food Rescue Program: Reducing Urban Household Food Waste and Strengthening Community Food Security. *Jurnal Medika: Medika*, 5(2), 1949–1955. https://doi.org/10.31004/kqq9n185

Natsir, F., & Kurniawan, I. (2025). Pendekatan Object-Oriented Analysis and Design (OOAD) dalam aplikasi pemesanan pakaian Dennis Collection. *Journal of Information System and Application Development (JISAD)*, 3(1), 1–8. https://doi.org/10.26905/jisad.v3i1.14706

Robillard, M. P. (2022). *Introduction to Software Design with Java* (2nd ed.). Springer, Cham. https://doi.org/10.1007/978-3-030-97899-0

United Nations Environment Programme. (2024). *Food Waste Index Report 2024: Think Eat Save – Tracking Progress to Halve Global Food Waste*. United Nations Environment Programme. https://doi.org/10.59117/20.500.11822/45230

Waluyo, F. P., Setyautami, M. R. A., & Azurat, A. (2022). UML Transformation to Java-based Software Product Lines. *Jurnal Ilmu Komputer dan Informasi*, 15(2). https://doi.org/10.21609/jiki.v15i2.1070

Yu, M., Principato, L., Formentini, M., Mattia, G., Cicatiello, C., Capoccia, L., & Secondi, L. (2024). Unlocking the potential of surplus food: A blockchain approach to enhance equitable distribution and address food insecurity in Italy. *Socio-Economic Planning Sciences*, 93, 101868. https://doi.org/10.1016/j.seps.2024.101868

---

## LAMPIRAN

### Lampiran A — Tautan Repository Source Code

- **Repository GitHub:** https://github.com/syayidnf/ProjectUASPBO
- Seluruh diagram UML (`.png`, `.mmd`, dan `.puml`) tersimpan di folder `docs/diagrams/` pada repository.
- Kode sumber aplikasi berada di folder `src/com/unsil/foodrescue/` dan kode pengujian di `test/com/unsil/foodrescue/TestRunner.java`, serta driver SQLite di `lib/sqlite-jdbc-3.54.1.0.jar`.

### Lampiran B — Pembagian Tugas Anggota Kelompok

| Anggota Kelompok | Fokus Tanggung Jawab | Luaran yang Dihasilkan |
| :--- | :--- | :--- |
| **Ghefira Aulia Azzahra** (257006111041) | Object-Oriented Analysis (OOA), Implementasi Model & Layanan, Penyusunan Laporan | Aturan bisnis, *use case*, model konseptual, kelas entitas & layanan, serta penyelarasan laporan akhir. |
| **Samara Shifa Novlindra** (257006111042) | Object-Oriented Design (OOD), Integrasi Database & Antarmuka | Diagram kelas desain, *sequence* & *activity diagram*, integrasi database & GUI Swing. |
| **Syayid Nur Fadillah** (257006111062) | Persistensi SQLite, Pengujian Aplikasi, Laporan & Dokumentasi | Finalisasi `DatabaseService` SQLite, *launcher* GUI, skenario uji `TestRunner`, bukti eksekusi, dan finalisasi laporan. |
