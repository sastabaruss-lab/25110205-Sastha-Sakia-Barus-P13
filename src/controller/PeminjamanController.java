package controller;

import akun.Sesi;
import dao.BarangDAO;
import dao.PeminjamanDAO;
import dao.PeminjamanDAOImpl;
import model.Barang;
import model.DetailPinjam;
import model.Peminjaman;
import model.RiwayatPinjam;
import tampilan.FormPeminjaman;
import java.awt.Window;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import javax.swing.SwingWorker;

/**
 * CONTROLLER: pengatur alur Form Peminjaman (Praktikum 13).
 *
 * Alur Simpan:
 * View (klik) -> Controller -> Model (Peminjaman.baru) -> DAO (satu transaksi) -> database
 *             <- Controller memilih pesan dan meminta View memperbarui tampilan.
 *
 * Controller tidak menyusun komponen Swing dan tidak berisi teks SQL.
 */
public final class PeminjamanController {

    private static final int BATAS_RIWAYAT = 20;

    private final FormPeminjaman view;
    private final Sesi sesi;
    private final BarangDAO barangDao;
    private final PeminjamanDAO peminjamanDao;

    // ---------- Keadaan layar ----------
    private final List<Barang> daftarBarang = new ArrayList<Barang>();
    private final List<DetailPinjam> daftarPinjam = new ArrayList<DetailPinjam>();
    private boolean sibuk = false;

    /** Hasil pembacaan stok barang dan riwayat dari database. */
    private static class DataTampilan {
        private List<Barang> barang;
        private List<RiwayatPinjam> riwayat;
    }

    public PeminjamanController(FormPeminjaman view, Sesi sesi, BarangDAO barangDao,
            PeminjamanDAO peminjamanDao) {
        this.view = Objects.requireNonNull(view);
        this.sesi = Objects.requireNonNull(sesi, "Form peminjaman hanya dapat dibuka setelah login.");
        this.barangDao = Objects.requireNonNull(barangDao);
        this.peminjamanDao = Objects.requireNonNull(peminjamanDao);

        view.tampilkanPetugas("Petugas: " + sesi.getNama() + " (" + sesi.getUsername()
                + ") | Peran: " + sesi.getPeran().toUpperCase());
        view.tampilkanTanggal(LocalDate.now().toString());

        view.onTambahBaris(this::tambahBaris);
        view.onHapusBaris(this::hapusBaris);
        view.onKosongkan(this::kosongkan);
        view.onSimpan(this::simpan);
        view.onMuatUlang(() -> muatData(""));
        view.onTutup(this::tutup);
        aturTampilan();
    }

    /**
     * Merakit MVC form peminjaman, lalu menampilkannya.
     * Jendela bersifat modal: baris setelah setVisible(true) baru dijalankan
     * setelah jendela peminjaman ditutup.
     */
    public static void buka(Window pemilik, Sesi sesi, BarangDAO barangDao) {
        FormPeminjaman view = new FormPeminjaman(pemilik);
        PeminjamanController controller =
                new PeminjamanController(view, sesi, barangDao, new PeminjamanDAOImpl());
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
        view.aturKomponen(!sibuk, !daftarBarang.isEmpty(), !daftarPinjam.isEmpty());
    }

    // =====================================================================
    // DAFTAR BARANG YANG AKAN DIPINJAM (belum menyentuh database)
    // =====================================================================

