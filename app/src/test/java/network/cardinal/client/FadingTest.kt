package network.cardinal.client

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test

class FadingTest {
    /** The wait since the touch before may end just after a touch, and hide the controls: they are shown all the same. */
    @Test
    fun aTouchAsTheControlsFadeShowsThem() = runBlocking {
        val f = Fading()
        f.shown = false
        val kept = launch(start = CoroutineStart.UNDISPATCHED) { f.keep(fades = true) }
        assertTrue(f.shown)
        kept.cancel()
    }
}
