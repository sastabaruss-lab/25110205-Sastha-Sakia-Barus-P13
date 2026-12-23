package tampilan;

import model.BarangDipinjam;
import model.RiwayatPinjam;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * VIEW: jendela pencatatan pengembalian barang (Praktikum 14).
 *
 * Sama seperti FormPeminjaman, View ini hanya:
 * 1. menyusun komponen,
 * 2. memberikan isian kepada Controller (method get...),
 * 3. menampilkan data dan pesan yang diminta Controller.
 * View TIDAK berisi SQL dan TIDAK memanggil DAO.
 */
public class FormPengembalian extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final Runnable TANPA_AKSI = () -> { };

    // ---------- Komponen identitas dan pencarian ----------
    private final JLabel lblPetugas = new JLabel(" ");
    private final JTextField txtCari = new JTextField(22);
    private final JButton btnCari = new JButton("Cari");
    private final JButton btnSemua = new JButton("Tampilkan Semua");

    // ---------- Komponen tindakan ----------
    private final JLabel lblTerpilih = new JLabel("Transaksi terpilih: -");
    private final JButton btnKembalikan = new JButton("Catat Pengembalian");
    private final JButton btnMuat = new JButton("Muat Ulang");
    private final JButton btnTutup = new JButton("Tutup");
    private final JLabel lblStatus = new JLabel("Menyiapkan form pengembalian...");

    // ---------- Tabel transaksi yang masih dipinjam ----------
    private final DefaultTableModel modelTransaksi = new DefaultTableModel(
            new Object[]{"Nomor", "Tgl Pinjam", "Peminjam", "Petugas", "Jenis", "Unit",
                "Lama Pinjam"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return column == 4 || column == 5 ? Integer.class : String.class;
        }
    };
    private final JTable tabelTransaksi = new JTable(modelTransaksi);

    // ---------- Tabel barang di dalam transaksi terpilih ----------
    private final DefaultTableModel modelDetail = new DefaultTableModel(
            new Object[]{"Kode", "Nama Barang", "Jumlah"}, 0) {
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return column == 2 ? Integer.class : String.class;
        }
    };
    private final JTable tabelDetail = new JTable(modelDetail);

    // ---------- Aksi yang dipasang oleh Controller ----------
    private transient Runnable aksiCari = TANPA_AKSI;
    private transient Runnable aksiTampilkanSemua = TANPA_AKSI;
    private transient Runnable aksiPilihTransaksi = TANPA_AKSI;
    private transient Runnable aksiKembalikan = TANPA_AKSI;
    private transient Runnable aksiMuatUlang = TANPA_AKSI;
    private transient Runnable aksiTutup = TANPA_AKSI;

    public FormPengembalian(Window pemilik) {
        super(pemilik, "Inventori Laboratorium | P14 - Pengembalian Barang",
                Dialog.ModalityType.DOCUMENT_MODAL);
        setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                aksiTutup.run();
            }
        });
        susunTampilan();
        hubungkanKomponen();
        pack();
        setMinimumSize(new Dimension(900, 640));
        setLocationRelativeTo(pemilik);
    }

    // =====================================================================
    // 1. MENYUSUN KOMPONEN
    // =====================================================================

    private void susunTampilan() {
        JPanel utama = new JPanel(new BorderLayout(10, 10));
        utama.setBorder(new EmptyBorder(16, 16, 16, 16));
        utama.setBackground(new Color(238, 243, 249));
        setContentPane(utama);

        JLabel judul = new JLabel("PENGEMBALIAN BARANG");
        judul.setFont(new Font("SansSerif", Font.BOLD, 22));
        judul.setForeground(new Color(24, 49, 83));
        lblPetugas.setFont(new Font("SansSerif", Font.BOLD, 13));
        JPanel header = new JPanel(new GridLayout(0, 1, 0, 2));
        header.setOpaque(false);
        header.add(judul);
        header.add(lblPetugas);

        JPanel pnlCari = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 2));
        pnlCari.setOpaque(false);
        pnlCari.add(new JLabel("Cari nomor / nama peminjam:"));
        pnlCari.add(txtCari);
        pnlCari.add(btnCari);
        pnlCari.add(btnSemua);

        JPanel atas = new JPanel(new BorderLayout(0, 6));
        atas.setOpaque(false);
        atas.add(header, BorderLayout.NORTH);
        atas.add(pnlCari, BorderLayout.SOUTH);
        utama.add(atas, BorderLayout.NORTH);

        // Panel 1: transaksi yang masih dipinjam
        tabelTransaksi.setRowHeight(24);
        tabelTransaksi.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelTransaksi.getTableHeader().setReorderingAllowed(false);
        int[] lebarKolom = {170, 90, 160, 150, 50, 50, 150};
        for (int i = 0; i < lebarKolom.length; i++) {
            tabelTransaksi.getColumnModel().getColumn(i).setPreferredWidth(lebarKolom[i]);
        }
        JScrollPane scrollTransaksi = new JScrollPane(tabelTransaksi);
        scrollTransaksi.setPreferredSize(new Dimension(860, 200));
        JPanel pnlTransaksi = new JPanel(new BorderLayout(0, 4));
        pnlTransaksi.setBorder(BorderFactory.createTitledBorder(
                "1. Transaksi yang Masih Dipinjam (paling lama di atas) - klik satu baris"));
        pnlTransaksi.add(scrollTransaksi, BorderLayout.CENTER);

        // Panel 2: barang di dalam transaksi terpilih
        tabelDetail.setRowHeight(24);
        tabelDetail.getTableHeader().setReorderingAllowed(false);
        JScrollPane scrollDetail = new JScrollPane(tabelDetail);
        scrollDetail.setPreferredSize(new Dimension(860, 130));
        lblTerpilih.setFont(new Font("SansSerif", Font.BOLD, 13));
        JPanel tombol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        tombol.setOpaque(false);
        tombol.add(btnKembalikan);
        tombol.add(btnMuat);
        tombol.add(btnTutup);
        btnKembalikan.setFont(btnKembalikan.getFont().deriveFont(Font.BOLD));
        JPanel barisTombol = new JPanel(new BorderLayout(10, 0));
        barisTombol.setOpaque(false);
        barisTombol.add(lblTerpilih, BorderLayout.CENTER);
        barisTombol.add(tombol, BorderLayout.EAST);
        JPanel pnlDetail = new JPanel(new BorderLayout(0, 4));
        pnlDetail.setBorder(BorderFactory.createTitledBorder(
                "2. Barang yang Akan Dikembalikan"));
        pnlDetail.add(scrollDetail, BorderLayout.CENTER);
        pnlDetail.add(barisTombol, BorderLayout.SOUTH);

        JPanel tengah = new JPanel(new GridLayout(2, 1, 0, 10));
        tengah.setOpaque(false);
        tengah.add(pnlTransaksi);
        tengah.add(pnlDetail);
        utama.add(tengah, BorderLayout.CENTER);
        utama.add(lblStatus, BorderLayout.SOUTH);
    }

    /** Setiap tombol hanya menjalankan aksi yang dipasang Controller. */
    private void hubungkanKomponen() {
        btnCari.addActionListener(e -> aksiCari.run());
        txtCari.addActionListener(e -> aksiCari.run());
        btnSemua.addActionListener(e -> aksiTampilkanSemua.run());
        btnKembalikan.addActionListener(e -> aksiKembalikan.run());
        btnMuat.addActionListener(e -> aksiMuatUlang.run());
        btnTutup.addActionListener(e -> aksiTutup.run());
        tabelTransaksi.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                aksiPilihTransaksi.run();
            }
        });
    }

    // =====================================================================
    // 2. MEMASANG AKSI (dipanggil oleh Controller)
    // =====================================================================

    public void onCari(Runnable aksi) {
        aksiCari = Objects.requireNonNull(aksi);
    }

    public void onTampilkanSemua(Runnable aksi) {
        aksiTampilkanSemua = Objects.requireNonNull(aksi);
    }

    public void onPilihTransaksi(Runnable aksi) {
        aksiPilihTransaksi = Objects.requireNonNull(aksi);
    }

    public void onKembalikan(Runnable aksi) {
        aksiKembalikan = Objects.requireNonNull(aksi);
    }

    public void onMuatUlang(Runnable aksi) {
        aksiMuatUlang = Objects.requireNonNull(aksi);
    }

    public void onTutup(Runnable aksi) {
        aksiTutup = Objects.requireNonNull(aksi);
    }

    // =====================================================================
    // 3. MEMBERIKAN ISIAN KEPADA CONTROLLER
    // =====================================================================

    public String getKataKunci() {
        return txtCari.getText();
    }

    /** Nomor baris DATA yang dipilih pada tabel transaksi, atau -1. */
    public int getBarisTransaksiTerpilih() {
        int barisTampil = tabelTransaksi.getSelectedRow();
        if (barisTampil < 0) {
            return -1;
        }
        return tabelTransaksi.convertRowIndexToModel(barisTampil);
    }

    // =====================================================================
    // 4. MENAMPILKAN DATA DAN PESAN (dipanggil oleh Controller)
    // =====================================================================

    public void tampilkanPetugas(String teks) {
        lblPetugas.setText(teks);
    }

    public void setKataKunci(String teks) {
        txtCari.setText(teks);
    }

    /**
     * Mengisi tabel transaksi. Daftar lamaPinjam berisi teks kolom terakhir
     * yang sudah disusun Controller, urutannya sama dengan daftar transaksi.
     */
    public void isiTransaksi(List<RiwayatPinjam> daftar, List<String> lamaPinjam) {
        modelTransaksi.setRowCount(0);
        for (int i = 0; i < daftar.size(); i++) {
            RiwayatPinjam r = daftar.get(i);
            modelTransaksi.addRow(new Object[]{
                r.getNomor(), r.getTanggal(), r.getPeminjam(), r.getPetugas(),
                r.getJumlahJenis(), r.getTotalUnit(), lamaPinjam.get(i)
            });
        }
    }

    public void isiDetail(List<BarangDipinjam> daftar) {
        modelDetail.setRowCount(0);
        for (BarangDipinjam b : daftar) {
            modelDetail.addRow(new Object[]{b.getKodeBarang(), b.getNamaBarang(), b.getJumlah()});
        }
    }

    public void tampilkanTerpilih(String teks) {
        lblTerpilih.setText(teks);
    }

    /** Mengaktifkan atau menonaktifkan komponen sesuai keputusan Controller. */
    public void aturKomponen(boolean siap, boolean adaPilihan) {
        txtCari.setEnabled(siap);
        btnCari.setEnabled(siap);
        btnSemua.setEnabled(siap);
        tabelTransaksi.setEnabled(siap);
        btnKembalikan.setEnabled(siap && adaPilihan);
        btnMuat.setEnabled(siap);
        btnTutup.setEnabled(siap);
    }

    public void setStatus(String teks) {
        lblStatus.setText(teks);
    }

    public void tampilkanInfo(String pesan) {
        JOptionPane.showMessageDialog(this, pesan);
    }

    public void tampilkanError(String judul, String pesan) {
        JOptionPane.showMessageDialog(this, pesan, judul, JOptionPane.ERROR_MESSAGE);
    }

    /** Mengembalikan true hanya jika pengguna memilih Yes. */
    public boolean konfirmasi(String judul, String pesan) {
        int jawab = JOptionPane.showConfirmDialog(this, pesan, judul,
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
        return jawab == JOptionPane.YES_OPTION;
    }

    public void tutup() {
        dispose();
    }
}