package com.phoneuse.agent

import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*

class CheckerTest {

    @Test
    fun `terbukti walau beda huruf atau spasi`() = runBlocking {
        val teksLayar = listOf("Ini   adalah   Teks PERTAMA", "Konten lainnya")
        val harapan = Harapan(teksWajib = listOf("ini ADALAH teks PERTAMA"))
        val hasil = Checker.cek(teksLayar, harapan)
        assertTrue(hasil is HasilCek.Terbukti)
        if (hasil is HasilCek.Terbukti) {
            assertEquals("Ini   adalah   Teks PERTAMA", hasil.bukti)
        }
    }

    @Test
    fun `belum karena teks wajib hilang`() = runBlocking {
        val teksLayar = listOf("Hanya ada teks yang tidak relevan", "lainnya")
        val harapan = Harapan(teksWajib = listOf("teks yang WAJIB ada"))
        val hasil = Checker.cek(teksLayar, harapan)
        assertTrue(hasil is HasilCek.Belum)
        if (hasil is HasilCek.Belum) {
            assertEquals("teks wajib tidak ketemu di layar: \"teks yang WAJIB ada\"", hasil.alasan)
        }
    }

    @Test
    fun `belum karena teks terlarang muncul`() = runBlocking {
        val teksLayar = listOf("Ini ada teks yang dilarang", "lainnya")
        val harapan = Harapan(
            teksWajib = listOf("ada"),
            teksDilarang = listOf("yang dilarang")
        )
        val hasil = Checker.cek(teksLayar, harapan)
        assertTrue(hasil is HasilCek.Belum)
        if (hasil is HasilCek.Belum) {
            assertTrue(hasil.alasan.contains("teks terlarang muncul di layar"))
        }
    }

    @Test
    fun `cekLangkah terbukti mengubah status jadi TERBUKTI`() = runBlocking {
        val ledger = TaskLedger()
        val id = ledger.tambah("Langkah pertama")
        val teksLayar = listOf("Hasil yang dibuktikan")
        val harapan = Harapan(teksWajib = listOf("hasil yang dibuktikan"))
        
        Checker.cekLangkah(ledger, id, teksLayar, harapan)
        
        val langkah = ledger.langkah(id)
        assertNotNull(langkah)
        assertEquals(Status.TERBUKTI, langkah!!.status)
        assertEquals("Hasil yang dibuktikan", langkah.bukti)
    }

    @Test
    fun `cekLangkah belum tidak mengubah status`() = runBlocking {
        val ledger = TaskLedger()
        val id = ledger.tambah("Langkah yang belum terbukti")
        val teksLayar = listOf("Hanya teks acak")
        val harapan = Harapan(teksWajib = listOf("teks yang jelas harus ada"))
        
        Checker.cekLangkah(ledger, id, teksLayar, harapan)
        
        val langkah = ledger.langkah(id)
        assertNotNull(langkah)
        assertEquals(Status.BELUM, langkah!!.status)
        assertNull(langkah.bukti)
    }
}