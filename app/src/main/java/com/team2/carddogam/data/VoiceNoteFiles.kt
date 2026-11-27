package com.team2.carddogam.data

import java.io.File

// Where a card's voice note is kept. It stays on the phone only (not synced), like the card image.
object VoiceNoteFiles {
    private const val DIR = "voice"

    fun noteFile(filesDir: File, cardId: String): File = File(File(filesDir, DIR), "$cardId.m4a")

    // A new recording goes here first, so a failed recording never replaces the saved note.
    fun tempFile(filesDir: File, cardId: String): File = File(File(filesDir, DIR), "$cardId.m4a.part")
}
