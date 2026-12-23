package dao;

import java.sql.SQLException;
import java.util.List;
import model.Barang;

public interface BarangDAO {

    List<Barang> cari(String kataKunci) throws SQLException;

    Barang cariByKode(String kode) throws SQLException;

    int tambah(Barang b) throws SQLException;

    int ubah(Barang b) throws SQLException;

    int hapus(String kode) throws SQLException;
}