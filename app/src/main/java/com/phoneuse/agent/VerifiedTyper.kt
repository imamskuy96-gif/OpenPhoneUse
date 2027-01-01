package com.phoneuse.agent

import kotlinx.coroutines.delay

/**
 * What one verified-typing attempt returned. Pure logic: no Android, no service, no [ToolResult].
 * The caller maps a [VerifiedTyperResult] onto its own output schema (an existing [ToolResult] field
 * in the executor).
 */
sealed interface VerifiedTyperResult {
    /** The text proved up on screen through [method]; [bukti] is the exact screen line that matched. */
    data class Berhasil(val method: String, val bukti: String) : VerifiedTyperResult

    /** Both methods failed; [alasan] is what the last check reported. */
    data class Gagal(val alasan: String) : VerifiedTyperResult
}

/** The typing methods a verified typing chain may try, in order. */
enum class MetodeKetik { SET_TEXT, PASTE }

/**
 * Orchestrates typing as a verified chain, in pure logic — no Android, no service, no [ToolResult]:
 * a text is only accepted when [readScreen] shows it, checked by [Checker].cek, never by trusting an
 * action's return value.
 *
 * The chain: each method is attempted once ([attempt] performs the write and returns whether it was
 * dispatched), then the screen is polled with [readScreen] every [pollIntervalMs] up to [maxPollMs].
 * When a method's attempt does not prove the text, the next method runs; when every method fails,
 * the result is [VerifiedTyperResult.Gagal] with a structured reason naming all tried methods.
 */
class VerifiedTyper(
    private val pollIntervalMs: Long = 50L,
    private val maxPollMs: Long = 300L,
) {
    /**
     * Verifies that typing [text] proved up: attempts the methods in [methods] order, polling
     * [readScreen] after each attempt. When an attempt reports dispatch but the text never appears,
     * it falls through to the next method; the final failure names every method tried.
     */
    suspend fun ketikVerified(
        methods: List<MetodeKetik>,
        text: String,
        attempt: suspend (MetodeKetik) -> Boolean,
        readScreen: suspend () -> List<String>,
    ): VerifiedTyperResult {
        val harapan = Harapan(teksWajib = listOf(text))
        val dicoba = mutableListOf<MetodeKetik>()
        var alasan = "belum ada metode yang dicoba"
        for (metode in methods) {
            dicoba.add(metode)
            if (!attempt(metode)) {
                alasan = "metode ${nama(metode)} gagal dikirim"
                continue
            }
            val bukti = tungguTerbukti(metode, text, harapan, readScreen)
            if (bukti != null) return VerifiedTyperResult.Berhasil(nama(metode), bukti)
            alasan = "teks tidak terbukti muncul setelah ${nama(metode)}"
        }
        return VerifiedTyperResult.Gagal(
            "TYPE_FAILED methods=${dicoba.joinToString(",") { nama(it) }} $alasan",
        )
    }

    /** Polls [readScreen] until [Checker].cek proves [text] on screen, or [maxPollMs] runs out. */
    private suspend fun tungguTerbukti(
        metode: MetodeKetik,
        text: String,
        harapan: Harapan,
        readScreen: suspend () -> List<String>,
    ): String? {
        val deadline = maxPollMs
        var elapsed = 0L
        while (elapsed <= deadline) {
            when (val hasil = Checker.cek(readScreen(), harapan)) {
                is HasilCek.Terbukti -> return hasil.bukti
                is HasilCek.Belum -> { /* keep polling until the budget runs out */ }
            }
            if (elapsed >= deadline) break
            delay(pollIntervalMs)
            elapsed += pollIntervalMs
        }
        return null
    }

    private fun nama(m: MetodeKetik): String = when (m) {
        MetodeKetik.SET_TEXT -> "set_text"
        MetodeKetik.PASTE -> "paste"
    }
}