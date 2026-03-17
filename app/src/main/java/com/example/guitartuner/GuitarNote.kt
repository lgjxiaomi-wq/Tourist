package com.example.guitartuner

data class GuitarNote(
    val name: String,
    val frequency: Double
)

object GuitarTuning {
    val standardStrings = listOf(
        GuitarNote("E2 (6弦)", 82.41),
        GuitarNote("A2 (5弦)", 110.00),
        GuitarNote("D3 (4弦)", 146.83),
        GuitarNote("G3 (3弦)", 196.00),
        GuitarNote("B3 (2弦)", 246.94),
        GuitarNote("E4 (1弦)", 329.63)
    )

    fun nearestString(frequency: Double): GuitarNote {
        return standardStrings.minBy { kotlin.math.abs(it.frequency - frequency) }
    }
}
