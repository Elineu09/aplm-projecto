package ao.co.isptec.aplm.geskitinfo.data.remote

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import ao.co.isptec.aplm.geskitinfo.BuildConfig
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

sealed interface GoogleSignInResult {
    data class Success(val idToken: String) : GoogleSignInResult
    data class Failure(val message: String) : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
}

/** Abre a janela da Google e devolve o ID token. context tem de ser o da Activity. */
suspend fun requestGoogleIdToken(context: Context): GoogleSignInResult {
    if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isBlank()) {
        return GoogleSignInResult.Failure("O login com Google ainda não está configurado.")
    }
    val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
    return try {
        val credential = CredentialManager.create(context).getCredential(context, request).credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            GoogleSignInResult.Success(GoogleIdTokenCredential.createFrom(credential.data).idToken)
        } else {
            GoogleSignInResult.Failure("A Google devolveu uma credencial inesperada.")
        }
    } catch (e: GetCredentialCancellationException) {
        GoogleSignInResult.Cancelled
    } catch (e: GetCredentialException) {
        GoogleSignInResult.Failure("Não foi possível entrar com Google. Confirme que há uma conta Google no telemóvel.")
    } catch (e: GoogleIdTokenParsingException) {
        GoogleSignInResult.Failure("A resposta da Google não é válida.")
    }
}
