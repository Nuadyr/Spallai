package io.github.nuadyr.spallai
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CornerRounding
import androidx.compose.foundation.shape.PolygonShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlin.math.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SpallaiTheme { App() } }
    }
}

@Composable
fun App() {
    val prefs = LocalContext.current.getSharedPreferences("spallai", 0)
    var game by remember { mutableStateOf<Game?>(null) }
    var best by remember { mutableIntStateOf(prefs.getInt("best", 0)) }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        val g = game
        if (g == null) {
            Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(24.dp))
                Button({ game = Game() }) { Text(stringResource(R.string.start)) }
            }
        } else key(g) {
            Play(g, maxOf(best, g.score)) { game = Game() }
            LaunchedEffect(g.over) {
                if (g.over && g.score > best) { best = g.score; prefs.edit().putInt("best", best).apply() }
            }
        }
    }
}

@Composable
private fun Play(g: Game, best: Int, restart: () -> Unit) {
    LaunchedEffect(g) {
        var last = withFrameNanos { it }
        while (!g.over) withFrameNanos { g.step(((it - last) / 1e9f).coerceAtMost(1 / 30f)); last = it }
    }
    val lastShip by remember { computedStateOf { g.lives == 1 } }
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column {
            Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.SpaceBetween) {
                Text(stringResource(R.string.hud, g.score, best))
                Text(if (lastShip) stringResource(R.string.last) else stringResource(R.string.lives, g.lives))
            }
            Canvas(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                g.frame
                val k = size.width / g.w
                g.h = size.height / k
                scale(k, Offset.Zero) {
                    val line = Stroke(1.8f)
                    g.rocks.forEach { r ->
                        val p = Path()
                        r.jag.forEachIndexed { i, j ->
                            val a = i * 2 * PI.toFloat() / r.jag.size
                            val x = r.x + cos(a) * r.r * j; val y = r.y + sin(a) * r.r * j
                            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                        }
                        p.close()
                        drawPath(p, colors.onSurfaceVariant, style = line)
                    }
                    g.shots.forEach { drawCircle(colors.primary, it.r, Offset(it.x, it.y)) }
                    g.saucer?.let { s ->
                        drawOval(colors.tertiary, Offset(s.x - s.r, s.y - s.r / 2), androidx.compose.ui.geometry.Size(s.r * 2, s.r), style = line)
                        drawCircle(colors.tertiary, s.r / 3, Offset(s.x, s.y - s.r / 2), style = line)
                    }
                    if (!g.over && (g.safe <= 0 || (g.safe * 8).toInt() % 2 == 0)) {
                        fun point(turn: Float, d: Float) = Offset(g.ship.x + cos(g.angle + turn) * d, g.ship.y + sin(g.angle + turn) * d)
                        val hull = listOf(point(0f, 13f), point(2.3f, 11f), point(PI.toFloat(), 4f), point(-2.3f, 11f))
                        hull.indices.forEach { drawLine(colors.onBackground, hull[it], hull[(it + 1) % 4], 1.8f) }
                        if (g.input.thrust) drawLine(colors.tertiary, point(PI.toFloat(), 6f), point(PI.toFloat(), 17f), 3f)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(8.dp), Arrangement.spacedBy(8.dp)) {
                Pad(R.string.left) { g.input.left = it }
                Pad(R.string.right) { g.input.right = it }
                Pad(R.string.jump) { if (it) g.jump() }
                Pad(R.string.thrust) { g.input.thrust = it }
                Pad(R.string.fire) { if (it) g.fire() }
            }
        }
        if (g.over) Surface(Modifier.align(Alignment.Center), MaterialTheme.shapes.extraLarge, colors.surfaceContainerHigh) {
            val hex = remember { PolygonShape.regularPolygon(numVertices = 6, rounding = CornerRounding.fraction(0.2f)) }
            Column(Modifier.padding(24.dp), Arrangement.spacedBy(16.dp), Alignment.CenterHorizontally) {
                Box(Modifier.size(64.dp).clip(hex).background(colors.primaryContainer))
                Text(stringResource(R.string.over), style = MaterialTheme.typography.titleLarge)
                Button(restart) { Text(stringResource(R.string.again)) }
            }
        }
    }
}

@Composable
private fun RowScope.Pad(label: Int, onHold: (Boolean) -> Unit) {
    Box(
        Modifier.weight(1f).height(64.dp).clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .pointerInput(onHold) {
                awaitEachGesture {
                    awaitFirstDown(); onHold(true)
                    try { waitForUpOrCancellation() } finally { onHold(false) }
                }
            },
        Alignment.Center,
    ) { Text(stringResource(label), color = MaterialTheme.colorScheme.onSecondaryContainer) }
}
