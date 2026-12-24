package network.cardinal.client.look

import android.graphics.Paint
import android.graphics.Typeface
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.StyleSpan
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private fun DrawScope.px(dp: Double) = (dp * density).toFloat()

private fun DrawScope.px(dp: Float) = dp * density

/** What a box looks like: its fill, what is in it, and its line. */
fun ContentDrawScope.drawBox(n: Node, s: Stage, laid: StaticLayout?) {
    // what reaches the top goes on under the window's own bar
    val above = if (n.top) px(s.screen?.getInt("down")?.toFloat() ?: 0f) else 0f
    val all = Rect(0f, -above, size.width, size.height)
    val b = n.body
    val (left, top) = px(n.pad[3]) to px(n.pad[0])
    val inner = Size(size.width - left - px(n.pad[1]), size.height - top - px(n.pad[2]))
    if (n.fill != null && n.kind != "Picture") drawRect(n.fill, all.topLeft, all.size)
    when (n.kind) {
        "Box" -> b.optJSONObject("behind")?.let {
            picture(s, it.getString("file"), all, n.fill)
            val stops = it.getJSONArray("stops").map { i -> getJSONArray(i).run { getDouble(0).toFloat() to Color.Black.copy(alpha = getDouble(1).toFloat()) } }
            drawRect(Brush.verticalGradient(*stops.toTypedArray(), startY = 0f, endY = size.height))
        }
        "Picture" -> if (b.getBoolean("round")) {
            clipPath(Path().apply { addOval(all) }) { picture(s, b.getString("file"), all, n.fill) }
        } else {
            picture(s, b.getString("file"), all, n.fill)
            away(s, b.getString("file"), all, n)
        }
        "Words" -> if (laid != null) {
            laid.paint.color = b.paint("colour").toArgb()
            val c = drawContext.canvas.nativeCanvas
            c.save()
            c.translate(left, top)
            laid.draw(c)
            c.restore()
        }
        "Faces" -> faces(n, s, left, top)
        "Tick" -> {
            val on = b.getBoolean("on") != (n.tap != null && s.ticked == n.tap.toString())
            val (wide, corner) = px(b.getDouble("size")) to CornerRadius(px(b.getDouble("corner")))
            if (on) {
                drawRoundRect(b.paint("fill"), Offset(left, top), Size(wide, wide), corner)
                stroke(Rect(left, top, left + wide, top + wide), listOf(5f to 12.5f, 9.5f to 17f, 19f to 7.5f), 3.2f, b.paint("mark"), 0.68f)
            } else {
                edge(Rect(left, top, left + wide, top + wide), corner.x, px(2f), b.paint("edge"))
            }
        }
        "Bar" -> {
            val round = CornerRadius(inner.height / 2)
            drawRoundRect(b.paint("back"), Offset(left, top), inner, round)
            val part = Path().apply { addRoundRect(RoundRect(Rect(Offset(left, top), inner), round)) }
            clipPath(part) { drawRoundRect(b.paint("fill"), Offset(left, top), Size(inner.width * b.f("part"), inner.height), round) }
        }
        "Ring" -> {
            val wide = px(b.getDouble("size"))
            val (thick, across) = Stroke(wide * 0.13f, cap = StrokeCap.Round) to Size(wide * 0.84f, wide * 0.84f)
            val at = Offset(left + wide * 0.08f, top + wide * 0.08f)
            drawArc(b.paint("back"), 0f, 360f, false, at, across, style = thick)
            if (b.f("part") > 0) drawArc(b.paint("fill"), -90f, 360 * b.f("part"), false, at, across, style = thick)
        }
        "Arrow" -> {
            val points = if (b.getBoolean("open")) listOf(5f to 9f, 12f to 16f, 19f to 9f) else listOf(9f to 5f, 16f to 12f, 9f to 19f)
            val wide = px(b.getDouble("size"))
            stroke(Rect(left, top, left + wide, top + wide), points, 2.6f, b.paint("colour"), 1f)
        }
    }
    drawContent()
    n.line?.let {
        val (w, c) = px(it.getDouble("width")) to it.paint("colour")
        when (it.getString("side")) {
            "Below" -> drawRect(c, Offset(0f, size.height - w), Size(size.width, w))
            "Above" -> drawRect(c, all.topLeft, Size(size.width, w))
            "Left" -> drawRect(c, all.topLeft, Size(w, all.height))
            else -> edge(all, px(n.corner), w, c)
        }
    }
}

/** A line around, within the edge of `r`. */
private fun DrawScope.edge(r: Rect, corner: Float, w: Float, c: Color) {
    drawRoundRect(c, r.topLeft + Offset(w / 2, w / 2), Size(r.width - w, r.height - w), CornerRadius((corner - w / 2).coerceAtLeast(0f)), Stroke(w))
}

