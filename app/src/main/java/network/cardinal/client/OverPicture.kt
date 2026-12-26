package network.cardinal.client

import kotlin.math.pow

/*
 * What is drawn over a picture on a call (the compact row of buttons, the
 * names on faces, the line that asks to show video) is read over whatever
 * the picture is: black, white or busy. So it has a dark translucent
 * backdrop with light words and icons, in the light and the dark theme
 * alike (Daniel, 2026-11-25, for all three clients). Leave call stays red.
 * The colours are ARGB, apart from Compose, so that their contrast is tested.
 */
object OverPicture {
    /** Behind the row, a name, or the line: black, 72%. */
    const val BACKDROP = 0xB8000000
    /** Words and icons. */
    const val WORDS = 0xFFFFFFFF
    /** Quieter words, as the call's time. */
    const val QUIET = 0xD9FFFFFF
    /** A round button's face in the row: white, 22%, over the backdrop. */
    const val BUTTON = 0x38FFFFFFL
    /** The icon on a button that is lit, whose face is [WORDS]: near black. */
    const val LIT = 0xFF1C1B1F
    /** What went wrong with the camera, said in the row. */
    const val TROUBLE = 0xFFFFB4AB
}

/** `top` drawn over `under` (opaque), as ARGB. */
fun overColour(top: Long, under: Long): Long {
    val a = ((top shr 24) and 0xFF) / 255.0
    fun mix(shift: Int): Long {
        val t = (top shr shift) and 0xFF
        val u = (under shr shift) and 0xFF
        return Math.round(t * a + u * (1 - a)).coerceIn(0, 255)
    }
    return (0xFFL shl 24) or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
}

/** The relative luminance of an opaque colour (WCAG 2). */
fun luminance(argb: Long): Double {
    fun channel(shift: Int): Double {
        val c = ((argb shr shift) and 0xFF) / 255.0
        return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
}

/** The contrast of two opaque colours, 1 to 21 (WCAG 2). */
fun contrast(a: Long, b: Long): Double {
    val (x, y) = luminance(a) to luminance(b)
    return (maxOf(x, y) + 0.05) / (minOf(x, y) + 0.05)
}
