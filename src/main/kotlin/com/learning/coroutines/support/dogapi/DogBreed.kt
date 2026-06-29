package com.learning.coroutines.support.dogapi

data class DogBreed(
    val id: String,
    val name: String,
    val description: String,
    val hypoallergenic: Boolean,
    val maleWeightMaxKg: Int,
)
