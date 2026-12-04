package com.ders.util;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicLong;

/** Sumber waktu yang dapat dimajukan untuk demonstrasi kejadian terlambat. */
public class WaktuProvider {
    private final AtomicLong offsetSeconds = new AtomicLong();
    public LocalDateTime sekarang() { return LocalDateTime.now().plusSeconds(offsetSeconds.get()); }
    public void majukanMenit(long menit) { offsetSeconds.addAndGet(Math.multiplyExact(menit, 60)); }
}
