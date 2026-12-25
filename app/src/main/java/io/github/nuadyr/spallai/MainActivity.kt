package io.github.nuadyr.spallai
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CornerRounding
import androidx.compose.foundation.shape.PolygonShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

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
            Play(g, best) { game = Game() }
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
    val colors = MaterialTheme.colorScheme
    val art = remember(colors) { Art(colors) }
    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column {
            Hud(g, best)
            Canvas(Modifier.weight(1f).fillMaxWidth().clipToBounds().preferredFrameRate(FrameRateCategory.High)) {
                g.frame
                val k = size.width / g.w
                g.h = size.height / k
                scale(k, Offset.Zero) { with(art) { scene(g) } }
            }
            Controls(g)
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

/** Separate so that score changes redraw only this row. */
@Composable
private fun Hud(g: Game, best: Int) {
    Row(Modifier.fillMaxWidth().padding(16.dp), Arrangement.SpaceBetween) {
        Text(stringResource(R.string.hud, g.score, maxOf(best, g.score)))
        Text(if (g.lives == 1) stringResource(R.string.last) else stringResource(R.string.lives, g.lives))
    }
}
