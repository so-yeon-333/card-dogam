package com.team2.carddogam

sealed interface ReviewItem {
    data class Header(val title: String) : ReviewItem
    data class Field(val key: String, val label: String, val value: String?) : ReviewItem
}
