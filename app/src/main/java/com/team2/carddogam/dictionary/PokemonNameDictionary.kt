package com.team2.carddogam.dictionary

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

object PokemonNameDictionary {
    private const val TAG = "PokemonNameDictionary"
    private val cache = HashMap<String, DexEntry>()

    suspend fun englishNameForDex(dexNumber: Int): String? {
        if (dexNumber <= 0) return null

        return withContext(Dispatchers.IO) {
            try {
                val response = PokeApiClient.service.getSpecies(dexNumber.toString())
                val names = response.names ?: return@withContext null
                names.firstOrNull { it.language?.name == "en" }?.name
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                if (e.code() == 404) {
                    Log.d(TAG, "Species not found for dex: $dexNumber (404)")
                } else {
                    Log.e(TAG, "HTTP error during species lookup for dex: $dexNumber", e)
                }
                null
            } catch (e: IOException) {
                Log.e(TAG, "Network IO error during species lookup for dex: $dexNumber", e)
                null
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error during species lookup for dex: $dexNumber", e)
                null
            }
        }
    }

    suspend fun lookup(nameEn: String): DexEntry? {
        val slug = PokemonNameNormalizer.toSpeciesSlug(nameEn) ?: return null

        cache[slug]?.let { return it }

        return withContext(Dispatchers.IO) {
            try {
                val response = PokeApiClient.service.getSpecies(slug)
                val id = response.id ?: return@withContext null
                val names = response.names ?: return@withContext null

                val koName = names.firstOrNull { it.language?.name == "ko" }?.name
                val enName = names.firstOrNull { it.language?.name == "en" }?.name ?: slug

                if (koName.isNullOrBlank()) {
                    return@withContext null
                }

                val entry = DexEntry(
                    dexNumber = id,
                    nameKo = koName,
                    nameEn = enName
                )

                // Cache only successful results (do not cache null)
                cache[slug] = entry
                entry
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                if (e.code() == 404) {
                    Log.d(TAG, "Species not found for slug: $slug (404)")
                } else {
                    Log.e(TAG, "HTTP error during species lookup for slug: $slug", e)
                }
                null
            } catch (e: IOException) {
                Log.e(TAG, "Network IO error during species lookup for slug: $slug", e)
                null
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected error during species lookup for slug: $slug", e)
                null
            }
        }
    }
}
