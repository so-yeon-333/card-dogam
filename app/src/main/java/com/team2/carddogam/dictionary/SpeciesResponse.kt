package com.team2.carddogam.dictionary

data class SpeciesResponse(
    val id: Int?,
    val name: String?,
    val names: List<SpeciesName>?
)

data class SpeciesName(
    val name: String?,
    val language: NamedResource?
)

data class NamedResource(
    val name: String?
)
