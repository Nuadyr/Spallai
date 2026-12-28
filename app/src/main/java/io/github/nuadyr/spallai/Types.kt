package io.github.nuadyr.spallai

enum class Side { LEFT, RIGHT, TOP, BOTTOM }

data class Vec(
    val across: Float,
    val down: Float,
)

data class Edge(
    val side: Side,
    val at: Float,
)

data class Entry(
    val dir: Float,
    val lane: Float,
    val drift: Float,
)
