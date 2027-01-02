package ao.co.isptec.aplm.geskitinfo.ui.screens.problems

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import ao.co.isptec.aplm.geskitinfo.R
import ao.co.isptec.aplm.geskitinfo.ui.components.InlineNotice
import ao.co.isptec.aplm.geskitinfo.ui.components.NoticeVariant

/** Resultado do último relato enviado. Não mostra nada enquanto não houver relatos. */
@Composable
fun ProblemNotice(state: ProblemUiState, onRetry: () -> Unit) {
    when {
        state.sending -> InlineNotice(NoticeVariant.INFO, stringResource(R.string.problem_sending))
        state.sent -> InlineNotice(NoticeVariant.SUCCESS, stringResource(R.string.problem_sent))
        state.error != null -> InlineNotice(
            NoticeVariant.ERROR, stringResource(R.string.problem_not_sent, state.error),
            actionLabel = stringResource(R.string.action_retry), onAction = onRetry,
        )
    }
}
