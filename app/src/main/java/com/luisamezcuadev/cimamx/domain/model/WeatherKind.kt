package com.luisamezcuadev.cimamx.domain.model

/** Tipo de clima independiente de la fuente: sirve para elegir icono y fondo. */
enum class WeatherKind {
    CLEAR, MOSTLY_CLEAR, PARTLY_CLOUDY, CLOUDY, FOG, DRIZZLE, RAIN, HEAVY_RAIN, SNOW, THUNDER, UNKNOWN;

    companion object {
        fun fromWmo(code: Int?): WeatherKind = when (code) {
            0 -> CLEAR
            1 -> MOSTLY_CLEAR
            2 -> PARTLY_CLOUDY
            3 -> CLOUDY
            45, 48 -> FOG
            51, 53, 55, 56, 57 -> DRIZZLE
            61, 63, 66, 67, 80, 81 -> RAIN
            65, 82 -> HEAVY_RAIN
            71, 73, 75, 77, 85, 86 -> SNOW
            95, 96, 99 -> THUNDER
            else -> UNKNOWN
        }

        /** CONAGUA entrega descripciones en texto ("Medio nublado", "Cielo cubierto"…). */
        fun fromText(text: String?): WeatherKind {
            val t = text?.lowercase().orEmpty()
            return when {
                "tormenta" in t -> THUNDER
                "llovizna" in t -> DRIZZLE
                "lluvia" in t || "chubasco" in t -> RAIN
                "nieve" in t || "nevada" in t -> SNOW
                "niebla" in t || "neblina" in t -> FOG
                "despejado" in t -> CLEAR
                "poco nuboso" in t -> MOSTLY_CLEAR
                "medio nublado" in t -> PARTLY_CLOUDY
                "nublado" in t || "cubierto" in t -> CLOUDY
                else -> UNKNOWN
            }
        }
    }
}