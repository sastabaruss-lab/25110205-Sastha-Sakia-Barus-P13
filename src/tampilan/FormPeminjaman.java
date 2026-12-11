package tampilan;

import model.Barang;
import model.DetailPinjam;
import model.RiwayatPinjam;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

/**
 * VIEW: jendela pencatatan peminjaman barang (Praktikum 13).
 *
 * Sama seperti FormBarang, View ini hanya:
 * 1. menyusun komponen,
 * 2. memberikan isian kepada Controller (method get...),
 * 3. menampilkan data dan pesan yang diminta Controller.
 * View TIDAK berisi SQL dan TIDAK memanggil DAO.
 */
public class FormPeminjaman extends JDialog {

    private static final long serialVersionUID = 1L;
    private static final Runnable TANPA_AKSI = () -> { };

    // ---------- Komponen identitas ----------
    private final JLabel lblPetugas = new JLabel(" ");
    private final JLabel lblTanggal = new JLabel(" ");
    private final JLabel lblNomor = new JLabel("Dibuat otomatis saat disimpan");

    // ---------- Komponen isian ----------
    private final JTextField txtPeminjam = new JTextField(24);
    private final JComboBox<Barang> cmbBarang = new JComboBox<Barang>();
    private final JTextField txtJumlah = new JTextField("1", 6);
    private final JButton btnTambahBaris = new JButton("Tambah ke Daftar");
    private final JButton btnHapusBaris = new JButton("Hapus Baris");
    private final JButton btnKosongkan = new JButton("Kosongkan Daftar");
    private final JButton btnSimpan = new JButton("Simpan Peminjaman");
    private final JButton btnMuat = new JButton("Muat Ulang Stok");
    private final JButton btnTutup = new JButton("Tutup");
    private final JLabel lblStatus = new JLabel("Menyiapkan form peminjaman...");

