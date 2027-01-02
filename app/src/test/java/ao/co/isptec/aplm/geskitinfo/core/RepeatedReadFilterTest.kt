package ao.co.isptec.aplm.geskitinfo.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RepeatedReadFilterTest {
    private val filter = RepeatedReadFilter(quietMs = 2_000)

    @Test
    fun `o mesmo codigo parado em frente a camara conta uma vez`() {
        assertTrue(filter.accept("EQ-0482", 0))
        (1..20).forEach { assertFalse(filter.accept("EQ-0482", it * 500L)) }
    }

    @Test
    fun `volta a contar depois de sair da imagem`() {
        filter.accept("EQ-0482", 0)
        assertTrue(filter.accept("EQ-0482", 2_000))
    }

    @Test
    fun `outro codigo conta logo`() {
        filter.accept("EQ-0482", 0)
        assertTrue(filter.accept("EQ-0519", 100))
    }
}
