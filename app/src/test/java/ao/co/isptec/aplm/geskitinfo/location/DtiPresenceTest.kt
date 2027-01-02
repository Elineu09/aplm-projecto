package ao.co.isptec.aplm.geskitinfo.location

import ao.co.isptec.aplm.geskitinfo.data.model.DtiArea
import ao.co.isptec.aplm.geskitinfo.data.remote.ApiException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DtiPresenceTest {
    private val dti = DtiArea(-8.9246255, 13.1833365, radiusMeters = 50.0)

    private fun check(result: PositionResult, area: DtiArea = dti) =
        runBlocking { DtiPresence({ area }, { result }).requireAtDti() }

    private fun at(latitude: Double, longitude: Double) = PositionResult.Found(DevicePosition(latitude, longitude))

    @Test
    fun `distancia conhecida`() {
        // Um grau de latitude são cerca de 111,2 km
        assertEquals(111_195.0, distanceMeters(DevicePosition(0.0, 0.0), DtiArea(1.0, 0.0, 1.0)), 5.0)
        assertEquals(0.0, distanceMeters(DevicePosition(dti.latitude, dti.longitude), dti), 0.01)
    }

    @Test
    fun `dentro do raio passa`() {
        check(at(dti.latitude, dti.longitude))
        check(at(dti.latitude + 0.0004, dti.longitude)) // 44 m
    }

    @Test
    fun `fora do raio e recusado e diz a distancia`() {
        val near = assertThrows(PresenceException::class.java) { check(at(dti.latitude + 0.0005, dti.longitude)) }
        assertTrue(near.message, near.message.contains("56 m") && near.message.contains("50 m"))
        val far = assertThrows(PresenceException::class.java) { check(at(dti.latitude + 0.1, dti.longitude)) }
        assertTrue(far.message, far.message.contains("11,1 km"))
    }

    @Test
    fun `o raio de testes aceita qualquer ponto do planeta`() {
        check(at(0.0, 180.0), DtiArea(0.0, 0.0, 21_000_000.0))
    }

    @Test
    fun `sem posicao nao passa`() {
        listOf(PositionResult.NoPermission, PositionResult.Disabled, PositionResult.NotFound).forEach {
            assertThrows(PresenceException::class.java) { check(it) }
        }
    }

    @Test
    fun `sem servidor nao passa`() {
        val presence = DtiPresence({ throw ApiException(0, "Sem ligação") }, { at(dti.latitude, dti.longitude) })
        assertThrows(ApiException::class.java) { runBlocking { presence.requireAtDti() } }
    }
}