    // ---------- Tabel daftar barang yang akan dipinjam ----------
    private final DefaultTableModel modelDaftar = new DefaultTableModel(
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
    private final JTable tabelDaftar = new JTable(modelDaftar);

    // ---------- Tabel riwayat transaksi ----------
    private final DefaultTableModel modelRiwayat = new DefaultTableModel(
            new Object[]{"Nomor", "Tanggal", "Peminjam", "Petugas", "Jenis", "Unit", "Status"}, 0) {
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
    private final JTable tabelRiwayat = new JTable(modelRiwayat);

    // ---------- Aksi yang dipasang oleh Controller ----------
    private transient Runnable aksiTambahBaris = TANPA_AKSI;
    private transient Runnable aksiHapusBaris = TANPA_AKSI;
    private transient Runnable aksiKosongkan = TANPA_AKSI;
    private transient Runnable aksiSimpan = TANPA_AKSI;
    private transient Runnable aksiMuatUlang = TANPA_AKSI;
    private transient Runnable aksiTutup = TANPA_AKSI;

    public FormPeminjaman(Window pemilik) {
        super(pemilik, "Inventori Laboratorium | P13 - Peminjaman Barang",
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
        setMinimumSize(new Dimension(880, 700));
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

        JLabel judul = new JLabel("PEMINJAMAN BARANG");
        judul.setFont(new Font("SansSerif", Font.BOLD, 22));
        judul.setForeground(new Color(24, 49, 83));
        lblPetugas.setFont(new Font("SansSerif", Font.BOLD, 13));
        JPanel header = new JPanel(new GridLayout(0, 1, 0, 2));
        header.setOpaque(false);
        header.add(judul);
        header.add(lblPetugas);
        utama.add(header, BorderLayout.NORTH);

        // Panel 1: data transaksi
        JPanel pnlData = new JPanel(new GridBagLayout());
        pnlData.setBorder(BorderFactory.createTitledBorder("1. Data Transaksi"));
        tambahBaris(pnlData, 0, "Nomor transaksi", lblNomor);
        tambahBaris(pnlData, 1, "Tanggal pinjam", lblTanggal);
        tambahBaris(pnlData, 2, "Nama peminjam", txtPeminjam);

        // Panel 2: memilih barang
        JPanel pnlPilih = new JPanel(new GridBagLayout());
        pnlPilih.setBorder(BorderFactory.createTitledBorder("2. Pilih Barang"));
        tambahBaris(pnlPilih, 0, "Barang", cmbBarang);
        JPanel pnlJumlah = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pnlJumlah.add(txtJumlah);
        pnlJumlah.add(new JLabel("  "));
        pnlJumlah.add(btnTambahBaris);
        tambahBaris(pnlPilih, 1, "Jumlah", pnlJumlah);
        cmbBarang.setRenderer(new DefaultListCellRenderer() {
            private static final long serialVersionUID = 1L;

            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Barang) {
                    Barang b = (Barang) value;
                    setText(b.getKode() + " - " + b.getNama()
                            + " (stok " + b.getJumlahTersedia() + ")");
                }
                return this;
            }
        });

        JPanel atas = new JPanel(new GridLayout(1, 2, 10, 0));
        atas.setOpaque(false);
        atas.add(pnlData);
        atas.add(pnlPilih);

        // Panel 3: daftar barang yang akan dipinjam
        tabelDaftar.setRowHeight(24);
        tabelDaftar.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelDaftar.getTableHeader().setReorderingAllowed(false);
        JScrollPane scrollDaftar = new JScrollPane(tabelDaftar);
        scrollDaftar.setPreferredSize(new Dimension(840, 130));
        JPanel tombolDaftar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        tombolDaftar.add(btnHapusBaris);
        tombolDaftar.add(btnKosongkan);
        tombolDaftar.add(btnSimpan);
        btnSimpan.setFont(btnSimpan.getFont().deriveFont(Font.BOLD));
        JPanel pnlDaftar = new JPanel(new BorderLayout(0, 4));
        pnlDaftar.setBorder(BorderFactory.createTitledBorder("3. Daftar Barang Dipinjam"));
        pnlDaftar.add(scrollDaftar, BorderLayout.CENTER);
        pnlDaftar.add(tombolDaftar, BorderLayout.SOUTH);

        // Panel riwayat
        tabelRiwayat.setRowHeight(24);
        tabelRiwayat.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tabelRiwayat.getTableHeader().setReorderingAllowed(false);
        int[] lebarKolom = {170, 90, 160, 150, 50, 50, 100};
        for (int i = 0; i < lebarKolom.length; i++) {
            tabelRiwayat.getColumnModel().getColumn(i).setPreferredWidth(lebarKolom[i]);
        }
        JScrollPane scrollRiwayat = new JScrollPane(tabelRiwayat);
        scrollRiwayat.setPreferredSize(new Dimension(840, 150));
        JPanel tombolRiwayat = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        tombolRiwayat.add(btnMuat);
        tombolRiwayat.add(btnTutup);
        JPanel pnlRiwayat = new JPanel(new BorderLayout(0, 4));
        pnlRiwayat.setBorder(BorderFactory.createTitledBorder(
                "Riwayat Peminjaman Terbaru (paling baru di atas)"));
        pnlRiwayat.add(scrollRiwayat, BorderLayout.CENTER);
        pnlRiwayat.add(tombolRiwayat, BorderLayout.SOUTH);

        JPanel bawah = new JPanel(new GridLayout(2, 1, 0, 10));
        bawah.setOpaque(false);
        bawah.add(pnlDaftar);
        bawah.add(pnlRiwayat);

        JPanel tengah = new JPanel(new BorderLayout(0, 10));
        tengah.setOpaque(false);
        tengah.add(atas, BorderLayout.NORTH);
        tengah.add(bawah, BorderLayout.CENTER);
        utama.add(tengah, BorderLayout.CENTER);
        utama.add(lblStatus, BorderLayout.SOUTH);
    }

    private void tambahBaris(JPanel panel, int baris, String teks, JComponent isi) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = baris;
        g.insets = new Insets(5, 8, 5, 8);
        g.anchor = GridBagConstraints.WEST;
        g.gridx = 0;
        panel.add(new JLabel(teks), g);
        g.gridx = 1;
        g.weightx = 1.0;
        g.fill = GridBagConstraints.HORIZONTAL;
        panel.add(isi, g);
    }

