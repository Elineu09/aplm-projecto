package ao.co.isptec.aplm.geskitinfo.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import ao.co.isptec.aplm.geskitinfo.ui.screens.auth.ChooseDepartmentScreen
import ao.co.isptec.aplm.geskitinfo.ui.theme.GesKitInfoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Este ecrã só abre na primeira entrada com Google, difícil de repetir à mão; este teste cobre-o. */
@RunWith(AndroidJUnit4::class)
class ChooseDepartmentScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun soConfirmaDepoisDeEscolher() {
        var confirmed: String? = null
        compose.setContent {
            GesKitInfoTheme { ChooseDepartmentScreen(onBack = {}, onConfirmed = { confirmed = it }) }
        }
        val submit = compose.onNode(hasText("Concluir registo") and hasClickAction())
        submit.assertIsNotEnabled()
        compose.onNodeWithText("Biblioteca").performClick()
        submit.assertIsEnabled()
        submit.performClick()
        assertEquals("Biblioteca", confirmed)
    }
}
