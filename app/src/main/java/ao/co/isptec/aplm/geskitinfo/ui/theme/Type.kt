package ao.co.isptec.aplm.geskitinfo.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import ao.co.isptec.aplm.geskitinfo.R

val IbmPlexSans = FontFamily(
    Font(R.font.ibm_plex_sans_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_semibold, FontWeight.SemiBold),
    Font(R.font.ibm_plex_sans_bold, FontWeight.Bold),
)

val IbmPlexMono = FontFamily(
    Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_mono_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_mono_semibold, FontWeight.SemiBold),
)

object GesKitText {
    val Title = TextStyle(fontFamily = IbmPlexSans, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.24).sp)
    val Section = TextStyle(fontFamily = IbmPlexSans, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold)
    val Item = TextStyle(fontFamily = IbmPlexSans, fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold)
    val Body = TextStyle(fontFamily = IbmPlexSans, fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal)
    val BodySmall = TextStyle(fontFamily = IbmPlexSans, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal)
    val BodySmallTabular = BodySmall.copy(fontFeatureSettings = "tnum")
    val LabelField = TextStyle(fontFamily = IbmPlexSans, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    val Caption = TextStyle(fontFamily = IbmPlexSans, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
    val CaptionTabular = Caption.copy(fontFeatureSettings = "tnum")
    val Button = TextStyle(fontFamily = IbmPlexSans, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
    val Code = TextStyle(fontFamily = IbmPlexMono, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
    val CodeSmall = TextStyle(fontFamily = IbmPlexMono, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
    val HeroNumber = TextStyle(fontFamily = IbmPlexSans, fontSize = 48.sp, lineHeight = 56.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum")
}

val GesKitTypography = Typography(
    bodyLarge = GesKitText.Body,
    bodyMedium = GesKitText.BodySmall,
    bodySmall = GesKitText.Caption,
    titleLarge = GesKitText.Title,
    titleMedium = GesKitText.Item,
    labelLarge = GesKitText.Button,
)