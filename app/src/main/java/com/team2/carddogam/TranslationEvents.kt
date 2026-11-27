package com.team2.carddogam

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

// The result itself stays in Room; only the id is sent.
object TranslationEvents {
    private val _completed = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val completed: SharedFlow<String> = _completed // pendingId of a pending scan that Gemini finished

    fun done(pendingId: String) {
        _completed.tryEmit(pendingId)
    }
}
