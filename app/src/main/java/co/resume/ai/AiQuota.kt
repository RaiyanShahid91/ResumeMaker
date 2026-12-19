package co.resume.ai

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/** Thrown when the free generations are used up and the user didn't watch the ad. Its message is
 *  meant to be shown as is, like any [AiDisabledException]. */
class AiLimitException(message: String) : AiDisabledException(message)

/**
 * [FREE_PER_DAY] AI requests a day are free; each one after that costs a rewarded ad. Every
 * request goes through [spend], and `AiQuotaHost` answers [pending] by offering the ad.
 */
object AiQuota {
    const val FREE_PER_DAY = 3

    private const val KEY_DAY = "day"
    private const val KEY_USED = "used"

    /** Complete [declined] with null once the ad is earned, or with the message to show if not. */
    class AdRequest {
        val declined = CompletableDeferred<String?>()
    }

    private lateinit var prefs: SharedPreferences
    private val promptLock = Mutex()
    private val _pending = MutableStateFlow<AdRequest?>(null)
    val pending: StateFlow<AdRequest?> = _pending.asStateFlow()

    /** An ad already watched for a request that then failed, so the next one doesn't need another. */
    @Volatile
    private var adCredit = false

    fun init(context: Context) {
        prefs = context.getSharedPreferences("ai_quota", Context.MODE_PRIVATE)
    }

    /** Runs [request] against the free allowance, or after an ad. A failed request costs nothing. */
    suspend fun <T> spend(request: suspend () -> T): T {
        val free = takeFree()
        if (!free) waitForAd()
        var succeeded = false
        try {
            return request().also { succeeded = true }
        } finally {
            if (!succeeded) {
                if (free) giveBackFree() else adCredit = true
            }
        }
    }

    private suspend fun waitForAd() = promptLock.withLock {
        if (adCredit) {
            adCredit = false
            return@withLock
        }
        val ad = AdRequest()
        _pending.value = ad
        try {
            ad.declined.await()?.let { throw AiLimitException(it) }
        } finally {
            _pending.value = null
        }
    }

    private fun usedToday(): Int =
        if (prefs.getString(KEY_DAY, null) == LocalDate.now().toString()) prefs.getInt(KEY_USED, 0) else 0

    private fun save(used: Int) {
        prefs.edit().putString(KEY_DAY, LocalDate.now().toString()).putInt(KEY_USED, used).apply()
    }

    @Synchronized
    private fun takeFree(): Boolean {
        val used = usedToday()
        if (used >= FREE_PER_DAY) return false
        save(used + 1)
        return true
    }

    @Synchronized
    private fun giveBackFree() = save((usedToday() - 1).coerceAtLeast(0))
}
