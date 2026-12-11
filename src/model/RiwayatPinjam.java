package model;

import java.io.Serializable;

/**
 * MODEL: ringkasan satu transaksi peminjaman untuk tabel riwayat (Praktikum 13).
 * Datanya hasil JOIN peminjaman, pengguna, dan detail_peminjaman.
 */
public final class RiwayatPinjam implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String nomor;
    private final String tanggal;
    private final String peminjam;
    private final String petugas;
    private final int jumlahJenis;
    private final int totalUnit;
    private final String status;

    public RiwayatPinjam(String nomor, String tanggal, String peminjam, String petugas,
            int jumlahJenis, int totalUnit, String status) {
        this.nomor = nomor;
        this.tanggal = tanggal;
        this.peminjam = peminjam;
        this.petugas = petugas;
        this.jumlahJenis = jumlahJenis;
        this.totalUnit = totalUnit;
        this.status = status;
    }

    public String getNomor() {
        return nomor;
    }

    public String getTanggal() {
        return tanggal;
    }

    public String getPeminjam() {
        return peminjam;
    }

    public String getPetugas() {
        return petugas;
    }

    public int getJumlahJenis() {
        return jumlahJenis;
    }

    public int getTotalUnit() {
        return totalUnit;
    }

    public String getStatus() {
        return status;
    }
}