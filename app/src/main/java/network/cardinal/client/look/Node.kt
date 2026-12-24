package network.cardinal.client.look

import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject

/** Where a box stands in the box it is in, in dp. */
data class Place(val x: Int, val y: Int, val w: Int, val h: Int)

/** A box of the screen, as `screen.rs` says it, with those in it. Every number is final. */
class Node private constructor(o: JSONObject, val boxes: List<Node>, private val own: String) {
    val key: String = o.getString("key")
    val at = o.getJSONObject("at").run { Place(getInt("x"), getInt("y"), getInt("w"), getInt("h")) }
    val pad = o.getJSONArray("pad").map { getDouble(it).toFloat() }
    val fill = o.colour("fill")
    val corner = o.f("corner")
    val line: JSONObject? = o.optJSONObject("line")
    val lift = o.getBoolean("lift")
    val fade = o.f("fade")
    val top = o.getBoolean("top")
    val thing = o.words("thing")
    val moves = o.getBoolean("moves")
    val says: String = o.getString("says")

    /** What a tap does, by its name and with all of it: `Tick`, `{"Tick": …}`. */
    val tap: JSONObject? = o.optJSONObject("tap")
    val taps: String? = tap?.keys()?.next()

    /** What it is, `Words` or `Box` or another, and what there is to know of that. */
    val kind: String = o.getJSONObject("is").keys().next()
    val body: JSONObject = o.getJSONObject("is").getJSONObject(kind)

    /** A whole box that ticks, for whoever has their hands full. */
    val band = kind == "Box" && (taps == "Tick" || taps == "Do")

    /** There is one in it. */
    val hasBand: Boolean = band || boxes.any { it.hasBand }

    val grid get() = body.optJSONObject("lay") != null

    /** Something in it is read and is not itself tapped. */
    fun reads(): Boolean = boxes.any { it.tap == null && (it.kind == "Words" || it.kind != "Box" && it.says.isNotEmpty() || it.reads()) }

    companion object {
        /** Reads one. What is as it `was` stays the very same, and so is not composed again. */
        fun of(o: JSONObject, was: Node?): Node {
            val it = o.getJSONObject("is")
            val had = was?.boxes?.associateBy { b -> b.key }
            val boxes = (it.optJSONObject("Box")?.remove("boxes") as? JSONArray)?.map { i -> getJSONObject(i).let { b -> of(b, had?.get(b.getString("key"))) } }.orEmpty()
            val own = o.toString()
            val same = was != null && was.own == own && was.boxes.size == boxes.size && boxes.indices.all { i -> boxes[i] === was.boxes[i] }
            return if (same) was!! else Node(o, boxes, own)
        }
    }
}

fun <T> JSONArray.map(f: JSONArray.(Int) -> T): List<T> = (0 until length()).map { f(it) }

fun JSONObject.words(name: String): String? = if (isNull(name)) null else getString(name)

fun JSONObject.colour(name: String): Color? = if (isNull(name)) null else Color(getLong(name).toInt())

fun JSONObject.paint(name: String): Color = colour(name) ?: Color.Transparent
