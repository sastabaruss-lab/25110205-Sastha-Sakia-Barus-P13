package model;

import java.io.Serializable;

/**
 * MODEL: satu barang yang masih berada di tangan peminjam (Praktikum 14).
 * Datanya dibaca dari tabel detail_peminjaman yang digabung dengan tabel barang.
 *
 * Class ini hanya untuk MENAMPILKAN data yang sudah tersimpan, sehingga tidak
 * memeriksa aturan seperti DetailPinjam.baru(...). Aturan peminjaman (misalnya
 * batas 5 unit dari tugas Praktikum 13) tidak boleh menolak data lama yang dibaca.
 */
public final class BarangDipinjam implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String kodeBarang;
    private final String namaBarang;
    private final int jumlah;

    public BarangDipinjam(String kodeBarang, String namaBarang, int jumlah) {
        this.kodeBarang = kodeBarang;
        this.namaBarang = namaBarang;
        this.jumlah = jumlah;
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