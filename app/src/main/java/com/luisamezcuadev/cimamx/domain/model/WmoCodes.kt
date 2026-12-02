package com.luisamezcuadev.cimamx.domain.model

/** Códigos meteorológicos WMO que usa Open-Meteo. */
object WmoCodes {
    fun describe(code: Int?): String = when (code) {
        0 -> "Despejado"
        1 -> "Mayormente despejado"
        2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Niebla"
        51, 53, 55 -> "Llovizna"
        56, 57 -> "Llovizna helada"
        61 -> "Lluvia ligera"
        63 -> "Lluvia"
        65 -> "Lluvia fuerte"
        66, 67 -> "Lluvia helada"
        71, 73, 75, 77 -> "Nieve"
        80, 81, 82 -> "Chubascos"
        85, 86 -> "Chubascos de nieve"
        95 -> "Tormenta"
        96, 99 -> "Tormenta con granizo"
        else -> "Sin descripción"
    }

    /** Icono de día (por compatibilidad, es el mismo que [emoji] con día). */
    fun emoji(code: Int?): String = emoji(code, isDay = true)

    /**
     * Icono según el código y si es de día o de noche: de noche un cielo
     * despejado es luna (🌙), no sol. Sin esto, las horas de la noche
     * siempre mostraban ☀️ aunque el código sí cambiara con el clima.
     */
    fun emoji(code: Int?, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "☀️" else "🌙"
        1 -> if (isDay) "🌤️" else "🌙"
        2 -> if (isDay) "⛅" else "☁️"
        3 -> "☁️"
        45, 48 -> "🌫️"
        51, 53, 55, 56, 57 -> "🌦️"
        61, 63, 65, 66, 67, 80, 81, 82 -> "🌧️"
        71, 73, 75, 77, 85, 86 -> "❄️"
        95, 96, 99 -> "⛈️"
        else -> "🌡️"
    }

    /** CONAGUA entrega texto ("Cielo cubierto", "Poco nuboso"…); se asigna un icono por palabras clave. */
    fun emojiForText(text: String?): String {
        val t = text?.lowercase().orEmpty()
        return when {
            "tormenta" in t -> "⛈️"
            "lluvia" in t || "chubasco" in t -> "🌧️"
            "nieve" in t || "nevada" in t -> "❄️"
            "niebla" in t -> "🌫️"
            "despejado" in t -> "☀️"
            "poco nuboso" in t -> "🌤️"
            "medio nublado" in t -> "⛅"
            "nublado" in t || "cubierto" in t -> "☁️"
            else -> "🌡️"
        }
    }
}