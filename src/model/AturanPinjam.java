package model;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;

/**
 * MODEL: aturan waktu peminjaman (Praktikum 14).
 * Class ini tidak mengenal Swing (javax.swing) dan tidak mengenal SQL (java.sql),
 * sehingga dapat diuji tanpa form dan tanpa database.
 */
public final class AturanPinjam {

    /** Batas lama pinjam yang ditetapkan kepala laboratorium. */
    public static final int BATAS_HARI = 7;

    private AturanPinjam() {
    }

    /**
     * Menghitung lama pinjam dalam hari.
     * Masukan  : tanggal pinjam dengan format yyyy-MM-dd, contoh 2026-12-01; tanggal hari ini.
     * Keluaran : jumlah hari, minimal 0.
     * Gagal    : IllegalArgumentException jika format tanggal salah.
     */
    public static long lamaHari(String tanggalPinjam, LocalDate hariIni) {
        if (tanggalPinjam == null || hariIni == null) {
            throw new IllegalArgumentException("Tanggal pinjam dan tanggal hari ini wajib ada.");
        }
        LocalDate tanggal;
        try {
            tanggal = LocalDate.parse(tanggalPinjam.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(
                    "Format tanggal harus yyyy-MM-dd, contoh 2026-12-01.");
        }
        long hari = ChronoUnit.DAYS.between(tanggal, hariIni);
        return hari < 0 ? 0 : hari;
    }

    /**
     * Menentukan apakah peminjaman sudah melewati batas BATAS_HARI.
     * Contoh: pinjam 2026-12-01, hari ini 2026-12-08 (7 hari)  -> false.
     *         pinjam 2026-12-01, hari ini 2026-12-09 (8 hari)  -> true.
     */
    public static boolean terlambat(String tanggalPinjam, LocalDate hariIni) {
        // Tugas individu (Bagian H): ganti baris return di bawah ini dengan aturan Anda.
        return false;
    }
}