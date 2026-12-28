package io.github.nuadyr.spallai

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerRounding
import androidx.compose.foundation.shape.MorphPolygonShape
import androidx.compose.foundation.shape.PolygonShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.FrameRateCategory
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.blur.BlurRadiusSpec
import androidx.compose.ui.graphics.blur.BlurStop
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.preferredFrameRate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

private val spaceSmall = 16.dp
private val spaceLarge = 24.dp
private val badgeSize = 64.dp
private val blurMax = 20.dp
private const val BADGE_POINTS = 6
private const val BADGE_ROUNDING = 0.2f
private const val STAR_INNER = 0.6f
private const val MORPH_MS = 600
private const val PREFS_NAME = "spallai"
private const val BEST_KEY = "best"
private const val NANOS_PER_SECOND = 1e9f

/** A stalled frame advances the game by no more than this. */
private const val MAX_FRAME_SECONDS = 1 / 30f
private const val LAST_LIFE = 1

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { SpallaiTheme { App() } }
    }
}

@Composable
fun App() {
    val prefs = LocalContext.current.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    var game by remember { mutableStateOf<Game?>(null) }
    var best by remember { mutableIntStateOf(prefs.getInt(BEST_KEY, 0)) }
    // Recompose only when this flips, not on every BREAK/PLAY phase change.
    val over by remember { computedStateOf { game?.over == true } }
    LaunchedEffect(over) {
        val score = game?.scoreboard?.score ?: 0
        if (over && score > best) {
            best = score
            prefs.edit().putInt(BEST_KEY, best).apply()
        }
    }
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(Modifier.fillMaxSize()) {
            val g = game
            if (g == null) {
                Column(Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(spaceLarge))
                    Button({ game = Game() }) { Text(stringResource(R.string.start)) }
                }
            } else {
                key(g) { Play(g, best) }
            }
            Box(Modifier.align(Alignment.Center)) {
                // Lives outside key(g), so the card can fade out after the game is replaced.
                CapturedAnimatedVisibility(
                    visible = over,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut() + scaleOut(),
                ) {
                    GameOver { game = Game() }
                }
            }
        }
    }
}

@Composable
private fun Play(
    g: Game,
    best: Int,
) {
    LaunchedEffect(g) {
        var last = withFrameNanos { it }
        while (!g.over) {
            withFrameNanos {
                g.step(((it - last) / NANOS_PER_SECOND).coerceAtMost(MAX_FRAME_SECONDS))
                last = it
            }
        }
    }
    val over by remember(g) { computedStateOf { g.over } }
    val colors = MaterialTheme.colorScheme
    val art = remember(colors) { Art(colors) }
    // Added only at game over, so play pays no blur cost.
    val blur =
        if (over) {
            Modifier.blur {
                blurRadiusSpec =
                    BlurRadiusSpec.linearGradient(
                        start = DpOffset.Zero,
                        end = DpOffset(0.dp, size.height),
                        stops = listOf(BlurStop(fraction = 0f, radius = 0.dp), BlurStop(fraction = 1f, radius = blurMax)),
                    )
            }
        } else {
            Modifier
        }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Hud(g, best)
        Canvas(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clipToBounds()
                .then(blur)
                .preferredFrameRate(FrameRateCategory.High),
        ) {
            g.frame
            val k = size.width / g.arena.w
            g.arena.h = size.height / k
            scale(k, Offset.Zero) { with(art) { scene(g) } }
        }
        Controls(g)
    }
}

@Composable
private fun GameOver(restart: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(MORPH_MS)) }
    val badge =
        remember {
            MorphPolygonShape(
                start =
                    PolygonShape.regularPolygon(
                        numVertices = BADGE_POINTS,
                        rounding = CornerRounding.fraction(BADGE_ROUNDING),
                    ),
                end =
                    PolygonShape.star(
                        numPoints = BADGE_POINTS,
                        innerRadiusRatio = STAR_INNER,
                        outerRounding = CornerRounding.fraction(BADGE_ROUNDING),
                    ),
                progress = { progress.value },
            )
        }
    Surface(shape = MaterialTheme.shapes.extraLarge, color = colors.surfaceContainerHigh) {
        Column(Modifier.padding(spaceLarge), Arrangement.spacedBy(spaceSmall), Alignment.CenterHorizontally) {
            Box(Modifier.size(badgeSize).clip(badge).background(colors.primaryContainer))
            Text(stringResource(R.string.over), style = MaterialTheme.typography.titleLarge)
            Button(restart) { Text(stringResource(R.string.again)) }
        }
    }
}

/** Separate so that score changes redraw only this row. */
@Composable
private fun Hud(
    g: Game,
    best: Int,
) {
    Row(Modifier.fillMaxWidth().padding(spaceSmall), Arrangement.SpaceBetween) {
        Text(stringResource(R.string.hud, g.scoreboard.score, maxOf(best, g.scoreboard.score)))
        Text(
            if (g.ship.shipHealth.lives == LAST_LIFE) {
                stringResource(R.string.last)
            } else {
                stringResource(
                    R.string.lives,
                    g.ship.shipHealth.lives,
                )
            },
        )
    }
}
