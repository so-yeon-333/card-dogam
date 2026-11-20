package com.team2.carddogam

import androidx.lifecycle.ViewModel

class ReviewViewModel : ViewModel() {
    var cardInfo: CardInfo? = null
    val editedKeys = mutableSetOf<String>()

    fun applyEdit(key: String, newText: String) {
        val current = cardInfo ?: return
        cardInfo = CardInfoEditor.apply(current, key, newText)
        editedKeys.add(key)
    }
}
