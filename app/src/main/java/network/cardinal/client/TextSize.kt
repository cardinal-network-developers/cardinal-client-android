package network.cardinal.client

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.isSpecified
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * Conversation text size: one value per device, not synced, a multiplier
 * over the phone's own text size, where 100% is "as the phone says". It
 * scales what is read in a conversation (messages, quotes, names in a
 * group, times, reactions, file names, cards and what is being written),
 * and nothing else. The effective size is at most 48 sp: 16 sp × the
 * phone's scale × this.
 */

/** The stops a pinch snaps to, and the slider's. */
val TEXT_STOPS = listOf(0.85f, 1f, 1.15f, 1.3f, 1.6f, 2f)

const val SMALLEST_TEXT = 0.85f

/** The largest this can be where the phone's own text is [fontScale] times: 48 sp in all. */
fun largestText(fontScale: Float): Float = minOf(2f, 3f / fontScale.coerceAtLeast(0.5f))

/** Within the range at [fontScale]. */
fun clampText(v: Float, fontScale: Float): Float = v.coerceIn(SMALLEST_TEXT, largestText(fontScale))

/** The stop nearest [v] that the phone's scale allows, or the largest allowed. */
fun snapText(v: Float, fontScale: Float): Float {
    val top = largestText(fontScale)
    val stops = TEXT_STOPS.filter { it <= top + 0.001f }.let { if (it.last() < top - 0.001f) it + top else it }
    return stops.minBy { abs(it - v) }
}

fun percentOf(v: Float): Int = (v * 100).roundToInt()

/** What the pill says: "Text size 130%", and Largest at the cap. */
fun textSizeLine(v: Float, fontScale: Float): String {
    val largest = v >= largestText(fontScale) - 0.001f
    return "Text size ${percentOf(v)}%" + if (largest) " · Largest" else ""
}

/** The scale given to what is read in a conversation. */
val LocalChatScale = staticCompositionLocalOf { 1f }

/** [style] at the conversation's text size. */
@Composable
@ReadOnlyComposable
fun chat(style: TextStyle): TextStyle {
    val k = LocalChatScale.current
    if (k == 1f) return style
    return style.copy(
        fontSize = if (style.fontSize.isSpecified) style.fontSize * k else style.fontSize,
        lineHeight = if (style.lineHeight.isSpecified) style.lineHeight * k else style.lineHeight,
    )
}

private val Context.conversation by preferencesDataStore("conversation")
private val TEXT_SIZE = floatPreferencesKey("text_size")

/** The value as kept on this device. */
object TextSize {
    fun of(context: Context): Flow<Float> =
        context.applicationContext.conversation.data.map { it[TEXT_SIZE] ?: 1f }

    suspend fun keep(context: Context, v: Float) {
        context.applicationContext.conversation.edit { it[TEXT_SIZE] = v }
    }

    suspend fun clear(context: Context) {
        context.applicationContext.conversation.edit { it.remove(TEXT_SIZE) }
    }
}
