package controller;

import akun.Sesi;
import dao.PeminjamanDAO;
import dao.PengembalianDAO;
import dao.PengembalianDAOImpl;
import model.AturanPinjam;
import model.BarangDipinjam;
import model.RiwayatPinjam;
import tampilan.FormPengembalian;
import java.awt.Window;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import javax.swing.SwingWorker;

/**
 * CONTROLLER: pengatur alur Form Pengembalian (Praktikum 14).
 *
 * Alur Catat Pengembalian:
 * View (klik) -> Controller -> konfirmasi -> DAO (satu transaksi) -> database
 *             <- Controller memilih pesan dan meminta View memperbarui tampilan.
 *
 * Controller tidak menyusun komponen Swing dan tidak berisi teks SQL.
 */
public final class PengembalianController {

    private final FormPengembalian view;
    private final Sesi sesi;
    private final PengembalianDAO dao;

    // ---------- Keadaan layar ----------
    private final List<RiwayatPinjam> daftarTransaksi = new ArrayList<RiwayatPinjam>();
    private final List<BarangDipinjam> daftarBarang = new ArrayList<BarangDipinjam>();
    private boolean sibuk = false;
    private String kataKunci = "";
    /** null = belum ada transaksi yang dipilih. */
    private RiwayatPinjam terpilih = null;

    public PengembalianController(FormPengembalian view, Sesi sesi, PengembalianDAO dao) {
        this.view = Objects.requireNonNull(view);
        this.sesi = Objects.requireNonNull(sesi, "Form pengembalian hanya dapat dibuka setelah login.");
        this.dao = Objects.requireNonNull(dao);

        view.tampilkanPetugas("Petugas: " + sesi.getNama() + " (" + sesi.getUsername()
                + ") | Peran: " + sesi.getPeran().toUpperCase()
                + " | Tanggal: " + LocalDate.now());

        view.onCari(this::cari);
        view.onTampilkanSemua(this::tampilkanSemua);
        view.onPilihTransaksi(this::pilihTransaksi);
        view.onKembalikan(this::kembalikan);
        view.onMuatUlang(() -> muatData(""));
        view.onTutup(this::tutup);
        aturTampilan();
    }

    /**
     * Merakit MVC form pengembalian, lalu menampilkannya.
     * Jendela bersifat modal: baris setelah setVisible(true) baru dijalankan
     * setelah jendela pengembalian ditutup.
     */
    public static void buka(Window pemilik, Sesi sesi) {
        FormPengembalian view = new FormPengembalian(pemilik);
        PengembalianController controller =
                new PengembalianController(view, sesi, new PengembalianDAOImpl());
        controller.muatData("");
        view.setVisible(true);
    }

    // =====================================================================
    // KEADAAN TAMPILAN
    // =====================================================================

    private void aturSibuk(boolean nilai) {
        sibuk = nilai;
        aturTampilan();
    }

    private void aturTampilan() {
        view.aturKomponen(!sibuk, terpilih != null && !daftarBarang.isEmpty());
    }

    private void kosongkanPilihan() {
        terpilih = null;
        daftarBarang.clear();
        view.isiDetail(daftarBarang);
        view.tampilkanTerpilih("Transaksi terpilih: -");
    }

    // =====================================================================
    // EVENT DARI VIEW
    // =====================================================================

    private void cari() {
        if (sibuk) {
            return;
        }
        kataKunci = view.getKataKunci().trim();
        muatData("");
    }

    private void tampilkanSemua() {
        if (sibuk) {
            return;
        }
        kataKunci = "";
        view.setKataKunci("");
        muatData("");
    }

    private void tutup() {
        if (sibuk) {
            view.tampilkanInfo("Tunggu sampai proses database selesai.");
            return;
        }
        view.tutup();
    }

