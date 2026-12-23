package uji;

import dao.BarangDAO;
import dao.BarangDAOImpl;
import dao.KategoriDAOImpl;
import dao.PeminjamanDAO;
import dao.PeminjamanDAOImpl;
import dao.PengembalianDAO;
import dao.PengembalianDAOImpl;
import model.AturanPinjam;
import model.Barang;
import model.BarangDipinjam;
import model.DetailPinjam;
import model.Kategori;
import model.Peminjaman;
import model.RiwayatPinjam;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;

/**
 * Menguji aturan Model AturanPinjam dan transaksi PengembalianDAOImpl (Praktikum 14).
 * Bagian 1: aturan Model, tanpa database.
 * Bagian 2: transaksi pengembalian di MySQL dengan barang uji buatan program ini.
 * Jalankan: klik kanan file ini > Run File (Shift+F6).
 */
public final class UjiPengembalian {

    private static int lulus = 0;
    private static int gagal = 0;

    /** Satu langkah uji yang boleh melempar SQLException. */
    private interface Langkah {
        void jalankan() throws SQLException;
    }

    private UjiPengembalian() {
    }

    public static void main(String[] args) {
        System.out.println("=== UJI PENGEMBALIAN - PRAKTIKUM 14 ===");
        String akhiran = String.valueOf(System.currentTimeMillis() % 100000000L);

        System.out.println();
        System.out.println("[BAGIAN 1] Aturan Model AturanPinjam (tanpa database)");
        LocalDate tgl16 = LocalDate.of(2026, 12, 16);
        periksa("M01 Pinjam 2026-12-01, hari ini 2026-12-16 -> 15 hari",
                AturanPinjam.lamaHari("2026-12-01", tgl16) == 15);
        periksa("M02 Pinjam hari ini -> 0 hari",
                AturanPinjam.lamaHari("2026-12-16", tgl16) == 0);
        periksa("M03 Tanggal pinjam setelah hari ini -> dihitung 0 hari",
                AturanPinjam.lamaHari("2026-12-20", tgl16) == 0);
        // Tugas individu (Bagian H): tambahkan uji M04 dan M05 di sini.

        System.out.println();
        System.out.println("[BAGIAN 2] Transaksi pengembalian di MySQL (PengembalianDAOImpl)");
        final BarangDAO barangDao = new BarangDAOImpl();
        final PeminjamanDAO pinjamDao = new PeminjamanDAOImpl();
        final PengembalianDAO dao = new PengembalianDAOImpl();
        final String kodeA = "UJ14-" + akhiran + "A";
        final String kodeB = "UJ14-" + akhiran + "B";
        final String nomor1 = "UJ14-" + akhiran + "-1";
        final String nomor2 = "UJ14-" + akhiran + "-2";
        final String nomor3 = "UJ14-" + akhiran + "-3";
        try {
            List<Kategori> daftar = new KategoriDAOImpl().semua();
            if (daftar.isEmpty()) {
                periksa("K00 Tabel kategori berisi data", false);
            } else {
                Kategori kat = daftar.get(0);
                barangDao.tambah(new Barang(kodeA, "Barang Uji P14 A", kat.getId(), kat.getNama(), 5, "Uji P14"));
                barangDao.tambah(new Barang(kodeB, "Barang Uji P14 B", kat.getId(), kat.getNama(), 3, "Uji P14"));
                pinjamDao.simpan(transaksi(nomor1, kodeA, 2, kodeB, 1), "p09_admin");
                pinjamDao.simpan(transaksi(nomor2, kodeA, 1, null, 0), "p09_admin");
                pinjamDao.simpan(transaksi(nomor3, kodeB, 1, null, 0), "p09_admin");
                periksa("K00 Persiapan: 3 peminjaman uji, stok A = 2 dan B = 1",
                        stok(barangDao, kodeA) == 2 && stok(barangDao, kodeB) == 1);
            }
        } catch (SQLException e) {
            periksa("K00 Persiapan database -> SQLState " + e.getSQLState() + ", kode "
                    + e.getErrorCode() + ": " + e.getMessage(), false);
            System.out.println("        Bagian 2 dihentikan. Jalankan koneksi/UjiKoneksi.java untuk diagnosis.");
            tutup();
            return;
        }
        if (gagal > 0) {
            tutup();
            return;
        }

        uji("K01 Daftar masih dipinjam", () -> {
            List<RiwayatPinjam> hasil = dao.masihDipinjam("UJ14-" + akhiran);
            periksa("K01 Pencarian UJ14-" + akhiran + " -> 3 transaksi berstatus DIPINJAM",
                    hasil.size() == 3 && "DIPINJAM".equals(hasil.get(0).getStatus()));
        });
        uji("K02 Detail transaksi", () -> {
            List<BarangDipinjam> isi = dao.detail(nomor1);
            periksa("K02 Detail " + nomor1 + " -> 2 barang (A x 2, B x 1)",
                    isi.size() == 2
                    && isi.get(0).getKodeBarang().equals(kodeA) && isi.get(0).getJumlah() == 2
                    && isi.get(1).getKodeBarang().equals(kodeB) && isi.get(1).getJumlah() == 1);
        });
        uji("K03 Kembalikan transaksi 1", () -> {
            int unit = dao.kembalikan(nomor1, "p09_petugas");
            periksa("K03 Kembalikan " + nomor1 + " -> 3 unit kembali, stok A = 4 dan B = 2",
                    unit == 3 && stok(barangDao, kodeA) == 4 && stok(barangDao, kodeB) == 2);
        });
        uji("K04 Status transaksi 1", () -> {
            RiwayatPinjam r = cariRiwayat(pinjamDao, nomor1);
            periksa("K04 Status " + nomor1 + " = DIKEMBALIKAN dan hilang dari daftar dipinjam",
                    r != null && "DIKEMBALIKAN".equals(r.getStatus())
                    && dao.masihDipinjam(nomor1).isEmpty());
        });
        harusGagal("K05 Kembalikan transaksi 1 sekali lagi", PengembalianDAO.KODE_SUDAH_KEMBALI,
                () -> dao.kembalikan(nomor1, "p09_petugas"));
        uji("K06 Stok setelah K05", () ->
                periksa("K06 Setelah K05 stok tetap A = 4 dan B = 2 (tidak bertambah dua kali)",
                        stok(barangDao, kodeA) == 4 && stok(barangDao, kodeB) == 2));
        harusGagal("K07 Nomor transaksi yang tidak ada", PengembalianDAO.KODE_TIDAK_DITEMUKAN,
                () -> dao.kembalikan("UJ14-" + akhiran + "-X", "p09_petugas"));
        harusGagal("K08 Akun nonaktif mencatat pengembalian", PeminjamanDAO.KODE_AKUN_TIDAK_AKTIF,
                () -> dao.kembalikan(nomor2, "p09_nonaktif"));
        uji("K09 Rollback setelah K08", () -> {
            RiwayatPinjam r = cariRiwayat(pinjamDao, nomor2);
            periksa("K09 Setelah K08 " + nomor2 + " tetap DIPINJAM dan stok A tetap 4",
                    r != null && "DIPINJAM".equals(r.getStatus()) && stok(barangDao, kodeA) == 4);
        });
        uji("K10 Pencarian aman", () ->
                periksa("K10 Kata kunci % tidak dibaca sebagai pola -> 0 transaksi",
                        dao.masihDipinjam("%").isEmpty()));
        uji("K11 Kembalikan transaksi 2", () -> {
            int unit = dao.kembalikan(nomor2, "p09_admin");
            periksa("K11 Kembalikan " + nomor2 + " -> 1 unit kembali, stok A = 5",
                    unit == 1 && stok(barangDao, kodeA) == 5);
        });
        uji("K12 Dua klien bersamaan", () -> {
            int[] hasil = duaKlienBersamaan(dao, nomor3);
            periksa("K12 Dua klien mengembalikan " + nomor3 + " bersamaan -> "
                    + hasil[0] + " berhasil, " + hasil[1] + " ditolak 90004, stok B = "
                    + stok(barangDao, kodeB),
                    hasil[0] == 1 && hasil[1] == 1 && stok(barangDao, kodeB) == 3);
        });
        uji("K13 Stok akhir", () ->
                periksa("K13 Semua transaksi uji kembali: stok A = 5 dan B = 3 seperti awal",
                        stok(barangDao, kodeA) == 5 && stok(barangDao, kodeB) == 3
                        && dao.masihDipinjam("UJ14-" + akhiran).isEmpty()));
        tutup();
    }

