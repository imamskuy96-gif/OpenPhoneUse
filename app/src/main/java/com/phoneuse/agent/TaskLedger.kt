package com.phoneuse.agent

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.atomic.AtomicLong

/** Status of one ledger step. */
enum class Status {
    /** Not started yet. */
    BELUM,

    /** Currently being worked on. */
    JALAN,

    /** Proven done by evidence in the accessibility tree. */
    TERBUKTI,

    /** Could not be done; see [TaskStep.bukti] for the reason. */
    GAGAL,
}

/** One step in the task ledger: a goal, its status, and the evidence backing it. */
@Serializable
data class TaskStep(
    val id: Long,
    val tujuan: String,
    val status: Status,
    /** Evidence proving [status] is TERBUKTI, or the reason for GAGAL. */
    val bukti: String? = null,
)

/**
 * The persistent record of a run's task: every step the model works through, with its status and the
 * evidence that backs it. The ledger is the app's side of "the model never declares done": a step is
 * [Status.TERBUKTI] only when [tandaiTerbukti] is given real evidence, and [sisa] is what is still owed.
 *
 * Not thread-safe by contract; the [mutex] serialises the mutating functions so the loop and the
 * checker can touch it without racing.
 */
class TaskLedger {
    private val nextId = AtomicLong(0)
    private val mutex = Mutex()
    private val steps = ArrayList<TaskStep>()

    /** Records a new step with status [Status.BELUM]. */
    suspend fun tambah(tujuan: String): Long = mutex.withLock {
        val id = nextId.getAndIncrement()
        steps.add(TaskStep(id, tujuan, Status.BELUM))
        id
    }

    /** Marks the step [id] as [Status.JALAN] (being worked on). */
    suspend fun tandaiJalan(id: Long) = setStatus(id, Status.JALAN, null)

    /**
     * Marks the step [id] as proven, with [bukti]: the evidence found in the accessibility tree
     * (a sent sticker visible in the chat, a completed transfer row, ...). Throws [NoSuchElementException]
     * when [id] is not a recorded step.
     */
    suspend fun tandaiTerbukti(id: Long, bukti: String) =
        setStatus(id, Status.TERBUKTI, bukti)

    /** Marks the step [id] as failed, recording [alasan] as the reason. */
    suspend fun tandaiGagal(id: Long, alasan: String) =
        setStatus(id, Status.GAGAL, alasan)

    /** The steps not yet proven: still [Status.BELUM], [Status.JALAN] or [Status.GAGAL]. */
    suspend fun sisa(): List<TaskStep> = mutex.withLock {
        steps.filter { it.status != Status.TERBUKTI }
    }

    /** All recorded steps, in insertion order. */
    suspend fun semua(): List<TaskStep> = mutex.withLock { steps.toList() }

    /** The recorded step with [id], or null. */
    suspend fun langkah(id: Long): TaskStep? = mutex.withLock { steps.find { it.id == id } }

    private suspend fun setStatus(id: Long, status: Status, bukti: String?) = mutex.withLock {
        val i = steps.indexOfFirst { it.id == id }
        require(i >= 0) { "no such step: $id" }
        steps[i] = steps[i].copy(status = status, bukti = bukti)
    }

    companion object {
        private val JSON = Json { ignoreUnknownKeys = true }

        /** Serialises [steps] for persistence across process death. */
        fun toJson(steps: List<TaskStep>): String = JSON.encodeToString(steps)

        /** Reads back what [toJson] wrote; unknown steps (an older ledger) are skipped. */
        fun fromJson(json: String): List<TaskStep> =
            JSON.decodeFromString(kotlinx.serialization.builtins.ListSerializer(TaskStep.serializer()), json)
    }
}