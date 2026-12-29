package io.github.nuadyr.spallai

import kotlin.math.hypot

/** A rock can pick up speed from another this many times. */
private const val MAX_BOOSTS = 5

/** Share of the other rock's base speed gained on a bounce. */
private const val SHARE = 0.5f

/** Speeds closer than this count as equal. */
private const val SPEED_TIE = 0.5f

/** A velocity shorter than this has no usable heading. */
private const val STILL = 0.001f

/** What happens when rock meets rock. */
object RockCrash {
    /** Bounces rocks that have just met and marks the ones the caller must break. */
    fun resolve(
        rocks: List<Rock>,
        arena: Arena,
    ) {
        admit(rocks)
        for (i in rocks.indices) {
            rocks[i].pace = hypot(rocks[i].rockBody.vx, rocks[i].rockBody.vy)
        }
        // Breaks first, so every rock in a pile-up counts and none bounces off a rock that is going.
        sweep(rocks, arena, sameSize = false)
        sweep(rocks, arena, sameSize = true)
    }

    /** Rocks born touching, such as the pieces of a split, ignore each other until they part. */
    private fun admit(rocks: List<Rock>) {
        for (i in rocks.indices) {
            for (j in i + 1 until rocks.size) {
                val a = rocks[i]
                val b = rocks[j]
                if (a.fresh && b.fresh && touch(a, b)) {
                    hold(a, b)
                }
            }
        }
        for (i in rocks.indices) {
            rocks[i].fresh = false
        }
    }

    private fun sweep(
        rocks: List<Rock>,
        arena: Arena,
        sameSize: Boolean,
    ) {
        for (i in rocks.indices) {
            for (j in i + 1 until rocks.size) {
                val a = rocks[i]
                val b = rocks[j]
                if ((a.rockBody.r == b.rockBody.r) == sameSize && onScreen(a, arena) && onScreen(b, arena)) {
                    check(a, b)
                }
            }
        }
    }

    private fun hold(
        a: Rock,
        b: Rock,
    ) {
        a.held.add(b)
        b.held.add(a)
    }

    private fun part(
        a: Rock,
        b: Rock,
    ) {
        a.held.remove(b)
        b.held.remove(a)
    }

    /** True while any part of the outline shows. A rock entirely off screen cannot crash. */
    private fun onScreen(
        rock: Rock,
        arena: Arena,
    ): Boolean {
        val x = rock.rockBody.x
        val y = rock.rockBody.y
        return x + rock.right > 0f && x + rock.left < arena.w && y + rock.bottom > 0f && y + rock.top < arena.h
    }

    private fun touch(
        a: Rock,
        b: Rock,
    ) = touching(a.rockBody, a.rockPart, b.rockBody, b.rockPart)

    /** One contact counts once: the pair must part, or be knocked by another rock, to crash again. */
    private fun check(
        a: Rock,
        b: Rock,
    ) {
        if (!touch(a, b)) {
            part(a, b)
        } else if (b !in a.held) {
            meet(a, b)
        }
    }

    /** Different sizes break on any contact. Equal sizes bounce only if moving into each other. */
    private fun meet(
        a: Rock,
        b: Rock,
    ) {
        val va = a.rockBody
        val vb = b.rockBody
        if (va.r != vb.r) {
            a.broken = true
            b.broken = true
            return
        }
        if (a.broken || b.broken) {
            return
        }
        val n = contactNormal(va, vb)
        val closing = (va.vx - vb.vx) * n.across + (va.vy - vb.vy) * n.down
        if (closing >= 0f) {
            return
        }
        knock(a, b, n, closing)
        rearm(a)
        rearm(b)
        hold(a, b)
    }

    /** A knock changes a rock's course, so it may now be heading back into a rock it already met. */
    private fun rearm(rock: Rock) {
        rock.held.filter { it.rockBody.r == rock.rockBody.r || heading(rock, it) }.forEach { part(rock, it) }
    }

    /** True if the two centres are closing. */
    private fun heading(
        a: Rock,
        b: Rock,
    ): Boolean {
        val va = a.rockBody
        val vb = b.rockBody
        return (va.vx - vb.vx) * (va.x - vb.x) + (va.vy - vb.vy) * (va.y - vb.y) < 0f
    }

    /**
     * Equal masses without friction: an elastic knock swaps the velocity along [n] and keeps the rest.
     * That gives each heading. The game's speed rule then sets how fast each rock leaves.
     */
    private fun knock(
        a: Rock,
        b: Rock,
        n: Vec,
        closing: Float,
    ) {
        val va = a.rockBody
        val vb = b.rockBody
        val headA = Vec(va.vx - closing * n.across, va.vy - closing * n.down)
        val headB = Vec(vb.vx + closing * n.across, vb.vy + closing * n.down)
        // Speeds from before this check, so the order of a pile-up cannot decide who breaks.
        val lead = a.pace - b.pace
        if (lead < -SPEED_TIE) a.broken = true else launch(a, headA, n, b)
        if (lead > SPEED_TIE) b.broken = true else launch(b, headB, Vec(-n.across, -n.down), a)
        // A survivor is "fresh" again, so it ignores the pieces born on top of it until they part.
        when {
            a.broken -> b.fresh = true
            b.broken -> a.fresh = true
            else -> separate(va, vb, n)
        }
    }

    /** Sends [rock] along [heading] at its own speed plus its share from [other]. */
    private fun launch(
        rock: Rock,
        heading: Vec,
        away: Vec,
        other: Rock,
    ) {
        val body = rock.rockBody
        var pace = hypot(body.vx, body.vy)
        if (rock.boosts < MAX_BOOSTS) {
            pace += other.baseSpeed * SHARE
            rock.boosts++
        }
        val length = hypot(heading.across, heading.down)
        val way = if (length > STILL) Vec(heading.across / length, heading.down / length) else away
        body.vx = way.across * pace
        body.vy = way.down * pace
    }

    /** Changed speeds can leave the pair still closing, so turn back any rock still heading in. */
    private fun separate(
        a: Body,
        b: Body,
        n: Vec,
    ) {
        if ((a.vx - b.vx) * n.across + (a.vy - b.vy) * n.down >= 0f) {
            return
        }
        turnAway(a, n.across, n.down)
        turnAway(b, -n.across, -n.down)
    }

    private fun turnAway(
        body: Body,
        x: Float,
        y: Float,
    ) {
        val into = body.vx * x + body.vy * y
        if (into < 0f) {
            body.vx -= 2 * into * x
            body.vy -= 2 * into * y
        }
    }
}
