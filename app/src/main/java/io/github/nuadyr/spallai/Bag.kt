package io.github.nuadyr.spallai

import java.util.Collections
import kotlin.random.Random

/** Deals every item once, in random order, before any item can come round again. */
class Bag<T>(
    items: List<T>,
    private val random: Random = Random.Default,
) {
    private val pool = items.toMutableList()

    // Weighted bags hold duplicates; blocking repeats there would skew the odds.
    private val distinct = items.toSet().size == items.size
    private var next = pool.size
    private var previous: T? = null

    fun draw(): T {
        if (next == pool.size) {
            refill()
        }
        return pool[next++].also { previous = it }
    }

    private fun refill() {
        pool.shuffle(random)
        if (distinct && pool.size > 1 && pool[0] == previous) {
            Collections.swap(pool, 0, pool.lastIndex)
        }
        next = 0
    }
}

/** Every combination of two independent traits, so one bag covers the whole grid. */
fun <A, B, C> matrix(
    a: List<A>,
    b: List<B>,
    make: (A, B) -> C,
): List<C> = a.flatMap { x -> b.map { y -> make(x, y) } }
