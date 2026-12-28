package io.github.nuadyr.spallai

private const val SHIP_R = 9f

class Ship(
    startX: Float,
    startY: Float,
) {
    val shipBody = Body(startX, startY, 0f, 0f, SHIP_R, HULL)
    val shipMovement = ShipMovement()
    val shipAttack = ShipAttack()
    val shipHealth = ShipHealth()
    val shipCollision = ShipCollision()
}
