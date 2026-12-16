package emy.partners.lawapp.data.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserSessionEpoch(
    val userId: Long?,
    val generation: Long,
)

/**
 * Central owner of the active account identity.
 *
 * Disk keys, in-flight API writes and Compose reload keys all go through this
 * so a second login on the same device never reuses the previous account's
 * caches or UI state.
 */
object UserDataScope {
    private val _epoch = MutableStateFlow(UserSessionEpoch(userId = null, generation = 0L))
    val epoch: StateFlow<UserSessionEpoch> = _epoch.asStateFlow()

    fun snapshot(): UserSessionEpoch = _epoch.value

    fun currentUserId(): Long? = _epoch.value.userId

    fun isCurrent(epoch: UserSessionEpoch): Boolean {
        val current = _epoch.value
        return current.generation == epoch.generation && current.userId == epoch.userId
    }

    fun diskKey(prefix: String, userId: Long? = currentUserId()): String? {
        if (userId == null) return null
        return "${prefix}_u$userId"
    }

    /** Returns true when the active account actually changed. */
    fun bind(nextUserId: Long?): Boolean {
        while (true) {
            val current = _epoch.value
            if (current.userId == nextUserId) return false
            val next = UserSessionEpoch(nextUserId, current.generation + 1L)
            if (_epoch.compareAndSet(current, next)) return true
        }
    }

    internal fun resetForTests() {
        _epoch.value = UserSessionEpoch(userId = null, generation = 0L)
    }
}