    /** Baris transaksi diklik: baca barang-barangnya dari database. */
    private void pilihTransaksi() {
        if (sibuk) {
            return;
        }
        int baris = view.getBarisTransaksiTerpilih();
        if (baris < 0 || baris >= daftarTransaksi.size()) {
            return;
        }
        final RiwayatPinjam r = daftarTransaksi.get(baris);
        terpilih = r;
        daftarBarang.clear();
        view.isiDetail(daftarBarang);
        view.tampilkanTerpilih("Transaksi terpilih: " + r.getNomor() + " - " + r.getPeminjam());
        aturSibuk(true);
        view.setStatus("Membaca barang pada transaksi " + r.getNomor() + "...");
        new SwingWorker<List<BarangDipinjam>, Void>() {
            @Override
            protected List<BarangDipinjam> doInBackground() throws SQLException {
                return dao.detail(r.getNomor());
            }

            @Override
            protected void done() {
                try {
                    List<BarangDipinjam> hasil = get();
                    daftarBarang.addAll(hasil);
                    view.isiDetail(daftarBarang);
                    view.setStatus("Transaksi " + r.getNomor() + " berisi " + hasil.size()
                            + " jenis barang. Periksa fisik barang, lalu klik Catat Pengembalian.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    view.setStatus("Pembacaan terhenti. Klik baris transaksi sekali lagi.");
                } catch (ExecutionException e) {
                    view.setStatus("Gagal membaca barang. Klik Muat Ulang.");
                    view.tampilkanError("Informasi Database",
                            "Pembacaan barang gagal.\n" + jelaskanError(e.getCause()));
                } finally {
                    aturSibuk(false);
                }
            }
        }.execute();
    }

    // =====================================================================
    // CATAT PENGEMBALIAN: satu transaksi database
    // =====================================================================

    private void kembalikan() {
        if (sibuk) {
            return;
        }
        if (terpilih == null || daftarBarang.isEmpty()) {
            view.tampilkanInfo("Klik dahulu satu transaksi pada tabel bagian atas.");
            return;
        }
        final String nomor = terpilih.getNomor();
        StringBuilder isi = new StringBuilder();
        int totalUnit = 0;
        for (BarangDipinjam b : daftarBarang) {
            isi.append("- ").append(b.getKodeBarang()).append(" ").append(b.getNamaBarang())
                    .append(" : ").append(b.getJumlah()).append(" unit\n");
            totalUnit += b.getJumlah();
        }
        boolean yakin = view.konfirmasi("Konfirmasi Pengembalian",
                "Catat pengembalian " + nomor + " dari " + terpilih.getPeminjam() + "?\n\n"
                + isi + "\nTotal " + totalUnit + " unit akan kembali ke stok.");
        if (!yakin) {
            view.setStatus("Pengembalian dibatalkan. Belum ada data yang berubah.");
            return;
        }
        aturSibuk(true);
        view.setStatus("Mencatat pengembalian " + nomor + "...");
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws SQLException {
                return dao.kembalikan(nomor, sesi.getUsername());
            }

            @Override
            protected void done() {
                boolean muatUlang = true;
                String pesanMuat = "";
                try {
                    int unit = get();
                    pesanMuat = "Pengembalian " + nomor + " tercatat. ";
                    view.tampilkanInfo("Pengembalian " + nomor + " berhasil dicatat.\n"
                            + unit + " unit sudah kembali ke stok.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    pesanMuat = "Proses terhenti. Periksa daftar sebelum mencatat ulang. ";
                } catch (ExecutionException e) {
                    Throwable sebab = e.getCause();
                    if (putusKoneksi(sebab)) {
                        muatUlang = false;
                        view.setStatus("Koneksi terputus. Setelah server pulih, klik Muat Ulang "
                                + "dan periksa apakah transaksi masih ada di daftar.");
                    } else {
                        pesanMuat = "Pengembalian gagal; tidak ada data yang berubah. ";
                    }
                    view.tampilkanError("Pengembalian Gagal", jelaskanError(sebab));
                } finally {
                    aturSibuk(false);
                }
                if (muatUlang) {
                    muatData(pesanMuat);
                }
            }
        }.execute();
    }

    // =====================================================================
    // READ: transaksi yang masih dipinjam
    // =====================================================================

    private void muatData(final String pesanAwal) {
        if (sibuk) {
            return;
        }
        final String kunci = kataKunci;
        aturSibuk(true);
        kosongkanPilihan();
        view.setStatus(pesanAwal + "Memuat transaksi yang masih dipinjam...");
        new SwingWorker<List<RiwayatPinjam>, Void>() {
            @Override
            protected List<RiwayatPinjam> doInBackground() throws SQLException {
                return dao.masihDipinjam(kunci);
            }

            @Override
            protected void done() {
                try {
                    List<RiwayatPinjam> hasil = get();
                    daftarTransaksi.clear();
                    daftarTransaksi.addAll(hasil);
                    view.isiTransaksi(daftarTransaksi, susunLamaPinjam(daftarTransaksi));
                    String filter = kunci.isEmpty() ? "" : " (kata kunci: " + kunci + ")";
                    view.setStatus(pesanAwal + "Masih dipinjam: " + daftarTransaksi.size()
                            + " transaksi" + filter + ". Klik satu baris untuk melihat barangnya.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    view.setStatus("Pemuatan terhenti. Klik Muat Ulang.");
                } catch (ExecutionException e) {
                    view.setStatus(pesanAwal + "Gagal memuat data. Klik Muat Ulang.");
                    view.tampilkanError("Informasi Database",
                            "Pembacaan transaksi gagal.\n" + jelaskanError(e.getCause()));
                } finally {
                    aturSibuk(false);
                }
            }
        }.execute();
    }

    /** Menyusun teks kolom "Lama Pinjam" memakai aturan Model AturanPinjam. */
    private List<String> susunLamaPinjam(List<RiwayatPinjam> daftar) {
        LocalDate hariIni = LocalDate.now();
        List<String> hasil = new ArrayList<String>();
        for (RiwayatPinjam r : daftar) {
            String teks;
            try {
                long hari = AturanPinjam.lamaHari(r.getTanggal(), hariIni);
                teks = hari + " hari";
                if (AturanPinjam.terlambat(r.getTanggal(), hariIni)) {
                    teks += " - TERLAMBAT";
                }
            } catch (IllegalArgumentException e) {
                teks = "-";
            }
            hasil.add(teks);
        }
        return hasil;
    }

    // =====================================================================
    // MENERJEMAHKAN ERROR MENJADI PESAN
    // =====================================================================

    private static boolean putusKoneksi(Throwable sebab) {
        if (!(sebab instanceof SQLException)) {
            return false;
        }
        String state = ((SQLException) sebab).getSQLState();
        return state != null && state.startsWith("08");
    }

    private String jelaskanError(Throwable sebab) {
        if (!(sebab instanceof SQLException)) {
            return "Jenis gangguan: " + (sebab == null ? "-" : sebab.getClass().getSimpleName());
        }
        SQLException e = (SQLException) sebab;
        int kode = e.getErrorCode();
        String pesan;
        if (kode == PengembalianDAO.KODE_SUDAH_KEMBALI) {
            pesan = e.getMessage()
                    + "\nKemungkinan sudah dicatat petugas lain di komputer lain."
                    + "\nTidak ada data yang berubah (rollback).";
        } else if (kode == PengembalianDAO.KODE_TIDAK_DITEMUKAN) {
            pesan = e.getMessage() + "\nTidak ada data yang berubah (rollback).";
        } else if (kode == PeminjamanDAO.KODE_AKUN_TIDAK_AKTIF) {
            pesan = "Akun Anda sudah tidak aktif atau tidak ditemukan."
                    + "\nTransaksi dibatalkan (rollback). Hubungi admin laboratorium.";
        } else if (kode == 1142 || kode == 1143 || kode == 1044) {
            pesan = "Akun database belum memiliki hak yang diperlukan."
                    + "\nPeriksa SHOW GRANTS pada Praktikum 14 Langkah B2.";
        } else if (kode == 1213 || kode == 1205) {
            pesan = "Server sedang memproses transaksi lain pada data yang sama."
                    + "\nTransaksi dibatalkan. Coba lagi.";
        } else if (putusKoneksi(e)) {
            pesan = "Koneksi ke server database terputus."
                    + "\nSetelah MySQL hidup kembali, klik Muat Ulang sebelum mencatat ulang.";
        } else {
            pesan = "Periksa MySQL, konfigurasi koneksi, dan struktur tabel.";
        }
        return pesan + "\nSQLState: " + e.getSQLState() + "; kode: " + kode;
    }
}