    /**
     * Menjalankan dua "klien" (dua thread, dua koneksi) yang mengembalikan
     * transaksi yang sama pada waktu yang sama.
     * Keluaran: {jumlah berhasil, jumlah ditolak dengan kode 90004}.
     */
    private static int[] duaKlienBersamaan(final PengembalianDAO dao, final String nomor) {
        final int[] hasil = new int[2];
        final CountDownLatch mulai = new CountDownLatch(1);
        Thread[] klien = new Thread[2];
        for (int i = 0; i < klien.length; i++) {
            final String petugas = i == 0 ? "p09_admin" : "p09_petugas";
            klien[i] = new Thread(() -> {
                try {
                    mulai.await();
                    dao.kembalikan(nomor, petugas);
                    synchronized (hasil) {
                        hasil[0]++;
                    }
                } catch (SQLException e) {
                    if (e.getErrorCode() == PengembalianDAO.KODE_SUDAH_KEMBALI) {
                        synchronized (hasil) {
                            hasil[1]++;
                        }
                    } else {
                        System.out.println("        Error tidak diharapkan: kode "
                                + e.getErrorCode() + " - " + e.getMessage());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            klien[i].start();
        }
        mulai.countDown();
        for (Thread t : klien) {
            try {
                t.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        synchronized (hasil) {
            return new int[]{hasil[0], hasil[1]};
        }
    }

    /** Membuat transaksi uji berisi satu atau dua barang. */
    private static Peminjaman transaksi(String nomor, String kode1, int jumlah1,
            String kode2, int jumlah2) {
        List<DetailPinjam> detail = new ArrayList<DetailPinjam>();
        detail.add(DetailPinjam.baru(kode1, "Barang Uji", jumlah1));
        if (kode2 != null) {
            detail.add(DetailPinjam.baru(kode2, "Barang Uji", jumlah2));
        }
        return Peminjaman.baru(nomor, "Peminjam Uji P14", LocalDate.now(), detail);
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
                ? "=== TRANSAKSI PENGEMBALIAN SESUAI KONTRAK ==="
                : "=== ADA UJI YANG GAGAL ===");
        System.out.println("Data uji berawalan UJ14- dibersihkan pada Langkah E4.");
    }
}