package rwcommander

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.rwx.mod.api.Api

private const val HUD_ID = "rw-commander.log"
private const val DEFAULT_X = 24f
private const val DEFAULT_Y = 110f
private const val MIN_SCALE = 0.6f
private const val MAX_SCALE = 2.2f
private const val SCALE_STEP = 0.2f

/**
 * In-game decision log overlay.
 *
 * Java code (HudBridge) talks to the @JvmStatic methods via reflection, so the Java
 * mod core still compiles and runs without the Compose compiler.
 */
object CommanderHud {
    // Compose snapshot state: writes from the game thread trigger a recomposition.
    var visible by mutableStateOf(true)
    var canView by mutableStateOf(false)
    var scale by mutableStateOf(1f)
    var offsetX by mutableStateOf(DEFAULT_X)
    var offsetY by mutableStateOf(DEFAULT_Y)
    var title by mutableStateOf("Commander Log")
    var lines by mutableStateOf<List<String>>(emptyList())
    var teamFilter by mutableStateOf("All")

    @JvmStatic
    fun registerHud(api: Api) {
        api.ui.registerHud(HUD_ID, 100) {
            CommanderLogOverlay()
        }
    }

    @JvmStatic
    fun unregisterHud(api: Api) {
        api.ui.unregisterHud(HUD_ID)
    }

    @JvmStatic
    fun updateLines(newTitle: String, newLines: List<String>) {
        title = newTitle
        lines = newLines
    }

    @JvmStatic
    fun toggleVisible() {
        visible = !visible
    }

    @JvmStatic
    fun zoomIn() {
        scale = (scale + SCALE_STEP).coerceAtMost(MAX_SCALE)
    }

    @JvmStatic
    fun zoomOut() {
        scale = (scale - SCALE_STEP).coerceAtLeast(MIN_SCALE)
    }

    @JvmStatic
    fun resetPosition() {
        offsetX = DEFAULT_X
        offsetY = DEFAULT_Y
        scale = 1f
    }

    @JvmStatic
    fun setAllowed(value: Boolean) {
        canView = value
    }
}

@Composable
private fun CommanderLogOverlay() {
    if (!CommanderHud.canView) {
        Box(Modifier.fillMaxSize())
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewportW = constraints.maxWidth.toFloat()
        val viewportH = constraints.maxHeight.toFloat()
        val s = CommanderHud.scale
        val fontSize = (11f * s).sp
        val lineHeight = (14f * s).sp
        val pad = (8f * s).dp
        val panelWidth = (560f * s).dp
        val panelMaxHeight = (460f * s).dp
        val shape = RoundedCornerShape((8f * s).dp)
        val accent = Color(0xFFFF5555)
        val background = Color(0xD9111111)
        val borderColor = Color(0xFFCC3333)

        fun clampX(x: Float): Float = x.coerceIn(0f, (viewportW - 60f).coerceAtLeast(0f))
        fun clampY(y: Float): Float = y.coerceIn(0f, (viewportH - 40f).coerceAtLeast(0f))

        if (!CommanderHud.visible) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .offset { IntOffset(CommanderHud.offsetX.toInt(), CommanderHud.offsetY.toInt()) }
                        .background(background, shape)
                        .border((1f * s).dp, borderColor, shape)
                        .clickable { CommanderHud.visible = true }
                        .padding(horizontal = (10f * s).dp, vertical = (6f * s).dp)
                ) {
                    Text(
                        "Commander Log (show)",
                        color = accent,
                        fontSize = fontSize,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            return@BoxWithConstraints
        }

        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .offset { IntOffset(CommanderHud.offsetX.toInt(), CommanderHud.offsetY.toInt()) }
                    .widthIn(max = panelWidth)
                    .background(background, shape)
                    .border((1f * s).dp, borderColor, shape)
                    .padding(pad)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                CommanderHud.offsetX = clampX(CommanderHud.offsetX + dragAmount.x)
                                CommanderHud.offsetY = clampY(CommanderHud.offsetY + dragAmount.y)
                            }
                        }
                ) {
                    Text(
                        CommanderHud.title,
                        color = accent,
                        fontSize = fontSize,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    HudButton("-", fontSize) { CommanderHud.zoomOut() }
                    HudButton("+", fontSize) { CommanderHud.zoomIn() }
                    HudButton("Hide", fontSize) { CommanderHud.visible = false }
                }
                val teams = remember(CommanderHud.lines) {
                    CommanderHud.lines.mapNotNull { line ->
                        Regex("^(T\\d+) ").find(line)?.groupValues?.get(1)
                    }.distinct()
                }
                val activeFilter = if (CommanderHud.teamFilter == "All" || teams.contains(CommanderHud.teamFilter)) {
                    CommanderHud.teamFilter
                } else {
                    "All"
                }
                if (teams.size > 1) {
                    Spacer(Modifier.height((4f * s).dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = (4f * s).dp)
                    ) {
                        (listOf("All") + teams).forEach { label ->
                            Text(
                                label,
                                color = if (label == activeFilter) accent else Color(0xFFCCCCCC),
                                fontSize = fontSize,
                                fontWeight = if (label == activeFilter) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier
                                    .clickable { CommanderHud.teamFilter = label }
                                    .padding(horizontal = (6f * s).dp, vertical = (2f * s).dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height((4f * s).dp))
                Column(
                    Modifier
                        .heightIn(max = panelMaxHeight)
                        .verticalScroll(rememberScrollState())
                ) {
                    CommanderHud.lines.forEach { line ->
                        if (activeFilter == "All" || line.startsWith("$activeFilter ")) {
                            Text(
                                line,
                                color = Color(0xFFF2F2F2),
                                fontSize = fontSize,
                                lineHeight = lineHeight,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
                Spacer(Modifier.height((2f * s).dp))
                Text(
                    "Drag header to move | T1/T2 filter | - / + zoom | Hide collapses",
                    color = Color(0xFF9A9A9A),
                    fontSize = (8f * s).sp
                )
            }
        }
    }
}

@Composable
private fun RowScope.HudButton(label: String, fontSize: TextUnit, onClick: () -> Unit) {
    Text(
        label,
        color = Color.White,
        fontSize = fontSize,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 2.dp)
    )
}
