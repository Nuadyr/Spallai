package io.github.nuadyr.spallai

const val SHOT_R = 2.5f

class Shot(
    val shotBody: Body,
    var life: Float,
    val mine: Boolean,
)
