package ao.co.isptec.aplm.geskitinfo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScannedCodeTest {

    @Test
    fun `cada prefixo abre o tipo certo`() {
        assertEquals(ScannedCode(CodeType.ORDER, "0137"), parseScannedCode("PED-0137"))
        assertEquals(ScannedCode(CodeType.TRANSFER, "0137"), parseScannedCode("REP-0137"))
        assertEquals(ScannedCode(CodeType.HELP_RETURN, "0137"), parseScannedCode("AJU-0137"))
    }

    @Test
    fun `aceita espacos e minusculas`() {
        assertEquals("REP-0137", parseScannedCode(" rep-0137 ")?.value)
    }

    @Test
    fun `rejeita o que nao e um codigo`() {
        listOf("", "0137", "PED-", "PED-12", "PED-01A7", "EQ-0482", "REP-PED-0137", "https://isptec.co.ao").forEach {
            assertNull(it, parseScannedCode(it))
        }
    }

    @Test
    fun `codigo derivado do pedido volta a ser reconhecido`() {
        val code = codeForOrder(CodeType.TRANSFER, "PED-0137")
        assertEquals("REP-0137", code)
        assertEquals(CodeType.TRANSFER, parseScannedCode(code)?.type)
    }

    @Test
    fun `equipamento reconhece so a etiqueta`() {
        assertEquals("EQ-0482", parseEquipmentCode(" eq-0482 "))
        listOf("PED-0482", "EQ-48", "0482", "https://isptec.co.ao").forEach { assertNull(it, parseEquipmentCode(it)) }
    }
}
