package com.ders.ui;

import com.ders.service.*;
import com.ders.util.WaktuProvider;

/** Dependency container sederhana untuk layar Swing. */
public class AppContext {
    private final AuthService auth;
    private final LaporanService laporan;
    private final KejadianService kejadian;
    private final PenangananService penanganan;
    private final PengungsianService pengungsian;
    private final MasterDataService master;
    private final RekapService rekap;
    private final NotifikasiService notifikasi;
    private final SimulasiService simulasi;
    private final WaktuProvider waktu;
    public AppContext(AuthService auth,LaporanService laporan,KejadianService kejadian,PenangananService penanganan,
                      PengungsianService pengungsian,MasterDataService master,RekapService rekap,
                      NotifikasiService notifikasi,SimulasiService simulasi,WaktuProvider waktu) {
        this.auth=auth; this.laporan=laporan; this.kejadian=kejadian; this.penanganan=penanganan;
        this.pengungsian=pengungsian; this.master=master; this.rekap=rekap; this.notifikasi=notifikasi;
        this.simulasi=simulasi; this.waktu=waktu;
    }
    public AuthService auth() { return auth; }
    public LaporanService laporan() { return laporan; }
    public KejadianService kejadian() { return kejadian; }
    public PenangananService penanganan() { return penanganan; }
    public PengungsianService pengungsian() { return pengungsian; }
    public MasterDataService master() { return master; }
    public ProfilService profil() { return auth.profil(); }
    public RekapService rekap() { return rekap; }
    public NotifikasiService notifikasi() { return notifikasi; }
    public SimulasiService simulasi() { return simulasi; }
    public WaktuProvider waktu() { return waktu; }
}
