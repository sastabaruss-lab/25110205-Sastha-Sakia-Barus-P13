package uji;

import dao.BarangDAO;
import dao.BarangDAOImpl;
import dao.KategoriDAOImpl;
import dao.PeminjamanDAO;
import dao.PeminjamanDAOImpl;
import model.Barang;
import model.DetailPinjam;
import model.Kategori;
import model.Peminjaman;
import model.RiwayatPinjam;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Menguji aturan Model dan transaksi PeminjamanDAOImpl (Praktikum 13).
 * Bagian 1: aturan Model, tanpa database.
 * Bagian 2: transaksi di MySQL dengan dua barang uji buatan program ini.
 * Jalankan: klik kanan file ini > Run File (Shift+F6).
 */
public final class UjiTransaksiPeminjaman {

    private static int lulus = 0;
    private static int gagal = 0;

    /** Satu langkah uji yang boleh melempar SQLException. */
    private interface Langkah {
        void jalankan() throws SQLException;
    }

    /** Pekerjaan yang membuat objek Model. */
    private interface Pembuat {
        Object buat();
    }

    private UjiTransaksiPeminjaman() {
    }

    public static void main(String[] args) {
        System.out.println("=== UJI TRANSAKSI PEMINJAMAN - PRAKTIKUM 13 ===");
        String akhiran = String.valueOf(System.currentTimeMillis() % 100000000L);

        System.out.println();
        System.out.println("[BAGIAN 1] Aturan Model (tanpa database)");
        final LocalDate hariIni = LocalDate.now();
        final DetailPinjam satu = DetailPinjam.baru("UJI-1", "Barang Uji", 1);
        harusDitolak("A01 Nama peminjam kosong", () ->
                Peminjaman.baru("PJM-UJI", "   ", hariIni, Collections.singletonList(satu)));
        harusDitolak("A02 Daftar barang kosong", () ->
                Peminjaman.baru("PJM-UJI", "Peminjam Uji", hariIni, new ArrayList<DetailPinjam>()));
        harusDitolak("A03 Jumlah pinjam 0", () -> DetailPinjam.baru("UJI-1", "Barang Uji", 0));
        harusDitolak("A04 Barang yang sama dua kali", () ->
                Peminjaman.baru("PJM-UJI", "Peminjam Uji", hariIni,
                        Arrays.asList(satu, DetailPinjam.baru("uji-1", "Barang Uji", 2))));
        String nomorContoh = Peminjaman.buatNomor(LocalDateTime.now());
        periksa("A05 Nomor otomatis " + nomorContoh + " (" + nomorContoh.length() + " karakter)",
                nomorContoh.startsWith("PJM-") && nomorContoh.length() <= Peminjaman.MAKS_NOMOR);
        // Tugas individu (Bagian I): tambahkan uji A06 di sini.

        System.out.println();
        System.out.println("[BAGIAN 2] Transaksi di MySQL (PeminjamanDAOImpl)");
        final BarangDAO barangDao = new BarangDAOImpl();
        final PeminjamanDAO dao = new PeminjamanDAOImpl();
        final String kodeA = "UJ13-" + akhiran + "A";
        final String kodeB = "UJ13-" + akhiran + "B";
        final String nomorBerhasil = "UJ13-" + akhiran + "-1";
        try {
            List<Kategori> daftar = new KategoriDAOImpl().semua();
            if (daftar.isEmpty()) {
                periksa("T00 Tabel kategori berisi data", false);
            } else {
                Kategori kat = daftar.get(0);
                barangDao.tambah(new Barang(kodeA, "Barang Uji P13 A", kat.getId(), kat.getNama(), 5, "Uji P13"));
                barangDao.tambah(new Barang(kodeB, "Barang Uji P13 B", kat.getId(), kat.getNama(), 1, "Uji P13"));
                periksa("T00 Persiapan: " + kodeA + " stok 5, " + kodeB + " stok 1", true);
            }
        } catch (SQLException e) {
            periksa("T00 Koneksi database -> SQLState " + e.getSQLState() + ", kode "
                    + e.getErrorCode() + ": " + e.getMessage(), false);
            System.out.println("        Bagian 2 dihentikan. Jalankan koneksi/UjiKoneksi.java untuk diagnosis.");
            tutup();
            return;
        }
        if (gagal > 0) {
            tutup();
            return;
        }

        uji("T01 Simpan 2 A + 1 B", () -> {
            int id = dao.simpan(transaksi(nomorBerhasil, kodeA, 2, kodeB, 1), "p09_admin");
            RiwayatPinjam r = cariRiwayat(dao, nomorBerhasil);
            periksa("T01 Simpan 2 A + 1 B -> berhasil (id " + id + "), riwayat 2 jenis / 3 unit",
                    id > 0 && r != null && r.getJumlahJenis() == 2 && r.getTotalUnit() == 3
                    && "DIPINJAM".equals(r.getStatus()));
        });
        uji("T02 Stok setelah T01", () ->
                periksa("T02 Stok berkurang: A = 3, B = 0",
                        stok(barangDao, kodeA) == 3 && stok(barangDao, kodeB) == 0));

        final String nomorGagal = "UJ13-" + akhiran + "-2";
        harusGagal("T03 Simpan 1 A + 1 B (stok B habis)", PeminjamanDAO.KODE_STOK_KURANG,
                () -> dao.simpan(transaksi(nomorGagal, kodeA, 1, kodeB, 1), "p09_admin"));
        uji("T04 Rollback setelah T03", () ->
                periksa("T04 Rollback: stok A tetap 3 dan header " + nomorGagal + " tidak ada",
                        stok(barangDao, kodeA) == 3 && cariRiwayat(dao, nomorGagal) == null));

        harusGagal("T05 Akun nonaktif mencatat peminjaman", PeminjamanDAO.KODE_AKUN_TIDAK_AKTIF,
                () -> dao.simpan(transaksi("UJ13-" + akhiran + "-3", kodeA, 1, null, 0), "p09_nonaktif"));
        harusGagal("T06 Nomor transaksi kembar", 1062,
                () -> dao.simpan(transaksi(nomorBerhasil, kodeA, 1, null, 0), "p09_admin"));
        harusGagal("T07 Barang yang tidak ada", PeminjamanDAO.KODE_STOK_KURANG,
                () -> dao.simpan(transaksi("UJ13-" + akhiran + "-4", kodeA, 1,
                        "UJ13-" + akhiran + "Z", 1), "p09_admin"));
        uji("T08 Stok akhir", () ->
                periksa("T08 Setelah T05-T07 stok A tetap 3 (semua dibatalkan)",
                        stok(barangDao, kodeA) == 3));
        tutup();
    }

