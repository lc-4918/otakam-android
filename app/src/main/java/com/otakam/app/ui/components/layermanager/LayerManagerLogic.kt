package com.otakam.app.ui.components.layermanager

import com.otakam.app.data.db.CompositeEntity
import com.otakam.app.data.db.ProviderEntity
import com.otakam.app.map.compositeBasemapId
import com.otakam.app.map.flagCodeFor

/**
 * Ce que decide le gestionnaire de couches, sans Compose : ce qu'affiche chaque page, ce que dit l'info-bulle
 * d'une carte, ce qui tient sur une ligne. Tout ce qui se teste sans dessiner est ici.
 */

/**
 * Les bornes et defauts de la largeur et de l'opacite du panneau, en % (cf. SettingsEntity
 * basemapControlWidthPct, layerCatalogWidthPct et basemapControlOpacityPct). Elles sont fixees par
 * l'administration du site (cf. MobileAdminSettings), plus dans l'application : la page principale,
 * etroite, et les pages de cartes, plus larges, ont chacune leur largeur.
 */
internal object LayerPanelBounds {
    val WidthPct = 40..100
    val OpacityPct = 20..100
    const val DefaultMainWidthPct = 50
    const val DefaultCatalogWidthPct = 74
    const val DefaultOpacityPct = 100
}

/**
 * La largeur du panneau selon la page montree, ramenee dans ses bornes : celle de la page principale, ou
 * celle des pages de cartes.
 */
internal fun layerPanelWidthPct(catalogOpen: Boolean, mainWidthPct: Int, catalogWidthPct: Int): Int =
    (if (catalogOpen) catalogWidthPct else mainWidthPct).coerceIn(LayerPanelBounds.WidthPct)

/**
 * Le mouvement du panneau : la courbe du menu lateral de Material (256 ms, cf. ModalNavigationDrawer). Son
 * ouverture, sa fermeture et le passage d'une largeur a l'autre (le « + » de la page principale, le retour)
 * la suivent toutes, pour que tout y bouge pareil.
 */
internal object LayerPanelMotion {
    const val SLIDE_DURATION_MS = 256
}

/** Les trois onglets des pages de cartes. */
internal enum class CatalogTab { ONLINE, OFFLINE, COMPOSITES }

/** Les deux puces des cartes en ligne. */
internal enum class OnlineScope { WORLD, COUNTRY }

/**
 * Une carte du gestionnaire : un fond (en ligne ou hors ligne) ou un composite. Les deux se rangent
 * ensemble sur la page principale et se reordonnent l'un par rapport a l'autre.
 */
internal sealed interface LayerItem {
    /** Cle stable, unique entre fonds et composites (pour les listes paresseuses et le glisser). */
    val key: String
    val name: String
    val enabled: Boolean
    val sortOrder: Int
    /** Le rang de cochage, qui range la page principale (cf. ProviderEntity.checkedOrder). */
    val checkedOrder: Int
    /** L'identifiant que retient SettingsEntity.defaultBasemapId quand la carte est active. */
    val basemapId: String

    data class Provider(val provider: ProviderEntity) : LayerItem {
        override val key get() = "provider:${provider.id}"
        override val name get() = provider.name
        override val enabled get() = provider.enabled
        override val sortOrder get() = provider.sortOrder
        override val checkedOrder get() = provider.checkedOrder
        override val basemapId get() = provider.id
    }

    data class Composite(val composite: CompositeEntity) : LayerItem {
        override val key get() = "composite:${composite.id}"
        override val name get() = composite.name
        override val enabled get() = composite.enabled
        override val sortOrder get() = composite.sortOrder
        override val checkedOrder get() = composite.checkedOrder
        override val basemapId get() = compositeBasemapId(composite.id)
    }
}

/** Le relief n'est pas une carte qu'on choisit : c'est un ombrage, avec son bouton dans l'en-tete. */
private val ProviderEntity.isRelief: Boolean get() = type == "DEM"

/** Rang a ordre egal : les fonds avant les composites, comme le faisait l'arbre. */
private fun LayerItem.typeRank(): Int = if (this is LayerItem.Provider) 0 else 1

private val layerOrder = compareBy<LayerItem>({ it.sortOrder }, { it.typeRank() }, { it.key })

/**
 * L'ordre de la page principale : les cartes dans l'ordre ou on les a cochees (ou rangees au doigt), la premiere
 * cochee en tete. A rang de cochage egal (cartes du semis jamais recochees), l'ordre des pages de cartes
 * departage : c'est ce qui met le fond Otakam en tete apres l'installation, sans l'y fixer (choix de Luc du
 * 2026-12-14, qui revient sur le "toujours en tete" du meme jour : il se deplace comme les autres).
 */
private val mainPageOrder = compareBy<LayerItem> { it.checkedOrder }.then(layerOrder)

/** La page principale : les cartes activees, relief excepte, dans l'ordre de cochage. */
internal fun mainPageItems(providers: List<ProviderEntity>, composites: List<CompositeEntity>): List<LayerItem> =
    (providers.filter { it.enabled && !it.isRelief }.map { LayerItem.Provider(it) } +
        composites.filter { it.enabled }.map { LayerItem.Composite(it) })
        .sortedWith(mainPageOrder)

