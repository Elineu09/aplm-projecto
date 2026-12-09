package ao.co.isptec.aplm.geskitinfo.ui.screens.placeholder

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ao.co.isptec.aplm.geskitinfo.ui.components.FloatingNavBar
import ao.co.isptec.aplm.geskitinfo.ui.components.InternalHeader
import ao.co.isptec.aplm.geskitinfo.ui.components.NavTab
import ao.co.isptec.aplm.geskitinfo.ui.theme.*

@Composable
fun ComingSoonScreen(
    title: String, onBack: () -> Unit,
    activeTab: NavTab? = null, onNavigateTab: (NavTab) -> Unit = {},
) {
    Box(Modifier.fillMaxSize().background(IsptecCanvas)) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            InternalHeader(title, onBack)
            Text(
                "Este ecrã ainda não foi implementado.",
                style = GesKitText.Body, color = IsptecTextSecondary,
                modifier = Modifier.padding(20.dp),
            )
        }
        if (activeTab != null) FloatingNavBar(activeTab, onNavigateTab, Modifier.align(Alignment.BottomCenter))
    }
}