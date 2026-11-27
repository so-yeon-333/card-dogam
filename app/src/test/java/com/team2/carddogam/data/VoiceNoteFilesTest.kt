package com.team2.carddogam.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.io.File

class VoiceNoteFilesTest {

    private val filesDir = File("/data/app/files")

    @Test
    fun noteFile_isInVoiceFolder_namedAfterTheCard() {
        assertEquals(File("/data/app/files/voice/card1.m4a"), VoiceNoteFiles.noteFile(filesDir, "card1"))
    }

    @Test
    fun tempFile_isNextToTheNote_butNotTheSameFile() {
        val note = VoiceNoteFiles.noteFile(filesDir, "card1")
        val temp = VoiceNoteFiles.tempFile(filesDir, "card1")
        assertEquals(note.parentFile, temp.parentFile)
        assertNotEquals(note, temp)
    }

    @Test
    fun differentCards_getDifferentFiles() {
        assertNotEquals(VoiceNoteFiles.noteFile(filesDir, "a"), VoiceNoteFiles.noteFile(filesDir, "b"))
    }
}