    private void tambahBaris() {
        if (sibuk) {
            return;
        }
        Barang b = view.getBarangTerpilih();
        if (b == null) {
            view.tampilkanInfo("Pilih barang terlebih dahulu.");
            return;
        }
        int jumlah;
        try {
            jumlah = Integer.parseInt(view.getJumlahInput().trim());
        } catch (NumberFormatException e) {
            view.tampilkanInfo("Jumlah harus bilangan bulat, misalnya 1 atau 2.");
            return;
        }
        DetailPinjam baris;
        try {
            baris = DetailPinjam.baru(b.getKode(), b.getNama(), jumlah);
        } catch (IllegalArgumentException e) {
            view.tampilkanInfo(e.getMessage());
            return;
        }
        for (DetailPinjam ada : daftarPinjam) {
            if (ada.getKodeBarang().equalsIgnoreCase(baris.getKodeBarang())) {
                view.tampilkanInfo("Barang " + baris.getKodeBarang() + " sudah ada di daftar.\n"
                        + "Hapus barisnya dahulu jika ingin mengubah jumlah.");
                return;
            }
        }
        if (daftarPinjam.size() >= Peminjaman.MAKS_BARIS) {
            view.tampilkanInfo("Satu transaksi maksimal 10 jenis barang.");
            return;
        }
        if (jumlah > b.getJumlahTersedia()) {
            view.tampilkanInfo("Jumlah melebihi stok yang terlihat di layar (stok "
                    + b.getJumlahTersedia() + ").\n"
                    + "Klik Muat Ulang Stok jika stok baru saja berubah.");
            return;
        }
        daftarPinjam.add(baris);
        view.isiDaftar(daftarPinjam);
        view.setJumlahInput("1");
        view.setStatus("Barang " + baris.getKodeBarang() + " ditambahkan ke daftar. "
                + "Daftar berisi " + daftarPinjam.size() + " jenis barang.");
        aturTampilan();
    }

    private void hapusBaris() {
        if (sibuk) {
            return;
        }
        int baris = view.getBarisDaftarTerpilih();
        if (baris < 0 || baris >= daftarPinjam.size()) {
            view.tampilkanInfo("Klik dahulu satu baris pada Daftar Barang Dipinjam.");
            return;
        }
        DetailPinjam dihapus = daftarPinjam.remove(baris);
        view.isiDaftar(daftarPinjam);
        view.setStatus("Barang " + dihapus.getKodeBarang() + " dikeluarkan dari daftar.");
        aturTampilan();
    }

    private void kosongkan() {
        if (sibuk) {
            return;
        }
        daftarPinjam.clear();
        view.isiDaftar(daftarPinjam);
        view.kosongkanPeminjam();
        view.setStatus("Daftar dikosongkan. Belum ada data yang disimpan.");
        aturTampilan();
        view.fokusKePeminjam();
    }

    private void tutup() {
        if (sibuk) {
            view.tampilkanInfo("Tunggu sampai proses database selesai.");
            return;
        }
        view.tutup();
    }

    // =====================================================================
    // SIMPAN: satu transaksi database
    // =====================================================================

    private void simpan() {
        if (sibuk) {
            return;
        }
        final Peminjaman p;
        try {
            p = Peminjaman.baru(Peminjaman.buatNomor(LocalDateTime.now()),
                    view.getNamaPeminjam(), LocalDate.now(), daftarPinjam);
        } catch (IllegalArgumentException e) {
            view.tampilkanInfo(e.getMessage());
            return;
        }
        boolean yakin = view.konfirmasi("Konfirmasi Peminjaman",
                "Simpan peminjaman untuk " + p.getNamaPeminjam() + "?\n"
                + p.getDetail().size() + " jenis barang, total " + p.getTotalUnit() + " unit.");
        if (!yakin) {
            view.setStatus("Penyimpanan dibatalkan. Belum ada data yang disimpan.");
            return;
        }
        aturSibuk(true);
        view.setStatus("Menyimpan peminjaman " + p.getNomor() + "...");
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws SQLException {
                return peminjamanDao.simpan(p, sesi.getUsername());
            }

            @Override
            protected void done() {
                boolean berhasil = false;
                boolean muatUlang = true;
                String pesanMuat = "";
                try {
                    get();
                    berhasil = true;
                    pesanMuat = "Peminjaman " + p.getNomor() + " tersimpan. ";
                    view.tampilkanInfo("Peminjaman " + p.getNomor() + " berhasil disimpan.\n"
                            + "Stok barang sudah dikurangi.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    pesanMuat = "Proses terhenti. Periksa riwayat sebelum menyimpan ulang. ";
                } catch (ExecutionException e) {
                    Throwable sebab = e.getCause();
                    if (putusKoneksi(sebab)) {
                        muatUlang = false;
                        view.setStatus("Koneksi terputus. Periksa riwayat setelah server pulih "
                                + "sebelum menyimpan ulang.");
                    } else {
                        pesanMuat = "Peminjaman gagal; tidak ada data yang tersimpan. ";
                    }
                    view.tampilkanError("Peminjaman Gagal", jelaskanError(sebab));
                } finally {
                    aturSibuk(false);
                }
                if (berhasil) {
                    daftarPinjam.clear();
                    view.isiDaftar(daftarPinjam);
                    view.kosongkanPeminjam();
                    aturTampilan();
                }
                if (muatUlang) {
                    muatData(pesanMuat);
                }
            }
        }.execute();
    }

