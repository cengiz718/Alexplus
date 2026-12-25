package com.example.data.models

/**
 * Canonical treatment body zones supported across Body Recognition, Session, and Analysis modules.
 */
enum class BodyZone(
    val key: String,
    val labelTr: String,
    val isBackView: Boolean = false,
    val frontX: Float = 0.25f,
    val frontY: Float = 0.5f
) {
    FACE("face", "Yüz", false, 0.25f, 0.12f),
    NECK("neck", "Boyun", false, 0.25f, 0.19f),
    ARM("arm", "Kol", false, 0.12f, 0.36f),
    ARMPIT("armpit", "Koltuk Altı", false, 0.18f, 0.27f),
    CHEST("chest", "Göğüs", false, 0.25f, 0.28f),
    ABDOMEN("abdomen", "Karın", false, 0.25f, 0.40f),
    BIKINI("bikini", "Bikini Bölgesi", false, 0.25f, 0.51f),
    LEG("leg", "Bacak", false, 0.20f, 0.65f),
    KNEE("knee", "Diz", false, 0.20f, 0.74f),
    FOOT("foot", "Ayak", false, 0.20f, 0.92f),
    BACK("back", "Sırt", true, 0.75f, 0.32f);

    companion object {
        fun fromKeyOrLabel(value: String): BodyZone {
            return entries.firstOrNull {
                it.key.equals(value, ignoreCase = true) ||
                    it.labelTr.equals(value, ignoreCase = true)
            } ?: FACE
        }
    }
}
