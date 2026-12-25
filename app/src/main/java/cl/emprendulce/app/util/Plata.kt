package cl.emprendulce.app.util

/** Montos en pesos chilenos, como en la web: "$19.990" (sin decimales, con punto de miles). */
object Plata {

    /** Esta parte agrupa los miles con punto y agrega el signo; los negativos llevan "- $". */
    fun formato(monto: Int): String {
        val grupos = kotlin.math.abs(monto.toLong()).toString().reversed().chunked(3).joinToString(".").reversed()
        return if (monto < 0) "- $$grupos" else "$$grupos"
    }
}
