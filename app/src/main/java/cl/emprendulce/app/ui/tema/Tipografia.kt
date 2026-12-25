package cl.emprendulce.app.ui.tema

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import cl.emprendulce.app.R

/**
 * Fuentes de Emprendulce, las mismas de styles/tipografia.css de la web.
 * Van guardadas dentro de la app (res/font), así no se descargan cada vez.
 */
object Fuentes {
    val Marca = FontFamily(Font(R.font.adlam_display))                     // logo y nombre
    val Titulos = FontFamily(
        Font(R.font.fraunces_semibold, FontWeight.SemiBold),
        Font(R.font.fraunces_bold, FontWeight.Bold),
    )
    val Botones = FontFamily(
        Font(R.font.baloo2_semibold, FontWeight.SemiBold),
        Font(R.font.baloo2_bold, FontWeight.Bold),
    )
    val Texto = FontFamily(
        Font(R.font.poppins_regular, FontWeight.Normal),
        Font(R.font.poppins_semibold, FontWeight.SemiBold),
    )
    val Miga = FontFamily(Font(R.font.quicksand_medium, FontWeight.Medium)) // el chat de Miga
    val Mano = FontFamily(Font(R.font.caveat_bold, FontWeight.Bold))         // cartas y firmas
}

/** Tamaños de texto de la app (equivalen a --tam-xs ... --tam-xxl de la web). */
val Tipografia = Typography(
    displaySmall = TextStyle(fontFamily = Fuentes.Titulos, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontFamily = Fuentes.Botones, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = Fuentes.Botones, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontFamily = Fuentes.Botones, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontFamily = Fuentes.Texto, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Fuentes.Texto, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Fuentes.Texto, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Fuentes.Botones, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 22.sp),
    labelMedium = TextStyle(fontFamily = Fuentes.Texto, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
)
