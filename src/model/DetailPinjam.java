package model;

import java.io.Serializable;

/**
 * MODEL: satu baris barang di dalam satu transaksi peminjaman (Praktikum 13).
 * Sama dengan satu baris tabel detail_peminjaman.
 *
 * Objek hanya dapat dibuat lewat DetailPinjam.baru(...), yang memeriksa aturan.
 * Class ini tidak mengenal Swing (javax.swing) dan tidak mengenal SQL (java.sql).
 */
public final class DetailPinjam implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String kodeBarang;
    private final String namaBarang;
    private final int jumlah;

    private DetailPinjam(String kodeBarang, String namaBarang, int jumlah) {
        this.kodeBarang = kodeBarang;
        this.namaBarang = namaBarang;
        this.jumlah = jumlah;
    }

    /**
     * Membuat satu baris detail sambil memeriksa aturan data.
     * Jika aturan dilanggar, method ini melempar IllegalArgumentException
     * berisi pesan yang siap ditampilkan kepada pengguna.
     */
    public static DetailPinjam baru(String kodeBarang, String namaBarang, int jumlah) {
        String kode = kodeBarang == null ? "" : kodeBarang.trim();
        String nama = namaBarang == null ? "" : namaBarang.trim();
        if (kode.isEmpty()) {
            throw new IllegalArgumentException("Pilih barang terlebih dahulu.");
        }
        if (jumlah < 1) {
            throw new IllegalArgumentException("Jumlah pinjam minimal 1.");
        }
        // Tugas individu (Bagian I): tambahkan aturan batas jumlah per barang di sini.
        return new DetailPinjam(kode, nama, jumlah);
    }

    public String getKodeBarang() {
        return kodeBarang;
    }

    public String getNamaBarang() {
        return namaBarang;
    }

    public int getJumlah() {
        return jumlah;
    }
}