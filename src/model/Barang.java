package model;

import java.util.Objects;

public class Barang {

    private final String kode;
    private final String nama;
    private final int idKategori;
    private final String namaKategori;
    private final int jumlahTersedia;
    private final String keterangan;

    public Barang(String kode, String nama, int idKategori, String namaKategori,
            int jumlahTersedia, String keterangan) {
        this.kode = kode;
        this.nama = nama;
        this.idKategori = idKategori;
        this.namaKategori = namaKategori;
        this.jumlahTersedia = jumlahTersedia;
        this.keterangan = keterangan;
    }

  public static Barang baru(String kode, String namaInput, Kategori kategoriTerpilih,
            int jumlah, String keteranganInput) {
        String kodeBersih = kode == null ? "" : kode.trim();
        String namaBersih = namaInput == null ? "" : namaInput.trim();
        String ketBersih = keteranganInput == null ? "" : keteranganInput.trim();

        if (kodeBersih.isEmpty()) {
            throw new IllegalArgumentException("Kode barang wajib diisi.");
        }
        if (namaBersih.isEmpty()) {
            throw new IllegalArgumentException("Nama barang wajib diisi.");
        }
        if (kategoriTerpilih == null) {
            throw new IllegalArgumentException("Kategori wajib dipilih.");
        }
        if (jumlah < 0) {
            throw new IllegalArgumentException("Jumlah tersedia tidak boleh negatif.");
        }
        if (kodeBersih.length() > 20 || namaBersih.length() > 100 || ketBersih.length() > 255) {
            throw new IllegalArgumentException(
                    "Batas karakter: kode 20, nama 100, keterangan 255.");
        }

        return new Barang(
                kodeBersih,
                namaBersih,
                kategoriTerpilih.getId(),
                kategoriTerpilih.getNama(),
                jumlah,
                ketBersih
        );
    }

    public String getKode() {
        return kode;
    }

    public String getNama() {
        return nama;
    }

    public int getIdKategori() {
        return idKategori;
    }

    public String getNamaKategori() {
        return namaKategori;
    }

    public int getJumlahTersedia() {
        return jumlahTersedia;
    }

    public String getKeterangan() {
        return keterangan;
    }
}