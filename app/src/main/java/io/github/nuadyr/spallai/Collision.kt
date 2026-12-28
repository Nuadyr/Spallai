package io.github.nuadyr.spallai

import kotlin.math.cos
import kotlin.math.sin

/** Tests the shot's whole path this tick, as seen from the target. */
fun shotHits(
    bullet: Body,
    target: Body,
    part: Part,
    turn: Float = 0f,
): Boolean {
    if (!bullet.near(target, bullet.r + EDGE, target.reach)) {
        return false
    }
    val x = bullet.x - target.x
    val y = bullet.cy - target.cy
    val px = x - (bullet.mx - target.mx)
    val py = y - (bullet.my - target.my)
    val c = cos(turn)
    val s = sin(turn)
    return part.now.sweptBy(px * c - py * s, px * s + py * c, x, y, bullet.r + part.now.pad)
}

fun touching(
    a: Body,
    aPart: Part,
    b: Body,
    bPart: Part,
    turn: Float = 0f,
) = a.near(b, a.reach, b.reach) &&
    meets(aPart, bPart, b.x - a.x, b.cy - a.cy, b.mx - a.mx, b.my - a.my, turn)
