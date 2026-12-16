package emy.partners.lawapp.data.remote

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.coroutines.cancellation.CancellationException

object AppFailureReporter {
    private val messageState = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = messageState

    fun report(throwable: Throwable) {
        if (throwable is CancellationException) throw throwable
        messageState.value = throwable.toUserMessage()
    }

    fun consume() {
        messageState.value = null
    }
}
