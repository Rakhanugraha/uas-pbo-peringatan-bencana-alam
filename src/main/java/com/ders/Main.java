package com.ders;

import com.ders.exception.DersException;
import com.ders.repository.JdbcDersRepository;
import com.ders.service.*;
import com.ders.ui.AppContext;
import com.ders.ui.LoginFrame;
import com.ders.util.Database;
import com.ders.util.WaktuProvider;

import javax.swing.*;
import java.awt.*;

/** Entry point aplikasi desktop Disaster Emergency Response System. */
public final class Main {
    private Main() { }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(()->start());
    }
    private static void start() {
        try {
            if(!GraphicsEnvironment.isHeadless()) UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            WaktuProvider waktu=new WaktuProvider();
            Database database=new Database(System.getProperty("ders.db.url","jdbc:sqlite:ders.db"),waktu);
            database.inisialisasi();
            JdbcDersRepository repository=new JdbcDersRepository(database,waktu);
            LaporanService laporan=new LaporanService(repository,waktu);
            KejadianService kejadian=new KejadianService(repository,waktu);
            AppContext app=new AppContext(new AuthService(repository),laporan,kejadian,new PenangananService(repository),
                new PengungsianService(repository),new MasterDataService(repository),new RekapService(repository),
                new NotifikasiService(repository),new SimulasiService(laporan,kejadian,waktu),waktu);
            new LoginFrame(app).setVisible(true);
        } catch(DersException | ClassNotFoundException | InstantiationException | IllegalAccessException
                | UnsupportedLookAndFeelException ex) {
            JOptionPane.showMessageDialog(null,ex.getMessage(),"DERS tidak dapat dijalankan",JOptionPane.ERROR_MESSAGE);
        }
    }
}