    /** Setiap tombol hanya menjalankan aksi yang dipasang Controller. */
    private void hubungkanKomponen() {
        btnTambahBaris.addActionListener(e -> aksiTambahBaris.run());
        txtJumlah.addActionListener(e -> aksiTambahBaris.run());
        btnHapusBaris.addActionListener(e -> aksiHapusBaris.run());
        btnKosongkan.addActionListener(e -> aksiKosongkan.run());
        btnSimpan.addActionListener(e -> aksiSimpan.run());
        btnMuat.addActionListener(e -> aksiMuatUlang.run());
        btnTutup.addActionListener(e -> aksiTutup.run());
    }

    // =====================================================================
    // 2. MEMASANG AKSI (dipanggil oleh Controller)
    // =====================================================================

    public void onTambahBaris(Runnable aksi) {
        aksiTambahBaris = Objects.requireNonNull(aksi);
    }

    public void onHapusBaris(Runnable aksi) {
        aksiHapusBaris = Objects.requireNonNull(aksi);
    }

    public void onKosongkan(Runnable aksi) {
        aksiKosongkan = Objects.requireNonNull(aksi);
    }

    public void onSimpan(Runnable aksi) {
        aksiSimpan = Objects.requireNonNull(aksi);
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

    public String getNamaPeminjam() {
        return txtPeminjam.getText();
    }

    public Barang getBarangTerpilih() {
        return (Barang) cmbBarang.getSelectedItem();
    }

    public String getJumlahInput() {
        return txtJumlah.getText();
    }

    /** Nomor baris DATA yang dipilih pada Daftar Barang Dipinjam, atau -1. */
    public int getBarisDaftarTerpilih() {
        int barisTampil = tabelDaftar.getSelectedRow();
        if (barisTampil < 0) {
            return -1;
        }
        return tabelDaftar.convertRowIndexToModel(barisTampil);
    }

    // =====================================================================
    // 4. MENAMPILKAN DATA DAN PESAN (dipanggil oleh Controller)
    // =====================================================================

    public void tampilkanPetugas(String teks) {
        lblPetugas.setText(teks);
    }

    public void tampilkanTanggal(String teks) {
        lblTanggal.setText(teks);
    }

    /** Mengisi combo barang; pilihan lama dipertahankan jika kodenya masih ada. */
    public void isiBarang(List<Barang> daftar, String kodeDipertahankan) {
        cmbBarang.removeAllItems();
        for (Barang b : daftar) {
            cmbBarang.addItem(b);
        }
        if (kodeDipertahankan != null) {
            for (int i = 0; i < cmbBarang.getItemCount(); i++) {
                if (cmbBarang.getItemAt(i).getKode().equalsIgnoreCase(kodeDipertahankan)) {
                    cmbBarang.setSelectedIndex(i);
                    return;
                }
            }
        }
    }

    public void isiDaftar(List<DetailPinjam> daftar) {
        modelDaftar.setRowCount(0);
        for (DetailPinjam d : daftar) {
            modelDaftar.addRow(new Object[]{d.getKodeBarang(), d.getNamaBarang(), d.getJumlah()});
        }
    }

    public void isiRiwayat(List<RiwayatPinjam> daftar) {
        modelRiwayat.setRowCount(0);
        for (RiwayatPinjam r : daftar) {
            modelRiwayat.addRow(new Object[]{
                r.getNomor(), r.getTanggal(), r.getPeminjam(), r.getPetugas(),
                r.getJumlahJenis(), r.getTotalUnit(), r.getStatus()
            });
        }
    }

    public void kosongkanPeminjam() {
        txtPeminjam.setText("");
    }

    public void setJumlahInput(String teks) {
        txtJumlah.setText(teks);
    }

    public void fokusKePeminjam() {
        txtPeminjam.requestFocusInWindow();
    }

    /** Mengaktifkan atau menonaktifkan komponen sesuai keputusan Controller. */
    public void aturKomponen(boolean siap, boolean adaBarang, boolean adaDaftar) {
        txtPeminjam.setEnabled(siap);
        cmbBarang.setEnabled(siap && adaBarang);
        txtJumlah.setEnabled(siap && adaBarang);
        btnTambahBaris.setEnabled(siap && adaBarang);
        btnHapusBaris.setEnabled(siap && adaDaftar);
        btnKosongkan.setEnabled(siap && adaDaftar);
        btnSimpan.setEnabled(siap && adaDaftar);
        btnMuat.setEnabled(siap);
        btnTutup.setEnabled(siap);
        tabelDaftar.setEnabled(siap);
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