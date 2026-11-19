package com.team2.carddogam.dictionary

import retrofit2.http.GET
import retrofit2.http.Path

interface PokeApiService {
    @GET("pokemon-species/{name}")
    suspend fun getSpecies(@Path("name") name: String): SpeciesResponse
}
