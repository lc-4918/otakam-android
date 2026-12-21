package com.otakam.app.ui.poi

/**
 * Le dessin d'un point d'interet sur la carte (cf. SettingsEntity.poiSymbol).
 *
 * [DISC], le defaut : une pastille ronde a la couleur du groupe, le pictogramme en blanc, centree sur le
 * lieu (Luc, 2026-12-21, d'apres l'illustration des points d'interet de la presentation du premium). Sans
 * pointe, elle se lit plus vite en ville et masque moins la carte.
 * [PIN] : la goutte des marqueurs de trace, teintee a la couleur du groupe, la pointe sur le lieu.
 *
 * [key] est la valeur gardee en base.
 */
enum class PoiSymbol(val key: String) {
    PIN("pin"),
    DISC("disc");

    companion object {
        /** La part de la taille des marqueurs que prend le diametre de la pastille : celle de la tete du pin. */
        const val DISC_SCALE = 0.8f

        /** Le pictogramme dans la pastille : un peu plus de la moitie de son diametre. */
        const val DISC_ICON_SCALE = 0.58f

        fun of(key: String): PoiSymbol = entries.firstOrNull { it.key == key } ?: DISC
    }
}
