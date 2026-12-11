package uji;

import dao.BarangDAO;
import dao.BarangDAOImpl;
import dao.BarangDAOMemori;
import dao.KategoriDAOImpl;
import model.Barang;
import model.Kategori;
import java.sql.SQLException;
import java.util.Collections;
import java.util.List;

/**
 * Menguji KONTRAK BarangDAO pada dua implementasi dengan uji yang SAMA:
 * Bagian 1: BarangDAOMemori (tanpa database)
 * Bagian 2: BarangDAOImpl   (MySQL melalui JDBC)
 *
 * Barang uji dibuat dengan kode unik lalu dihapus lagi di akhir,
 * sehingga data BRG-001 sampai BRG-008 tidak tersentuh.
 * Jalankan: klik kanan file ini > Run File (Shift+F6).
 */
public final class UjiKontrakBarangDAO {

    private static int lulus = 0;
    private static int gagal = 0;

    /** Satu langkah uji yang boleh melempar SQLException. */
    private interface Langkah {
        void jalankan() throws SQLException;
    }

    private UjiKontrakBarangDAO() {
    }

    public static void main(String[] args) {
        System.out.println("=== UJI KONTRAK BarangDAO - PRAKTIKUM 12 ===");
        // Akhiran angka agar kode barang uji selalu baru setiap kali dijalankan.
        String akhiran = String.valueOf(System.currentTimeMillis() % 100000000L);

        System.out.println();
        System.out.println("[BAGIAN 1] Implementasi: BarangDAOMemori (tanpa database)");
        Kategori katMemori = new Kategori(1, "Perangkat Input");
        BarangDAO memori = new BarangDAOMemori(Collections.singletonList(katMemori));
        ujiKontrak(memori, katMemori, "MEM12-" + akhiran);

        System.out.println();
        System.out.println("[BAGIAN 2] Implementasi: BarangDAOImpl (MySQL melalui JDBC)");
        Kategori katDb = null;
        try {
            List<Kategori> daftar = new KategoriDAOImpl().semua();
            if (daftar.isEmpty()) {
                periksa("K00 Tabel kategori berisi data", false);
            } else {
                katDb = daftar.get(0);
                periksa("K00 Koneksi berhasil; kategori uji: " + katDb.getNama()
                        + " (id " + katDb.getId() + ")", true);
            }
        } catch (SQLException e) {
            periksa("K00 Koneksi database -> " + ringkas(e), false);
            System.out.println("        Bagian 2 dihentikan. Jalankan koneksi/UjiKoneksi.java untuk diagnosis.");
        }
        if (katDb != null) {
            ujiKontrak(new BarangDAOImpl(), katDb, "JDB12-" + akhiran);
        }

        System.out.println();
        System.out.println("HASIL: " + lulus + " lulus, " + gagal + " gagal");
        System.out.println(gagal == 0
                ? "=== KEDUA IMPLEMENTASI MEMENUHI KONTRAK ==="
                : "=== ADA UJI YANG GAGAL ===");
    }

