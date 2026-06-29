package com.learning.coroutines.support.dogapi

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class BreedListResponse(
    val data: List<BreedResourceJson>,
)

@Serializable
internal data class BreedSingleResponse(
    val data: BreedResourceJson,
)

@Serializable
internal data class BreedResourceJson(
    val id: String,
    val type: String,
    val attributes: BreedAttributesJson,
)

@Serializable
internal data class BreedAttributesJson(
    val name: String,
    val description: String,
    val hypoallergenic: Boolean,
    @SerialName("male_weight") val maleWeight: WeightRangeJson? = null,
)

@Serializable
internal data class WeightRangeJson(
    val max: Int,
    val min: Int,
)

internal fun BreedResourceJson.toDogBreed(): DogBreed = DogBreed(
    id = id,
    name = attributes.name,
    description = attributes.description,
    hypoallergenic = attributes.hypoallergenic,
    maleWeightMaxKg = attributes.maleWeight?.max ?: 0,
)
