package com.team2.carddogam

import android.graphics.Bitmap
import android.util.Log
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.korean.KoreanTextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

data class OcrBlock(val textKo: String, val textEn: String?)

object OcrFallback {
    private const val TAG = "OcrFallback"

    suspend fun prepareTranslator(): Boolean {
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.KOREAN)
            .setTargetLanguage(TranslateLanguage.ENGLISH)
            .build()
        val translator = Translation.getClient(options)
        try {
            val conditions = DownloadConditions.Builder().build()
            translator.downloadModelIfNeeded(conditions).await()
            return true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to download/prepare ML Kit translator model", e)
            return false
        } finally {
            translator.close()
        }
    }

    suspend fun readKoreanBlocks(bitmap: Bitmap): List<String> {
        val recognizer = TextRecognition.getClient(KoreanTextRecognizerOptions.Builder().build())
        return try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = recognizer.process(image).await()
            result.textBlocks.map { it.text.trim() }.filter { it.isNotBlank() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read Korean text blocks with ML Kit", e)
            emptyList()
        } finally {
            recognizer.close()
        }
    }

    suspend fun translateBlocks(blocksKo: List<String>): List<OcrBlock> {
        if (!prepareTranslator()) {
            return blocksKo.map { OcrBlock(it, null) }
        }

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.KOREAN)
            .setTargetLanguage(TranslateLanguage.ENGLISH)
            .build()
        val translator = Translation.getClient(options)
        try {
            val translatedList = mutableListOf<OcrBlock>()
            for (textKo in blocksKo) {
                val textEn = try {
                    translator.translate(textKo).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to translate block: '$textKo'", e)
                    null
                }
                translatedList.add(OcrBlock(textKo, textEn))
            }
            return translatedList
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed during translation process", e)
            return blocksKo.map { OcrBlock(it, null) }
        } finally {
            translator.close()
        }
    }
}