    /** Lima belas uji yang sama untuk setiap implementasi BarangDAO. */
    private static void ujiKontrak(final BarangDAO dao, final Kategori kat, final String kode) {
        final String kodeTidakAda = kode + "X";
        final String kodeNegatif = kode + "N";
        final String kodeTanpaKategori = kode + "F";
        final Barang awal = new Barang(kode, "Barang Uji Kontrak", kat.getId(), kat.getNama(),
                5, "Rak Uji");
        final Barang diubah = new Barang(kode, "Barang Uji Kontrak (diubah)", kat.getId(),
                kat.getNama(), 9, "Rak Uji 2");
        try {
            uji("K01 cari(\"\") mengembalikan list, bukan null", () -> {
                List<Barang> semua = dao.cari("");
                periksa("K01 cari(\"\") mengembalikan list (" + semua.size() + " barang)",
                        semua != null);
            });
            uji("K02 tambah() barang baru", () ->
                    periksa("K02 tambah() barang baru -> 1", dao.tambah(awal) == 1));
            harusGagal("K03 tambah() kode yang sama", new int[]{1062}, () -> dao.tambah(awal));
            uji("K04 cariByKode() menemukan barang", () -> {
                Barang b = dao.cariByKode(kode);
                periksa("K04 cariByKode() -> isi sama dengan yang disimpan", b != null
                        && "Barang Uji Kontrak".equals(b.getNama())
                        && b.getIdKategori() == kat.getId()
                        && kat.getNama().equals(b.getNamaKategori())
                        && b.getJumlahTersedia() == 5
                        && "Rak Uji".equals(b.getKeterangan()));
            });
            uji("K05 cariByKode() kode tidak ada", () ->
                    periksa("K05 cariByKode() kode tidak ada -> null",
                            dao.cariByKode(kodeTidakAda) == null));
            uji("K06 cari() dengan kode", () ->
                    periksa("K06 cari(kode) -> tepat 1 barang", dao.cari(kode).size() == 1));
            uji("K07 cari(\"%\")", () ->
                    periksa("K07 cari(\"%\") dibaca sebagai huruf biasa, bukan \"semua\"",
                            dao.cari("%").size() < dao.cari("").size()));
            uji("K08 ubah() barang yang ada", () -> {
                int baris = dao.ubah(diubah);
                Barang b = dao.cariByKode(kode);
                periksa("K08 ubah() -> 1 dan nilai baru tersimpan", baris == 1 && b != null
                        && "Barang Uji Kontrak (diubah)".equals(b.getNama())
                        && b.getJumlahTersedia() == 9);
            });
            uji("K09 ubah() dengan nilai yang sama", () ->
                    periksa("K09 ubah() nilai sama -> tetap 1", dao.ubah(diubah) == 1));
            uji("K10 ubah() kode tidak ada", () ->
                    periksa("K10 ubah() kode tidak ada -> 0", dao.ubah(new Barang(kodeTidakAda,
                            "Tidak Ada", kat.getId(), kat.getNama(), 1, "")) == 0));
            harusGagal("K11 tambah() jumlah -1 (melewati Model)", new int[]{4025, 3819}, () ->
                    dao.tambah(new Barang(kodeNegatif, "Jumlah Negatif", kat.getId(),
                            kat.getNama(), -1, "")));
            harusGagal("K12 tambah() kategori tidak ada", new int[]{1452}, () ->
                    dao.tambah(new Barang(kodeTanpaKategori, "Tanpa Kategori", 999999,
                            "?", 1, "")));
            uji("K13 hapus() barang yang ada", () ->
                    periksa("K13 hapus() -> 1", dao.hapus(kode) == 1));
            uji("K14 hapus() untuk kedua kalinya", () ->
                    periksa("K14 hapus() lagi -> 0", dao.hapus(kode) == 0));
            uji("K15 cariByKode() setelah dihapus", () ->
                    periksa("K15 cariByKode() setelah dihapus -> null",
                            dao.cariByKode(kode) == null));
        } finally {
            bersihkan(dao, kode, kodeNegatif, kodeTanpaKategori);
        }
    }

    /** Menjalankan satu uji; SQLException yang tidak diharapkan dicatat sebagai GAGAL. */
    private static void uji(String nama, Langkah langkah) {
        try {
            langkah.jalankan();
        } catch (SQLException e) {
            periksa(nama + " -> error tidak diharapkan: " + ringkas(e), false);
        }
    }

    /** Uji yang HARUS ditolak database dengan salah satu kode error tertentu. */
    private static void harusGagal(String nama, int[] kodeBenar, Langkah langkah) {
        try {
            langkah.jalankan();
            periksa(nama + " -> seharusnya ditolak, tetapi berhasil", false);
        } catch (SQLException e) {
            boolean sesuai = false;
            for (int k : kodeBenar) {
                if (e.getErrorCode() == k) {
                    sesuai = true;
                }
            }
            periksa(nama + " -> ditolak, kode " + e.getErrorCode()
                    + (sesuai ? "" : " (kode tidak sesuai harapan)"), sesuai);
        }
    }

    /** Menghapus sisa barang uji. Error di sini diabaikan karena hanya pembersihan. */
    private static void bersihkan(BarangDAO dao, String... daftarKode) {
        for (String k : daftarKode) {
            try {
                dao.hapus(k);
            } catch (SQLException e) {
                System.out.println("        (pembersihan " + k + " gagal: " + ringkas(e) + ")");
            }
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

    private static String ringkas(SQLException e) {
        String pesan = e.getMessage() == null ? "" : e.getMessage().split("\\R")[0];
        if (pesan.length() > 90) {
            pesan = pesan.substring(0, 90) + "...";
        }
        return "SQLState " + e.getSQLState() + ", kode " + e.getErrorCode() + ": " + pesan;
    }
}