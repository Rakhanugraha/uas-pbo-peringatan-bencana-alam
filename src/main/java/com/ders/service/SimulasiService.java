package com.ders.service;

import com.ders.exception.AutentikasiGagalException;
import com.ders.exception.DersException;
import com.ders.model.JenisBencana;
import com.ders.model.Kejadian;
import com.ders.model.LaporanKejadian;
import com.ders.model.Pengguna;
import com.ders.model.Peran;
import com.ders.util.WaktuProvider;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

/** Membuat kejadian demonstrasi melalui alur layanan laporan normal. */
public class SimulasiService {
    private final LaporanService laporanService;
    private final KejadianService kejadianService;
    private final WaktuProvider waktu;
    private final Random random;
    public SimulasiService(LaporanService laporanService,KejadianService kejadianService,WaktuProvider waktu) {
        this(laporanService,kejadianService,waktu,new Random());
    }
    public SimulasiService(LaporanService laporanService,KejadianService kejadianService,WaktuProvider waktu,Random random) {
        this.laporanService=laporanService; this.kejadianService=kejadianService; this.waktu=waktu; this.random=random;
    }
    public List<LaporanKejadian> buatContoh(int count,Pengguna actor) throws DersException {
        if(actor==null || !actor.isAktif() || !(actor.getPeran()==Peran.OPERATOR || actor.getPeran()==Peran.KOORDINATOR))
            throw new AutentikasiGagalException("Simulasi hanya tersedia untuk Operator dan Koordinator.");
        if(count<1 || count>10) throw new com.ders.exception.DataTidakValidException("Jumlah simulasi harus 1 sampai 10.");
        List<JenisBencana> kinds=laporanService.jenisBencana();
        Pengguna verifier=actor.getPeran()==Peran.OPERATOR?actor:laporanService.operatorAktif();
        if(verifier==null) throw new AutentikasiGagalException("Tidak ada Operator aktif untuk memverifikasi simulasi.");
        List<LaporanKejadian> created=new java.util.ArrayList<>();
        int[] victims={0,2,4,8,12};
        for(int i=0;i<count;i++) {
            LocalDateTime now=waktu.sekarang();
            int kind=kinds.get(random.nextInt(kinds.size())).getIdJenis();
            int victimsCount=victims[i%victims.length];
            LaporanKejadian report=laporanService.buatLaporan(kind,"Pelapor Simulasi","0812-0000-0000",
                "Lokasi Simulasi "+(i+1),null,null,"Kejadian simulasi untuk demonstrasi sistem.",victimsCount,now.minusMinutes(5+random.nextInt(90)));
            created.add(report);
            if(i%3!=0) {
                Kejadian createdIncident=laporanService.cari(report.getKodeLaporan()).stream().findFirst().orElse(null);
                if(createdIncident!=null) kejadianService.verifikasi(createdIncident.getIdKejadian(),1+random.nextInt(5),i%2==0,verifier);
            }
        }
        return created;
    }
}
