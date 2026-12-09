package ao.co.isptec.aplm.geskitinfo.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.ui.components.*
import ao.co.isptec.aplm.geskitinfo.ui.theme.*

@Composable
fun RegisterScreen(onBack: () -> Unit, onRegistered: () -> Unit, vm: RegisterViewModel = viewModel()) {
    val s by vm.state.collectAsState()

    LaunchedEffect(s.registered) { if (s.registered) onRegistered() }

    Column(
        Modifier.fillMaxSize().background(IsptecCanvas)
            .statusBarsPadding().navigationBarsPadding().imePadding()
    ) {
        InternalHeader(title = "Criar conta", onBack = onBack)

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("O email institucional identifica-o em todos os pedidos.", style = GesKitText.BodySmall, color = IsptecTextSecondary)
            s.formError?.let { InlineNotice(NoticeVariant.ERROR, it) }

            InputField("Nome completo", s.name, vm::onName, placeholder = "Ex.: Ana Mbala", enabled = !s.loading)
            InputField(
                "Email institucional", s.email, vm::onEmail, placeholder = "nome@isptec.co.ao",
                keyboardType = KeyboardType.Email, error = s.emailError, enabled = !s.loading,
                onFocusLost = vm::onEmailFocusLost,
            )
            SelectField("Área", s.department, "Escolher departamento", vm::openDepartmentSheet)

            Column {
                InputField("Palavra-passe", s.password, vm::onPassword, placeholder = "Crie uma palavra-passe", isPassword = true, enabled = !s.loading)
                Spacer(Modifier.height(8.dp))
                StrengthMeter(s.strength)
                Spacer(Modifier.height(6.dp))
                Text("Mínimo 8 caracteres, com número.", style = GesKitText.Caption, color = IsptecTextSecondary)
            }

            InputField(
                "Confirmar palavra-passe", s.confirm, vm::onConfirm, placeholder = "Repita a palavra-passe",
                isPassword = true, error = s.confirmError, enabled = !s.loading,
            )
        }

        Column(Modifier.fillMaxWidth().background(IsptecSurface)) {
            HorizontalDivider(color = IsptecLine)
            Column(
                Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PrimaryButton(if (s.loading) "A criar conta…" else "Criar conta", vm::submit, enabled = s.canSubmit)
                GesKitTextButton("Registar com Google", vm::registerWithGoogle, Modifier.fillMaxWidth(), enabled = !s.loading)
            }
        }
    }

    if (s.showDepartmentSheet) {
        DepartmentPickerSheet(
            departments = vm.departments, selected = s.department,
            onConfirm = vm::onDepartmentSelected, onDismiss = vm::closeDepartmentSheet,
        )
    }
}

@Composable
private fun StrengthMeter(score: Int) {
    val active = when { score <= 1 -> IsptecError; score == 2 -> IsptecWarning; else -> IsptecSuccess }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(4) { i ->
            Box(
                Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp))
                    .background(if (i < score) active else IsptecLine)
            )
        }
    }
}