package network.cardinal.client.look

import android.content.res.AssetManager
import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableString
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.LineHeightSpan
import android.text.style.UnderlineSpan
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import org.json.JSONArray
import org.json.JSONObject

/** A voice of a look: a font as `screen.rs` says it, its sizes in dp. */
data class Font(val family: String, val size: Float, val weight: Int, val line: Float, val space: Float, val italic: Boolean) {
    constructor(o: JSONObject) : this(o.getString("family"), o.f("size"), o.getInt("weight"), o.f("line"), o.f("space"), o.getBoolean("italic"))
}

fun JSONObject.f(name: String) = getDouble(name).toFloat()

/** Lays words out in the fonts that come with this, and says how large they are. */
class Words(private val assets: AssetManager) {
    /** Pixels to a dp. */
    var density = 1f
    private val faces = HashMap<String, Typeface>()

    /** The one shape of a variable font this voice has, as a browser picks it: its weight, and what is drawn for its size. */
    fun face(f: Font): Typeface {
        val (file, sizes) = when (f.family) {
            "Inter" -> "Inter" to 14f..32f
            "Fraunces" -> "Fraunces" to 9f..144f
            "Bricolage Grotesque" -> "Bricolage" to 12f..96f
            "Source Serif 4" -> (if (f.italic) "SourceSerif-Italic" else "SourceSerif") to 8f..60f
            else -> f.family to 0f..0f
        }
        val shape = "'wght' ${f.weight}" + if (sizes.endInclusive > 0) ", 'opsz' ${f.size.coerceIn(sizes)}" else ""
        return faces.getOrPut("$file $shape") {
            runCatching { Typeface.Builder(assets, "$file.ttf").setFontVariationSettings(shape).build() }.getOrNull() ?: Typeface.DEFAULT
        }
    }

    fun paint(f: Font, strike: Boolean = false) = TextPaint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        typeface = face(f)
        textSize = f.size * this@Words.density
        letterSpacing = f.space / f.size
        if (f.italic && f.family != "Source Serif 4") textSkewX = -0.2f
        isStrikeThruText = strike
    }

    /** A voice for what is written in it. */
    fun style(f: Font, ink: Color, d: Density) = with(d) {
        TextStyle(
            color = ink,
            fontFamily = FontFamily(face(f)),
            fontSize = f.size.dp.toSp(),
            // by the size itself: in sp a large one is not made larger as much as a small one
            lineHeight = (f.line / f.size).em,
            letterSpacing = (f.space / f.size).em,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        )
    }

    /** So many dp in whole pixels, with room for words that were found to be just as wide: see [up]. */
    fun wide(dp: Float) = ceil((dp + SLACK) * density).toInt().coerceAtLeast(1)

    /** `words` as they are drawn in a place so many pixels wide. */
    fun lay(words: JSONObject, wide: Int, links: List<Link> = emptyList()): StaticLayout {
        val font = Font(words.getJSONObject("font"))
        val text = SpannableString(words.getString("text"))
        text.setSpan(Pitch((font.line * density).roundToInt()), 0, text.length, Spanned.SPAN_INCLUSIVE_INCLUSIVE)
        links.forEach { text.setSpan(UnderlineSpan(), it.from, it.to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
        val lines = words.getInt("lines")
        return StaticLayout.Builder.obtain(text, 0, text.length, paint(font, words.getBoolean("strike")), wide)
            .setAlignment(if (words.getBoolean("centre")) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL)
            .setIncludePad(false)
            .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
            .setBreakStrategy(if (words.getBoolean("even")) Layout.BREAK_STRATEGY_BALANCED else Layout.BREAK_STRATEGY_SIMPLE)
            .apply { if (lines > 0) setMaxLines(lines).setEllipsize(TextUtils.TruncateAt.END) }
            .build()
    }

    /** For each of `[words, width or null]`: how wide, its longest word, how high, and where its first line stands. */
    fun sizes(all: JSONArray): IntArray {
        val out = IntArray(all.length() * 4)
        for (i in 0 until all.length()) {
            val words = all.getJSONArray(i).getJSONObject(0)
            val text = words.getString("text")
            val font = Font(words.getJSONObject("font"))
            if (all.getJSONArray(i).isNull(1)) {
                // on one line, which is not worth laying out
                val p = paint(font)
                val lines = text.split('\n')
                val m = p.fontMetricsInt
                val pitch = (font.line * density).roundToInt()
                out[i * 4] = up(lines.maxOf(p::measureText))
                out[i * 4 + 1] = up(text.split(' ', '\n').maxOf(p::measureText))
                out[i * 4 + 2] = up((pitch * lines.size).toFloat())
                out[i * 4 + 3] = (((pitch - m.descent + m.ascent) / 2 - m.ascent) / density).toInt()
            } else {
                val wide = all.getJSONArray(i).getInt(1)
                val l = lay(words, wide(wide.toFloat()))
                out[i * 4] = minOf(wide, up((0 until l.lineCount).maxOf(l::getLineMax)))
                out[i * 4 + 2] = up(l.height.toFloat())
                out[i * 4 + 3] = (l.getLineBaseline(0) / density).toInt()
            }
        }
        return out
    }

    private fun up(px: Float) = ceil(px / density - SLACK).toInt()
}

/** A part of a dp that is not worth another one. */
private const val SLACK = 0.02f

/** From one line to the next so much, the letters in the middle of it. */
private class Pitch(private val px: Int) : LineHeightSpan {
    override fun chooseHeight(text: CharSequence, start: Int, end: Int, top: Int, height: Int, m: Paint.FontMetricsInt) {
        m.ascent -= floor((px - (m.descent - m.ascent)) / 2f).toInt()
        m.descent = m.ascent + px
        m.top = m.ascent
        m.bottom = m.descent
    }
}
