package ao.co.isptec.aplm.geskitinfo.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.data.model.Departments
import ao.co.isptec.aplm.geskitinfo.ui.components.InternalHeader
import ao.co.isptec.aplm.geskitinfo.ui.components.PrimaryButton
import ao.co.isptec.aplm.geskitinfo.ui.components.RadioDot
import ao.co.isptec.aplm.geskitinfo.ui.theme.GesKitInfoTheme
import ao.co.isptec.aplm.geskitinfo.ui.theme.GesKitText
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecCanvas
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecLine
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecSurface
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecTextPrimary
import ao.co.isptec.aplm.geskitinfo.ui.theme.IsptecTextSecondary

/** Departamento após o registo Google (RF1.4). O registo Google liga-se a este ecrã na etapa 3. */
@Composable
fun ChooseDepartmentScreen(
    onBack: () -> Unit,
    onConfirmed: (department: String) -> Unit,
    vm: ChooseDepartmentViewModel = viewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()
    ChooseDepartmentContent(s, onBack, vm::select, onSubmit = { s.selected?.let(onConfirmed) })
}

@Composable
private fun ChooseDepartmentContent(
    s: ChooseDepartmentUiState, onBack: () -> Unit, onSelect: (String) -> Unit, onSubmit: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(IsptecCanvas).statusBarsPadding().navigationBarsPadding()) {
        InternalHeader(title = stringResource(R.string.department_title), onBack = onBack)

        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 16.dp)) {
                    Text(stringResource(R.string.department_heading), style = GesKitText.Title, color = IsptecTextPrimary)
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.department_body), style = GesKitText.BodySmall, color = IsptecTextSecondary)
                }
            }
            items(s.departments) { department ->
                DepartmentRow(department, department == s.selected) { onSelect(department) }
                HorizontalDivider(color = IsptecLine)
            }
        }

        Column(Modifier.fillMaxWidth().background(IsptecSurface)) {
            HorizontalDivider(color = IsptecLine)
            PrimaryButton(
                stringResource(R.string.department_submit), onSubmit, enabled = s.canSubmit,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 24.dp),
            )
        }
    }
}

@Composable
private fun DepartmentRow(name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).background(IsptecSurface)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = GesKitText.Body, color = IsptecTextPrimary, modifier = Modifier.weight(1f))
        RadioDot(selected)
    }
}

@Preview
@Composable
private fun ChooseDepartmentPreview() = GesKitInfoTheme {
    ChooseDepartmentContent(ChooseDepartmentUiState(Departments.all, Departments.all.first()), {}, {}, {})
}