/**
 * Une carte enregistree vient-elle d'etre cochee ? Alors elle prend le rang de cochage suivant et passe en
 * dernier sur la page principale. Une carte deja active garde le sien, quoi qu'on y change d'autre.
 *
 * @param wasEnabled l'etat enregistre avant, ou null pour une carte nouvelle.
 */
internal fun becomesChecked(wasEnabled: Boolean?, isEnabled: Boolean): Boolean = isEnabled && wasEnabled != true

/** Une carte nationale : celle qui porte un drapeau (cf. flagCodeFor). */
internal fun isCountryMap(provider: ProviderEntity): Boolean = flagCodeFor(provider) != null

/**
 * Les cartes d'une page de cartes, activees ou non. Les cartes en ligne se partagent entre Monde et Pays ;
 * le relief, qui se regle comme un fond en ligne, est parmi les cartes du Monde.
 */
internal fun catalogItems(
    tab: CatalogTab, scope: OnlineScope, providers: List<ProviderEntity>, composites: List<CompositeEntity>,
): List<LayerItem> {
    val items = when (tab) {
        CatalogTab.ONLINE -> providers.filter { it.type != "MBTILES" && isCountryMap(it) == (scope == OnlineScope.COUNTRY) }
            .map { LayerItem.Provider(it) }
        CatalogTab.OFFLINE -> providers.filter { it.type == "MBTILES" }.map { LayerItem.Provider(it) }
        CatalogTab.COMPOSITES -> composites.map { LayerItem.Composite(it) }
    }
    return if (tab == CatalogTab.ONLINE && scope == OnlineScope.COUNTRY) items.sortedWith(countryOrder.then(layerOrder))
    else items.sortedWith(layerOrder)
}

/**
 * L'ordre de la page Pays : la France, puis l'Espagne, la Belgique et la Suisse, puis les autres pays du plus
 * proche au plus lointain (choix de Luc, 2026-11-29). Independant de l'ordre range au doigt sur la page
 * principale. Un pays absent de la liste passe a la fin.
 */
internal val CountryPageOrder = listOf("fr", "es", "be", "ch", "de", "at", "gb", "si", "hr", "cz", "pl", "sk", "hu", "no", "fi")

private val countryOrder = compareBy<LayerItem>(
    { item ->
        val code = (item as? LayerItem.Provider)?.provider?.let { flagCodeFor(it) }
        CountryPageOrder.indexOf(code).let { if (it < 0) Int.MAX_VALUE else it }
    },
    // Dans un meme pays, les fonds avant les couches transparentes (l'AF3V apres les cartes de l'IGN).
    { item -> (item as? LayerItem.Provider)?.provider?.transparent == true },
)

/** Ce que dit l'info-bulle d'une carte : sa nature, en une phrase. */
internal sealed interface MapDescription {
    data object OnlineWorld : MapDescription
    data object OnlineCountry : MapDescription
    data object OnlineTransparent : MapDescription
    /** @param sizeBytes la taille du fichier, ou null s'il est introuvable. */
    data class Offline(val sizeBytes: Long?) : MapDescription
    data class Composite(val layerCount: Int) : MapDescription
}

/** Le nombre de couches d'un composite : un arriere-plan et un premier plan. */
internal const val CompositeLayerCount = 2

internal fun describe(item: LayerItem, offlineSizeBytes: Long? = null): MapDescription = when (item) {
    is LayerItem.Composite -> MapDescription.Composite(CompositeLayerCount)
    is LayerItem.Provider -> {
        val p = item.provider
        when {
            p.type == "MBTILES" -> MapDescription.Offline(offlineSizeBytes)
            isCountryMap(p) -> MapDescription.OnlineCountry
            p.transparent -> MapDescription.OnlineTransparent
            else -> MapDescription.OnlineWorld
        }
    }
}

/**
 * Les largeurs des onglets dans [availablePx], ou null si leurs libelles ne tiennent pas sur une ligne. En
 * parts egales tant que le plus long y entre ; sinon chacun prend la place de son libelle, et le reste se
 * partage. Decide sur la largeur reelle du panneau et sur les libelles de la langue : en espagnol, "Sin
 * conexion" debordait d'un tiers de la rangee, et les trois noms disparaissaient.
 *
 * @param itemPaddingPx la marge que chaque part garde autour de son libelle.
 */
internal fun tabSlotWidths(availablePx: Int, labelWidthsPx: List<Int>, itemPaddingPx: Int): List<Int>? {
    if (labelWidthsPx.isEmpty()) return emptyList()
    val neededWidths = labelWidthsPx.map { it + itemPaddingPx }
    val equalWidth = availablePx / neededWidths.size
    if (neededWidths.all { it <= equalWidth }) return neededWidths.map { equalWidth }
    val spare = availablePx - neededWidths.sum()
    if (spare < 0) return null
    return neededWidths.map { it + spare / neededWidths.size }
}

/** La liste apres avoir deplace l'element d'index [from] a l'index [to]. */
internal fun <T> List<T>.moved(from: Int, to: Int): List<T> {
    if (from == to || from !in indices || to !in indices) return this
    val result = toMutableList()
    result.add(to, result.removeAt(from))
    return result
}
