package com.unsil.foodrescue;

public class TestRunner {
    public static void main(String[] args) {
        test01();
        test02();
        test03();
        test04();
        test05();
        test06();
        test07();
        test08();
        test09();
        test10();
        test11();
        test12();
    }

    private static void test01() {
        // TODO [STEP 8.1]: Daftarkan D01 dan F01 berisi 40 PORTION, CHILLED terverifikasi. Jam 01:00Z.
        // Hasil yang harus diperiksa: F01 AVAILABLE dengan stok 40.
        System.out.println("T01 Registrasi dan donasi valid — BELUM DIIMPLEMENTASIKAN");
    }

    private static void test02() {
        // TODO [STEP 8.1]: Daftarkan D01 dua kali dengan nama berbeda.
        // Hasil yang harus diperiksa: InvalidAllocationException. Data D01 pertama bertahan.
        System.out.println("T02 Identitas duplikat — BELUM DIIMPLEMENTASIKAN");
    }

    private static void test03() {
        // TODO [STEP 8.1]: Validasi F01 pada 05:00Z, tepat safeUntil.
        // Hasil yang harus diperiksa: ExpiredFoodException. Stok aktif tidak bertambah.
        System.out.println("T03 Batas persis — BELUM DIIMPLEMENTASIKAN");
    }

    private static void test04() {
        // TODO [STEP 8.1]: Ubah storageVerified menjadi false pada lot baru.
        // Hasil yang harus diperiksa: Status REJECTED dan InvalidAllocationException. Lot tidak tampil di stok aktif.
        System.out.println("T04 Penyimpanan tidak terverifikasi — BELUM DIIMPLEMENTASIKAN");
    }

    private static void test05() {
        // TODO [STEP 8.1]: Coba 0 dan 1,5 PORTION pada dua input.
        // Hasil yang harus diperiksa: Keduanya ditolak sebelum perubahan persediaan.
        System.out.println("T05 Kuantitas nol atau pecahan porsi — BELUM DIIMPLEMENTASIKAN");
    }

    private static void test06() {
        // TODO [STEP 8.1]: Stok PORTION 190 lalu masukkan 11 PORTION.
        // Hasil yang harus diperiksa: Donasi ditolak. Stok sebelumnya tetap 190.
        System.out.println("T06 Kapasitas unit terlampaui — BELUM DIIMPLEMENTASIKAN");
    }

    private static void test07() {
        // TODO [STEP 8.1]: Gunakan F01, R01 dan R02 pada 01:00Z, ETA 03:00Z.
        // Hasil yang harus diperiksa: R01 mendahului R02. Untuk skor identik, ID terkecil lebih dulu.
        System.out.println("T07 Prioritas deterministik — BELUM DIIMPLEMENTASIKAN");
    }

    private static void test08() {
        // TODO [STEP 8.1]: Alokasikan 40 PORTION F01 dengan R01 butuh 30 dan R02 butuh 50.
        // Hasil yang harus diperiksa: Detail 30 dan 10. Stok 0, kebutuhan sisa 0 dan 40.
        System.out.println("T08 Alokasi parsial — BELUM DIIMPLEMENTASIKAN");
    }

    private static void test09() {
        // TODO [STEP 8.1]: Sediakan hanya R03 dengan kebutuhan KG untuk F01.
        // Hasil yang harus diperiksa: InvalidAllocationException. Batch dan reservasi tidak terbentuk.
        System.out.println("T09 Satuan tidak cocok — BELUM DIIMPLEMENTASIKAN");
    }

    private static void test10() {
        // TODO [STEP 8.1]: Konfirmasi batch 40 porsi sebelum batas, lalu ulangi.
        // Hasil yang harus diperiksa: 40 PORTION dilaporkan sekali. Pengulangan ditolak.
        System.out.println("T10 Konfirmasi dan pengulangan — BELUM DIIMPLEMENTASIKAN");
    }

    private static void test11() {
        // TODO [STEP 8.1]: Majukan Clock ke 05:00Z sebelum konfirmasi F01.
        // Hasil yang harus diperiksa: Batch CANCELLED, kebutuhan pulih, lot EXPIRED dan dampak 0.
        System.out.println("T11 Pembatalan karena terlambat — BELUM DIIMPLEMENTASIKAN");
    }

    private static void test12() {
        // TODO [STEP 8.1]: Simpan batch diterima, restart, lalu coba generasi dengan foreign key rusak.
        // Hasil yang harus diperiksa: State dan dampak konsisten setelah restart. Snapshot rusak ditolak seluruhnya.
        System.out.println("T12 Simpan dan muat ulang — BELUM DIIMPLEMENTASIKAN");
    }
}
