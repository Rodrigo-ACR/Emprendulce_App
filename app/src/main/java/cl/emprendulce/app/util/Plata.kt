package cl.emprendulce.app.util

/** Montos en pesos chilenos, como en la web: "$19.990" (sin decimales, con punto de miles). */
object Plata {

    /** Esta parte agrupa los miles con punto y agrega el signo; los negativos llevan "- $". */
    fun formato(monto: Int): String {
        val grupos = kotlin.math.abs(monto.toLong()).toString().reversed().chunked(3).joinToString(".").reversed()
        return if (monto < 0) "- $$grupos" else "$$grupos"
    }

    /** Lo mismo para montos grandes (ventas de un mes). */
    fun formato(monto: Long): String {
        val grupos = kotlin.math.abs(monto).toString().reversed().chunked(3).joinToString(".").reversed()
        return if (monto < 0) "- $$grupos" else "$$grupos"
    }

    /** Montos cortos para los gráficos: "620 mil", "1,05 M", "950". */
    fun corto(monto: Long): String = when {
        monto >= 1_000_000 -> String.format(java.util.Locale.forLanguageTag("es-CL"), "%.2f M", monto / 1_000_000.0).replace(",00 M", " M")
        monto >= 1_000 -> "${Math.round(monto / 1000.0)} mil"
        else -> "$monto"
    }
}
