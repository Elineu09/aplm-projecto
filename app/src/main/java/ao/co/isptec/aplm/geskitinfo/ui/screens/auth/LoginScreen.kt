package ao.co.isptec.aplm.geskitinfo.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.data.model.ProfileRole
import ao.co.isptec.aplm.geskitinfo.data.remote.requestGoogleIdToken
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    banner: String?,
    bannerVariant: String?,
    onLoggedIn: (ProfileRole) -> Unit,
    onCreateAccount: () -> Unit,
    onNeedsDepartment: () -> Unit,
    vm: LoginViewModel = viewModel(),
) {
    val s by vm.state.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(s.loggedInRole) {
        s.loggedInRole?.let { onLoggedIn(it); vm.onNavigated() }
    }
    LaunchedEffect(s.needsDepartment) {
        if (s.needsDepartment) { vm.onDepartmentRequested(); onNeedsDepartment() }
    }

    Column(
        Modifier.fillMaxSize().background(IsptecCanvas)
            .statusBarsPadding().navigationBarsPadding().imePadding()
    ) {
        BrandHeader()

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.padding(bottom = 4.dp)) {
                Text("Entrar", style = GesKitText.Title, color = IsptecTextPrimary)
                Spacer(Modifier.height(4.dp))
                Text("Use o email institucional do ISPTEC.", style = GesKitText.BodySmall, color = IsptecTextSecondary)
            }

            if (banner != null) {
                InlineNotice(if (bannerVariant == "success") NoticeVariant.SUCCESS else NoticeVariant.INFO, banner)
            }
            if (s.offline) InlineNotice(NoticeVariant.INFO, "Sem ligação ao servidor. Verifique o WiFi ou os dados móveis.")
            s.formError?.let { InlineNotice(NoticeVariant.ERROR, it) }
            s.infoMessage?.let { InlineNotice(NoticeVariant.INFO, it) }

            InputField(
                label = "Email institucional", value = s.email, onValueChange = vm::onEmailChange,
                placeholder = "nome@isptec.co.ao", keyboardType = KeyboardType.Email,
                error = s.emailError, enabled = !s.loading,
            )
            InputField(
                label = "Palavra-passe", value = s.password, onValueChange = vm::onPasswordChange,
                placeholder = "Introduza a palavra-passe", isPassword = true, enabled = !s.loading,
            )
            GesKitTextButton("Esqueci a palavra-passe", vm::onForgotPassword, Modifier.offset(x = (-8).dp))
        }

        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PrimaryButton(if (s.loading) "A entrar…" else "Entrar", vm::login, enabled = s.canSubmit)
            SecondaryButton(
                "Continuar com Google",
                onClick = {
                    vm.onGoogleStarted()
                    scope.launch { vm.onGoogleResult(requestGoogleIdToken(context)) }
                },
                enabled = !s.loading && !s.offline,
                leading = { Text("G", style = GesKitText.Item.copy(fontWeight = FontWeight.Bold), color = IsptecPrimary) },
            )
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.Center, Alignment.CenterVertically) {
                Text("Ainda não tem conta?", style = GesKitText.BodySmall, color = IsptecTextSecondary)
                GesKitTextButton("Criar conta", onCreateAccount)
            }
        }
    }
}