package com.phoneuse.agent

/** What a step has to prove: the texts that must appear on screen, and the ones that must not. */
data class Harapan(
    val teksWajib: List<String>,
    val teksDilarang: List<String> = emptyList(),
)

/** The outcome of checking a screen against a [Harapan]. */
sealed interface HasilCek {
    /** Every required text is on screen and nothing forbidden is: [bukti] is the exact screen line that matched. */
    data class Terbukti(val bukti: String) : HasilCek

    /** Not proven yet: [alasan] names the missing required text or the forbidden one that showed up. */
    data class Belum(val alasan: String) : HasilCek
}

/**
 * Checks a screen against a [Harapan] in pure logic — no Android, no model. This is the app's side of
 * "the model never declares done": a step is proven only when [cek] finds real evidence on screen, and
 * [cekLangkah] records it on the [TaskLedger]. The evidence returned is always an exact screen line, never invented.
 */
object Checker {
    private val SPASI = Regex("\\s+")

    /** Lower-cases and collapses runs of whitespace, so a label matches whatever casing or spacing the tree shows. */
    private fun normalisasi(t: String): String = t.lowercase().replace(SPASI, " ").trim()

    /**
     * Checks [teksLayar] against [harapan]. Proven only when every [Harapan.teksWajib] appears among the lines
     * and no [Harapan.teksDilarang] does. The returned evidence is the exact screen line that carried the
     * matched text; on failure the reason names the missing required text or the forbidden one that appeared.
     */
    fun cek(teksLayar: List<String>, harapan: Harapan): HasilCek {
        val layar = teksLayar.map { normalisasi(it) to it }
        val wajib = harapan.teksWajib.map { normalisasi(it) to it }
        val dilarang = harapan.teksDilarang.map { normalisasi(it) to it }

        for ((needle, _) in dilarang) {
            if (needle.isEmpty()) continue
            val match = layar.firstOrNull { (norm, _) -> norm.contains(needle) }
            if (match != null) {
                return HasilCek.Belum("teks terlarang muncul di layar: \"${match.second}\"")
            }
        }
        for ((needle, asli) in wajib) {
            if (needle.isEmpty()) continue
            val match = layar.firstOrNull { (norm, _) -> norm.contains(needle) }
            if (match == null) {
                return HasilCek.Belum("teks wajib tidak ketemu di layar: \"$asli\"")
            }
        }
        // All required texts matched: return the first required text's exact screen line as the evidence.
        val bukti = wajib.firstNotNullOfOrNull { (needle, _) ->
            layar.firstOrNull { (norm, _) -> norm.contains(needle) }?.second
        }
        return HasilCek.Terbukti(bukti ?: "")
    }

    /**
     * Checks [teksLayar] against [harapan] for the ledger step [id]. When proven, the ledger records it as
     * TERBUKTI with the matched evidence; when not, the step's status is left untouched (still BELUM/JALAN).
     * Returns the same [HasilCek] [cek] would.
     */
    suspend fun cekLangkah(ledger: TaskLedger, id: Long, teksLayar: List<String>, harapan: Harapan): HasilCek {
        val hasil = cek(teksLayar, harapan)
        return when (hasil) {
            is HasilCek.Terbukti -> {
                ledger.tandaiTerbukti(id, hasil.bukti)
                hasil
            }
            is HasilCek.Belum -> hasil
        }
    }
}