/** A line through points of a square of 24, drawn `part` of `r` large. */
private fun DrawScope.stroke(r: Rect, points: List<Pair<Float, Float>>, w: Float, c: Color, part: Float) {
    val one = r.width * part / 24
    val at = r.center - Offset(12 * one, 12 * one)
    val way = Path()
    points.forEachIndexed { i, (x, y) -> if (i == 0) way.moveTo(at.x + x * one, at.y + y * one) else way.lineTo(at.x + x * one, at.y + y * one) }
    drawPath(way, c, style = Stroke(w * one, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/** Members, each over the last. */
private fun DrawScope.faces(n: Node, s: Stage, left: Float, top: Float) {
    val wide = px(n.body.getDouble("size"))
    val p = s.words.paint(Font("Inter", n.body.f("size") * 0.42f, 700, 0f, 0f, false)).apply { textAlign = Paint.Align.CENTER }
    val tall = android.graphics.Rect()
    n.body.getJSONArray("faces").map { getJSONObject(it) }.forEachIndexed { i, f ->
        val middle = Offset(left + i * px(n.body.getDouble("step")) + wide / 2, top + wide / 2)
        if (i > 0) drawCircle(n.body.paint("ring"), wide / 2 + px(2f), middle)
        drawCircle(f.paint("fill"), wide / 2, middle)
        val letter = f.getString("letter")
        p.color = f.paint("ink").toArgb()
        p.getTextBounds(letter, 0, letter.length, tall)
        drawContext.canvas.nativeCanvas.drawText(letter, middle.x, middle.y - tall.exactCenterY(), p)
    }
}

/** A picture over all of `r`, its middle where it is larger; its place coloured while it is on its way. */
private fun DrawScope.picture(s: Stage, file: String, r: Rect, wait: Color?) {
    val p = s.look.pictures[file]
    if (p == null) {
        if (wait != null) drawRect(wait, r.topLeft, r.size)
        s.look.ask("Picture", file)
        return
    }
    val part = maxOf(r.width / p.width, r.height / p.height)
    val w = IntSize((p.width * part).roundToInt(), (p.height * part).roundToInt())
    val at = IntOffset((r.center.x - w.width / 2).roundToInt(), (r.center.y - w.height / 2).roundToInt())
    clipRect(r.left, r.top, r.right, r.bottom) { drawImage(p, dstOffset = at, dstSize = w, filterQuality = FilterQuality.Medium) }
}

/** Said in the place of a picture that could not be had, and why: the button of the page of it does the same. */
const val AGAIN = "Try again"
const val LOOKING = "Looking for it…"

/** All that is said where the picture is small. */
private const val SHORT = "Not here now"

/** In the place of a picture that could not be had: that, and that a tap looks once more; in short where there is little room, and not at all where there is none. */
private fun DrawScope.away(s: Stage, file: String, r: Rect, n: Node) {
    val why = s.look.away[file] ?: return
    if (file in s.look.pictures || r.width < px(100f)) return
    val small = r.width < px(240f)
    val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = px((if (small) 13f else 16f) * (s.room?.text ?: 1f))
        color = (if ((n.fill ?: s.screen?.paint("paper") ?: Color.White).luminance() > 0.4f) Color.Black else Color.White).copy(alpha = 0.8f).toArgb()
    }
    val wide = minOf(r.width - px(if (small) 16f else 40f), px(420f)).toInt()
    val said = if (why.isEmpty()) listOf(LOOKING) else listOf(why, SHORT)
    val laid = said.firstNotNullOfOrNull {
        val words = SpannableStringBuilder(it)
        if (why.isNotEmpty() && n.taps == "Change") {
            words.append("\n\n")
            words.append(AGAIN, StyleSpan(Typeface.BOLD), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        StaticLayout.Builder.obtain(words, 0, words.length, p, wide).setAlignment(Layout.Alignment.ALIGN_CENTER).build().takeIf { l -> l.height <= r.height - px(12f) }
    } ?: return
    val c = drawContext.canvas.nativeCanvas
    c.save()
    // a page is taller than the screen: not in its middle, but where it is seen
    c.translate(r.center.x - wide / 2f, r.top + minOf((r.height - laid.height) / 2, px(120f)))
    laid.draw(c)
    c.restore()
}

private fun DrawScope.shade(r: Rect, corner: Float, down: Float, soft: Float, dark: Float) {
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        setShadowLayer(px(soft), 0f, px(down), Color.Black.copy(alpha = dark).toArgb())
    }
    drawContext.canvas.nativeCanvas.drawRoundRect(r.left, r.top, r.right, r.bottom, corner, corner, p)
}

/** What stands a little above the paper. */
fun DrawScope.shadow(n: Node) {
    val all = Rect(Offset.Zero, size)
    shade(all, px(n.corner), 1f, 1.5f, 0.09f)
    shade(all.deflate(px(8f)), px(n.corner), 9f, 18f, 0.2f)
}

/** What is under a line in the hand. */
fun DrawScope.inHand(s: Stage) {
    val r = Rect(-px(8f), 0f, size.width + px(8f), size.height)
    shade(r, px(10f), 6f, 14f, 0.28f)
    drawRoundRect(s.screen?.paint("paper") ?: Color.White, r.topLeft, r.size, CornerRadius(10.dp.toPx()))
}
