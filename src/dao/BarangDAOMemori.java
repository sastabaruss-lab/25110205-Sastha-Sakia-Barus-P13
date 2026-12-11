package dao;

import model.Barang;
import model.Kategori;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * IMPLEMENTASI KEDUA kontrak BarangDAO: data disimpan di memori, bukan di MySQL.
 *
 * Class ini dipakai oleh uji kontrak (uji/UjiKontrakBarangDAO) untuk membuktikan
 * bahwa satu kontrak dapat diisi dengan cara yang berbeda. Data hilang saat
 * program ditutup, jadi class ini TIDAK dipakai oleh aplikasi.
 *
 * Aturan database ditiru agar perilakunya sama dengan BarangDAOImpl:
 * kode unik (1062), kategori harus ada (1452), dan jumlah tidak negatif (4025).
 */
public final class BarangDAOMemori implements BarangDAO {

    /** Kode tidak membedakan huruf besar/kecil, sama seperti collation _ci di MySQL. */
    private final Map<String, Barang> data =
            new TreeMap<String, Barang>(String.CASE_INSENSITIVE_ORDER);
    private final Map<Integer, String> namaKategori = new TreeMap<Integer, String>();

    public BarangDAOMemori(List<Kategori> daftarKategori) {
        for (Kategori k : daftarKategori) {
            namaKategori.put(k.getId(), k.getNama());
        }
    }

    @Override
    public synchronized List<Barang> cari(String kataKunci) {
        String kunci = kataKunci == null ? "" : kataKunci.trim().toLowerCase(Locale.ROOT);
        List<Barang> hasil = new ArrayList<Barang>();
        // TreeMap menyimpan data berurut kode, sama seperti ORDER BY kode_barang.
        for (Barang b : data.values()) {
            if (kunci.isEmpty() || memuat(b.getKode(), kunci) || memuat(b.getNama(), kunci)
                    || memuat(b.getNamaKategori(), kunci)) {
                hasil.add(b);
            }
        }
        return hasil;
    }

    @Override
    public synchronized Barang cariByKode(String kode) {
        return kode == null ? null : data.get(kode);
    }

    @Override
    public synchronized int tambah(Barang b) throws SQLException {
        if (data.containsKey(b.getKode())) {
            throw new SQLException("Duplicate entry '" + b.getKode() + "' for key 'PRIMARY'",
                    "23000", 1062);
        }
        periksaAturan(b);
        data.put(b.getKode(), salin(b.getKode(), b));
        return 1;
    }

    @Override
    public synchronized int ubah(Barang b) throws SQLException {
        Barang lama = data.get(b.getKode());
        if (lama == null) {
            return 0;
        }
        periksaAturan(b);
        data.put(lama.getKode(), salin(lama.getKode(), b));
        return 1;
    }

    @Override
    public synchronized int hapus(String kode) {
        return data.remove(kode) == null ? 0 : 1;
    }

    /** Meniru aturan FOREIGN KEY dan CHECK pada tabel barang (Praktikum 5). */
    private void periksaAturan(Barang b) throws SQLException {
        if (!namaKategori.containsKey(b.getIdKategori())) {
            throw new SQLException("Cannot add or update a child row: "
                    + "a foreign key constraint fails (fk_barang_kategori)", "23000", 1452);
        }
        if (b.getJumlahTersedia() < 0) {
            throw new SQLException("CONSTRAINT `chk_barang_jumlah` failed", "23000", 4025);
        }
    }

    /** Membuat salinan baru; nama kategori diambil dari daftar kategori, seperti JOIN. */
    private Barang salin(String kode, Barang b) {
        return new Barang(kode, b.getNama(), b.getIdKategori(),
                namaKategori.get(b.getIdKategori()), b.getJumlahTersedia(), b.getKeterangan());
    }

    private static boolean memuat(String teks, String kunci) {
        return teks != null && teks.toLowerCase(Locale.ROOT).contains(kunci);
    }
}