    /** Membuat transaksi uji berisi satu atau dua barang. */
    private static Peminjaman transaksi(String nomor, String kode1, int jumlah1,
            String kode2, int jumlah2) {
        List<DetailPinjam> detail = new ArrayList<DetailPinjam>();
        detail.add(DetailPinjam.baru(kode1, "Barang Uji", jumlah1));
        if (kode2 != null) {
            detail.add(DetailPinjam.baru(kode2, "Barang Uji", jumlah2));
        }
        return Peminjaman.baru(nomor, "Peminjam Uji P13", LocalDate.now(), detail);
    }

    private static int stok(BarangDAO dao, String kode) throws SQLException {
        Barang b = dao.cariByKode(kode);
        return b == null ? -1 : b.getJumlahTersedia();
    }

    private static RiwayatPinjam cariRiwayat(PeminjamanDAO dao, String nomor) throws SQLException {
        for (RiwayatPinjam r : dao.terbaru(50)) {
            if (r.getNomor().equals(nomor)) {
                return r;
            }
        }
        return null;
    }

    private static void harusDitolak(String nama, Pembuat pembuat) {
        try {
            pembuat.buat();
            periksa(nama + " -> seharusnya ditolak, tetapi diterima", false);
        } catch (IllegalArgumentException e) {
            periksa(nama + " -> ditolak: " + e.getMessage(), true);
        }
    }

    private static void uji(String nama, Langkah langkah) {
        try {
            langkah.jalankan();
        } catch (SQLException e) {
            periksa(nama + " -> error tidak diharapkan: SQLState " + e.getSQLState()
                    + ", kode " + e.getErrorCode() + ": " + e.getMessage(), false);
        }
    }

    private static void harusGagal(String nama, int kodeBenar, Langkah langkah) {
        try {
            langkah.jalankan();
            periksa(nama + " -> seharusnya ditolak, tetapi berhasil", false);
        } catch (SQLException e) {
            boolean sesuai = e.getErrorCode() == kodeBenar;
            periksa(nama + " -> ditolak, kode " + e.getErrorCode() + ": " + e.getMessage(), sesuai);
        }
    }

    private static void periksa(String keterangan, boolean benar) {
        if (benar) {
            lulus++;
            System.out.println("[LULUS] " + keterangan);
        } else {
            gagal++;
            System.out.println("[GAGAL] " + keterangan);
        }
    }

    private static void tutup() {
        System.out.println();
        System.out.println("HASIL: " + lulus + " lulus, " + gagal + " gagal");
        System.out.println(gagal == 0
                ? "=== TRANSAKSI PEMINJAMAN SESUAI KONTRAK ==="
                : "=== ADA UJI YANG GAGAL ===");
        System.out.println("Data uji berawalan UJ13- dibersihkan pada Langkah F4.");
    }
}