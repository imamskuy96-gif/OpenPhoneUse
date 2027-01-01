package com.phoneuse.agent

import org.junit.Test
import org.junit.Assert.*

class VerifiedTyperTest {
    
    @Test
    fun `cek text muncul = sukses`() {
        val teksLayar = listOf("Halo", "Dunia")
        val harapan = Harapan(teksWajib = listOf("Halo"))
        val hasil = Checker.cek(teksLayar, harapan)
        
        assertTrue(hasil is HasilCek.Terbukti)
        assertEquals("Halo", (hasil as HasilCek.Terbukti).bukti)
    }
    
    @Test
    fun `cek text tidak muncul = lanjut fallback`() {
        val teksLayar = listOf("Halo", "Dunia")
        val harapan = Harapan(teksWajib = listOf("Halo123"))
        val hasil = Checker.cek(teksLayar, harapan)
        
        assertTrue(hasil is HasilCek.Belum)
        assertEquals("teks wajib tidak ketemu di layar: \"Halo123\"", (hasil as HasilCek.Belum).alasan)
    }
    
    @Test
    fun `cek teks terlarang = error`() {
        val teksLayar = listOf("Halo", "Dilarang")
        val harapan = Harapan(teksWajib = listOf("Halo"), teksDilarang = listOf("Dilarang"))
        val hasil = Checker.cek(teksLayar, harapan)
        
        assertTrue(hasil is HasilCek.Belum)
        assertTrue((hasil as HasilCek.Belum).alasan.contains("teks terlarang muncul di layar"))
    }
    
    @Test
    fun `cek text muncul dan tidak ada yang terlarang = terbukti`() {
        val teksLayar = listOf("Halo", "Dunia")
        val harapan = Harapan(teksWajib = listOf("Halo"), teksDilarang = listOf("Dilarang"))
        val hasil = Checker.cek(teksLayar, harapan)
        
        assertTrue(hasil is HasilCek.Terbukti)
        assertEquals("Halo", (hasil as HasilCek.Terbukti).bukti)
    }
    
    @Test
    fun `cek text kosong = belum`() {
        val teksLayar = listOf("Halo", "Dunia")
        val harapan = Harapan(teksWajib = listOf(""))
        val hasil = Checker.cek(teksLayar, harapan)
        
        assertTrue(hasil is HasilCek.Belum)
    }
    
    @Test
    fun `cek teks dilarang kosong = terbukti`() {
        val teksLayar = listOf("Halo", "Dunia")
        val harapan = Harapan(teksWajib = listOf("Halo"), teksDilarang = listOf(""))
        val hasil = Checker.cek(teksLayar, harapan)
        
        assertTrue(hasil is HasilCek.Terbukti)
        assertEquals("Halo", (hasil as HasilCek.Terbukti).bukti)
    }
}