    // =====================================================================
    // READ: stok barang dan riwayat peminjaman
    // =====================================================================

    private void muatData(final String pesanAwal) {
        if (sibuk) {
            return;
        }
        Barang pilihanLama = view.getBarangTerpilih();
        final String kodeLama = pilihanLama == null ? null : pilihanLama.getKode();
        aturSibuk(true);
        view.setStatus(pesanAwal + "Memuat stok dan riwayat dari database...");
        new SwingWorker<DataTampilan, Void>() {
            @Override
            protected DataTampilan doInBackground() throws SQLException {
                DataTampilan data = new DataTampilan();
                data.barang = barangDao.cari("");
                data.riwayat = peminjamanDao.terbaru(BATAS_RIWAYAT);
                return data;
            }

            @Override
            protected void done() {
                try {
                    DataTampilan data = get();
                    daftarBarang.clear();
                    daftarBarang.addAll(data.barang);
                    view.isiBarang(daftarBarang, kodeLama);
                    view.isiRiwayat(data.riwayat);
                    view.setStatus(pesanAwal + "Stok terbaru dimuat: " + daftarBarang.size()
                            + " barang. Riwayat: " + data.riwayat.size() + " transaksi terakhir.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    view.setStatus("Pemuatan terhenti. Klik Muat Ulang Stok.");
                } catch (ExecutionException e) {
                    view.setStatus(pesanAwal + "Gagal memuat stok. Klik Muat Ulang Stok.");
                    view.tampilkanError("Informasi Database",
                            "Pembacaan stok dan riwayat gagal.\n" + jelaskanError(e.getCause()));
                } finally {
                    aturSibuk(false);
                }
            }
        }.execute();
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
        if (kode == PeminjamanDAO.KODE_STOK_KURANG) {
            pesan = e.getMessage()
                    + "\nSeluruh transaksi dibatalkan (rollback): stok dan riwayat tidak berubah.";
        } else if (kode == PeminjamanDAO.KODE_AKUN_TIDAK_AKTIF) {
            pesan = "Akun Anda sudah tidak aktif atau tidak ditemukan."
                    + "\nTransaksi dibatalkan (rollback). Hubungi admin laboratorium.";
        } else if (kode == 1062) {
            pesan = "Nomor transaksi sudah dipakai."
                    + "\nKlik Simpan Peminjaman sekali lagi untuk membuat nomor baru.";
        } else if (kode == 1142 || kode == 1044) {
            pesan = "Akun database belum memiliki hak yang diperlukan."
                    + "\nPeriksa SHOW GRANTS pada Praktikum 13 Langkah B2.";
        } else if (kode == 1213 || kode == 1205) {
            pesan = "Server sedang memproses transaksi lain pada barang yang sama."
                    + "\nTransaksi dibatalkan. Coba simpan lagi.";
        } else if (kode == 4025 || kode == 3819) {
            pesan = "Nilai melanggar aturan database (CHECK). Transaksi dibatalkan.";
        } else if (putusKoneksi(e)) {
            pesan = "Koneksi ke server database terputus."
                    + "\nSetelah MySQL hidup kembali, periksa Riwayat sebelum menyimpan ulang.";
        } else {
            pesan = "Periksa MySQL, konfigurasi koneksi, dan struktur tabel.";
        }
        return pesan + "\nSQLState: " + e.getSQLState() + "; kode: " + kode;
    }
}