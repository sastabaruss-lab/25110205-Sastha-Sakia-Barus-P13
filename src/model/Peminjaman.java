package model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * MODEL: satu transaksi peminjaman = satu header + beberapa baris detail (Praktikum 13).
 * Header disimpan di tabel peminjaman, detail di tabel detail_peminjaman.
 *
 * Data dari isian pengguna WAJIB dibuat lewat Peminjaman.baru(...), yang memeriksa aturan.
 * Class ini tidak mengenal Swing (javax.swing) dan tidak mengenal SQL (java.sql).
 */
public final class Peminjaman {

    /** Batas mengikuti kolom tabel peminjaman (Praktikum 5) dan kebutuhan laboratorium. */
    public static final int MAKS_NOMOR = 20;
    public static final int MAKS_NAMA = 100;
    public static final int MAKS_BARIS = 10;

    private static final DateTimeFormatter FORMAT_NOMOR =
            DateTimeFormatter.ofPattern("yyMMddHHmmssSSS");

    private final String nomor;
    private final String namaPeminjam;
    private final LocalDate tanggalPinjam;
    private final List<DetailPinjam> detail;

    private Peminjaman(String nomor, String namaPeminjam, LocalDate tanggalPinjam,
            List<DetailPinjam> detail) {
        this.nomor = nomor;
        this.namaPeminjam = namaPeminjam;
        this.tanggalPinjam = tanggalPinjam;
        this.detail = detail;
    }

    /**
     * Membuat transaksi dari isian pengguna sambil memeriksa aturan data.
     * Jika ada aturan yang dilanggar, method ini melempar IllegalArgumentException.
     */
    public static Peminjaman baru(String nomor, String namaPeminjam, LocalDate tanggalPinjam,
            List<DetailPinjam> detail) {
        String no = nomor == null ? "" : nomor.trim();
        String nama = namaPeminjam == null ? "" : namaPeminjam.trim();

        if (no.isEmpty() || no.length() > MAKS_NOMOR) {
            throw new IllegalArgumentException("Nomor transaksi wajib ada, maksimal 20 karakter.");
        }
        if (nama.isEmpty()) {
            throw new IllegalArgumentException("Nama peminjam wajib diisi.");
        }
        if (nama.length() > MAKS_NAMA) {
            throw new IllegalArgumentException("Nama peminjam maksimal 100 karakter.");
        }
        if (tanggalPinjam == null) {
            throw new IllegalArgumentException("Tanggal pinjam wajib ada.");
        }
        if (detail == null || detail.isEmpty()) {
            throw new IllegalArgumentException(
                    "Daftar barang masih kosong. Tambahkan minimal satu barang.");
        }
        if (detail.size() > MAKS_BARIS) {
            throw new IllegalArgumentException("Satu transaksi maksimal 10 jenis barang.");
        }
        List<DetailPinjam> salinan = new ArrayList<DetailPinjam>();
        for (DetailPinjam d : detail) {
            if (d == null) {
                throw new IllegalArgumentException("Daftar barang berisi baris kosong.");
            }
            for (DetailPinjam sudahAda : salinan) {
                if (sudahAda.getKodeBarang().equalsIgnoreCase(d.getKodeBarang())) {
                    throw new IllegalArgumentException("Barang " + d.getKodeBarang()
                            + " tercatat dua kali. Satu barang cukup satu baris.");
                }
            }
            salinan.add(d);
        }
        return new Peminjaman(no, nama, tanggalPinjam, Collections.unmodifiableList(salinan));
    }

    /** Membuat nomor transaksi dari waktu, contoh PJM-261209081530123 (19 karakter). */
    public static String buatNomor(LocalDateTime waktu) {
        return "PJM-" + waktu.format(FORMAT_NOMOR);
    }

    public String getNomor() {
        return nomor;
    }

    public String getNamaPeminjam() {
        return namaPeminjam;
    }

    public LocalDate getTanggalPinjam() {
        return tanggalPinjam;
    }

    /** Daftar detail yang tidak dapat diubah dari luar. */
    public List<DetailPinjam> getDetail() {
        return detail;
    }

    /** Jumlah seluruh unit barang pada transaksi ini. */
    public int getTotalUnit() {
        int total = 0;
        for (DetailPinjam d : detail) {
            total += d.getJumlah();
        }
        return total;
    }
}