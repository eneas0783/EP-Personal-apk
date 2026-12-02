package com.example.model

import androidx.compose.ui.graphics.Color

data class RpeOption(
    val value: Float,
    val label: String,
    val rirDescription: String,
    val detailedDescription: String,
    val color: Color
)

object RpeScale {
    val options = listOf(
        RpeOption(
            value = 10.0f,
            label = "10",
            rirDescription = "0 RIR • Esforço Máximo",
            detailedDescription = "Falha muscular ou repetição máxima absoluta. Nenhuma repetição a mais seria possível.",
            color = Color(0xFFEF4444) // Vermelho vivo
        ),
        RpeOption(
            value = 9.5f,
            label = "9.5",
            rirDescription = "0-1 RIR • Limite Extremo",
            detailedDescription = "Talvez fosse possível mais 1 repetição com esforço extremo, ou mais um pouco de peso.",
            color = Color(0xFFF97316) // Laranja avermelhado
        ),
        RpeOption(
            value = 9.0f,
            label = "9",
            rirDescription = "1 RIR • Muito Difícil",
            detailedDescription = "Definitivamente conseguiria apenas 1 repetição a mais com técnica aceitável.",
            color = Color(0xFFFB923C) // Laranja
        ),
        RpeOption(
            value = 8.5f,
            label = "8.5",
            rirDescription = "1-2 RIR • Difícil+",
            detailedDescription = "1 a 2 repetições na reserva. Zona ideal para força e hipertrofia pesada.",
            color = Color(0xFFFBBF24) // Âmbar
        ),
        RpeOption(
            value = 8.0f,
            label = "8",
            rirDescription = "2 RIR • Difícil (Hipertrofia)",
            detailedDescription = "2 repetições na reserva. Ponto ideal de estímulo mecânico com fadiga controlada.",
            color = Color(0xFFD4AF37) // Ouro EP Training
        ),
        RpeOption(
            value = 7.5f,
            label = "7.5",
            rirDescription = "2-3 RIR • Moderado+",
            detailedDescription = "2 a 3 repetições na reserva. Boa velocidade de barra, excelente volume de treino.",
            color = Color(0xFFA3E635) // Verde Lima
        ),
        RpeOption(
            value = 7.0f,
            label = "7",
            rirDescription = "3 RIR • Moderado",
            detailedDescription = "3 repetições na reserva. Carga com velocidade perceptível na barra.",
            color = Color(0xFF22C55E) // Verde
        ),
        RpeOption(
            value = 6.5f,
            label = "6.5",
            rirDescription = "3-4 RIR • Moderado Leve",
            detailedDescription = "3 a 4 repetições na reserva. Trabalho de técnica ou aquecimento final.",
            color = Color(0xFF14B8A6) // Teal
        ),
        RpeOption(
            value = 6.0f,
            label = "6",
            rirDescription = "4+ RIR • Aquecimento Pesado",
            detailedDescription = "Carga confortável, movimento rápido, sem fadiga significativa acumulada.",
            color = Color(0xFF38BDF8) // Azul claro
        ),
        RpeOption(
            value = 5.0f,
            label = "<6",
            rirDescription = "Esforço Leve / Aquecimento",
            detailedDescription = "Série de ativação neural, aquecimento articular ou carga muito leve.",
            color = Color(0xFF94A3B8) // Cinza ardósia
        )
    )

    fun getColorForRpe(rpe: Float?): Color {
        if (rpe == null) return Color(0xFF888899)
        return when {
            rpe >= 10.0f -> Color(0xFFEF4444)
            rpe >= 9.5f -> Color(0xFFF97316)
            rpe >= 9.0f -> Color(0xFFFB923C)
            rpe >= 8.5f -> Color(0xFFFBBF24)
            rpe >= 8.0f -> Color(0xFFD4AF37)
            rpe >= 7.5f -> Color(0xFFA3E635)
            rpe >= 7.0f -> Color(0xFF22C55E)
            rpe >= 6.5f -> Color(0xFF14B8A6)
            rpe >= 6.0f -> Color(0xFF38BDF8)
            else -> Color(0xFF94A3B8)
        }
    }

    fun formatRpe(rpe: Float?): String {
        if (rpe == null) return ""
        return if (rpe % 1f == 0f) rpe.toInt().toString() else rpe.toString()
    }

    fun getShortDescription(rpe: Float?): String {
        if (rpe == null) return "Sem RPE"
        val option = options.minByOrNull { kotlin.math.abs(it.value - rpe) }
        return option?.rirDescription ?: "RPE $rpe"
    }
}
