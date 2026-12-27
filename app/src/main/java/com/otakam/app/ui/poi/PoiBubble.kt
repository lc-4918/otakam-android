package com.otakam.app.ui.poi

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import com.otakam.app.R
import androidx.compose.ui.platform.testTag
import com.otakam.app.ui.theme.Spacing
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.CircleShape
import com.otakam.app.poi.Poi
import com.otakam.app.poi.PoiPhoto
import com.otakam.app.ui.components.FullscreenImageDialog
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import java.net.URLEncoder
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import com.otakam.app.ui.mappoint.MeasureState
import com.otakam.app.ui.geocode.CloseCorner
import com.otakam.app.ui.geocode.MeasureAction
import com.otakam.app.ui.geocode.RouteActions
import com.otakam.app.ui.points.InfoBubbleWidth
import com.otakam.app.ui.points.OverlayIconButton
import com.otakam.app.ui.points.OverlayInset

/**
 * Infobulle d'un point d'intérêt : ce qu'il est, et ce qu'on peut en faire.
 *
 * Reprend la carte des autres infobulles - même largeur, même croix d'angle, même élévation - parce qu'un
 * point d'intérêt n'est pas d'une autre nature qu'un marqueur de trace ou une épingle posée : c'est un
 * endroit sur la carte, et il s'ouvre pareil.
 *
 * **Pas d'image de repli** quand le lieu n'en publie pas, et c'est un choix : deux tiers des lieux de
 * DATAtourisme n'ont pas de photo, un visuel générique serait donc la règle plutôt que l'exception, et il
 * n'apprendrait rien - le pictogramme du marqueur dit déjà la catégorie.
 *
 * Le nom n'est cliquable que si le lieu publie un site ([Poi.webUrl]) : un titre souligné qui ne mène
 * nulle part est pire qu'un titre ordinaire.
 */
@Composable
fun PoiBubble(
    poi: Poi,
    onOpenWeb: (String) -> Unit,
    onSetStart: () -> Unit,
    onSetEnd: () -> Unit,
    onAddStep: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    fontSp: Int = 14,
    backgroundAlpha: Float = 1f,
    /** La discipline des mesures, telle que l'infobulle du "i" l'annonce derriere le chiffre. */
    profileLabel: String = "",
    /** La localisation est allumee dans le telephone, ou une mesure depuis la position a deja ete
     *  demandee : sans elle, la ligne disparait plutot que de promettre un calcul qui ne partirait pas. */
    showPositionRow: Boolean = false,
    positionMeasure: MeasureState? = null,
    pointMeasure: MeasureState? = null,
    imperial: Boolean = false,
    onDistanceFromPosition: () -> Unit = {},
    onDistanceFromPoint: () -> Unit = {},
    /** La commune d'un point, ou null : elle manque a la plupart des lieux d'OpenStreetMap, et le lien
     *  Google Maps en a besoin (cf. [googleMapsUrl]). Demandee au toucher du lien seulement. */
    townAt: suspend (lon: Double, lat: Double) -> String? = { _, _ -> null },
) {
    var enlarged by rememberSaveable(poi.uuid) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var searchingTown by remember(poi.uuid) { mutableStateOf(false) }
    val openGoogleMaps: () -> Unit = {
        if (poi.label.isBlank() || !poi.city.isNullOrBlank()) onOpenWeb(googleMapsUrl(poi))
        else if (!searchingTown) {
            searchingTown = true
            scope.launch {
                // Dans une tache a part : une lecture reseau en cours ne s'interrompt pas, et l'attendre
                // ferait durer le toucher bien au-dela du delai.
                val search = async { runCatching { townAt(poi.lon, poi.lat) }.getOrNull() }
                val town = withTimeoutOrNull(TOWN_TIMEOUT_MS) { search.await() }
                search.cancel()
                searchingTown = false
                onOpenWeb(googleMapsUrl(poi.copy(city = town)))
            }
        }
    }
    Card(
        modifier = modifier.width(InfoBubbleWidth),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = backgroundAlpha),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Box {
            Column {
                /*
                 * Avec photo : elle occupe toute la largeur en image de garde, et le nom comme la
                 * categorie se posent PAR-DESSUS, en bas a gauche - exactement comme l'infobulle d'un
                 * waypoint qui en porte une. Le nom garde son fond blanc a 80 % : sur une photo, un texte
                 * sans fond devient illisible des que le cliche est clair.
                 *
                 * Sans photo : le nom et la categorie prennent simplement la tete de la bulle. Pas de
                 * visuel de repli - deux tiers des lieux n'en publient pas, et un dessin generique
                 * n'apprendrait rien que le pictogramme du marqueur ne dise deja.
                 */
                if (poi.imageUrl != null) {
                    Box(
                        Modifier.fillMaxWidth()
                            .clip(MaterialTheme.shapes.large.copy(bottomStart = CornerSize(0), bottomEnd = CornerSize(0))),
                    ) {
                        // Le peintre plutot que AsyncImage : c'est son etat qui dit s'il faut encore
                        // attendre. Une photo de point d'interet vient d'un serveur touristique quelconque,
                        // parfois lent, parfois muet - sans attente visible, la bulle s'ouvre sur un
                        // rectangle vide dont rien ne dit s'il va se remplir.
                        val peintre = rememberAsyncImagePainter(poi.imageUrl)
                        val etat by peintre.state.collectAsState()
                        Image(
                            painter = peintre,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(if (poi.photo != null) 190.dp else 150.dp),
                        )
                        // Pendant le chargement SEULEMENT : une erreur arrete l'attente comme une reussite,
                        // sans quoi le rond tournerait indefiniment sur une image qui ne viendra jamais.
                        if (etat is AsyncImagePainter.State.Loading) {
                            CircularProgressIndicator(
                                Modifier.align(Alignment.Center).size(28.dp), strokeWidth = 3.dp,
                            )
                        }
                        // Le nom et le bouton d'agrandissement, comme sur l'image de garde d'un waypoint.
                        Row(
                            Modifier.align(Alignment.BottomStart).fillMaxWidth()
                                .padding(start = 8.dp, bottom = OverlayInset, end = OverlayInset),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.weight(1f)) { Nom(poi, fontSp, onOpenWeb, onPhoto = true) }
                            Spacer(Modifier.width(Spacing.s))
                            OverlayIconButton(Icons.Filled.Fullscreen, R.string.action_expand_image,
                                onClick = { enlarged = true })
                        }
                    }
                } else {
                    Column(Modifier.padding(start = Spacing.l, end = Spacing.l, top = 4.dp)) {
                        Text(
                            stringResource(R.string.poi_bubble_title),
                            fontSize = (fontSp - 3).sp, fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp, bottom = 6.dp),
                        )
                        // Un lieu sans nom : sa categorie fait le titre, avec son pictogramme et le G sur la
                        // meme ligne. L'etiquette du dessous repeterait les memes mots.
                        if (poi.label.isBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(poiIcon(poi.category)), null, Modifier.size((fontSp + 4).dp),
                                tint = categoryTint(poi))
                            Spacer(Modifier.width(Spacing.s))
                            Box(Modifier.weight(1f)) { Nom(poi, fontSp, onOpenWeb, onPhoto = false) }
                            GoogleMapsLink(fontSp, searchingTown, openGoogleMaps, Modifier.testTag("poi_google_maps"))
                        } else Nom(poi, fontSp, onOpenWeb, onPhoto = false)
                    }
                }
                Column(Modifier.padding(start = Spacing.l, end = Spacing.l, bottom = Spacing.s)) {
                    // La categorie sous l'en-tete, et non par-dessus la photo : posee sur l'image, elle
                    // en masquait le bas - justement la ou le cliche montre le lieu.
                    //
                    // Le lien vers Google Maps lui fait face, a l'autre bout de la meme ligne : la
                    // categorie est courte, la place a sa droite etait perdue, et un bouton pose la ne
                    // coute aucune hauteur a une bulle qui en manque.
                    //
                    // Une photo n'a ni categorie ni fiche : son auteur et sa licence prennent la ligne.
                    if (poi.photo != null) Text(
                        poi.photo.credit,
                        fontSize = (fontSp - 3).sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                    ) else if (poi.label.isNotBlank() || poi.imageUrl != null) Row(
                        Modifier.fillMaxWidth()
                            .padding(top = if (poi.imageUrl != null) 8.dp else 6.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // La pastille dans une boite qui prend TOUTE la largeur restante, et le G contre le bord
                        // droit. Pastille et vide se la partageaient a parts egales : une categorie courte
                        // laissait sa moitie inemployee, et le G se retrouvait au milieu de la ligne.
                        Box(Modifier.weight(1f)) { if (poi.label.isNotBlank()) CategoryChip(poi, fontSp) }
                        GoogleMapsLink(fontSp, searchingTown, openGoogleMaps, Modifier.testTag("poi_google_maps"))
                    }
                    PoiCredits(poi, fontSp)
                    /*
                     * Les memes cinq actions que l'infobulle d'un appui long, et dans le meme ordre : les
                     * deux mesures d'abord, les trois actions d'itineraire ensuite.
                     *
                     * **Les mesures manquaient ici**, et rien ne le justifiait : un point d'interet est un
                     * endroit sur la carte au meme titre qu'un point designe du doigt, et l'on se pose
                     * devant lui exactement la meme question - a quelle distance est-il, et par ou. Il
                     * fallait refermer la bulle et refaire un appui long a cote du marqueur pour l'obtenir.
                     *
                     * On regarde ou est le lieu et a quelle distance il se trouve, on decide d'y aller
                     * apres. Un seul trait pour les cinq : c'est une seule liste, et un second la couperait
                     * en deux.
                     */
                    HorizontalDivider(Modifier.padding(top = Spacing.m, bottom = 2.dp),
                        color = MaterialTheme.colorScheme.outlineVariant)
                    if (showPositionRow) {
                        MeasureAction(
                            Icons.Filled.MyLocation,
                            stringResource(R.string.geocode_distance_from_position), positionMeasure,
                            profileLabel, imperial, fontSp, onDistanceFromPosition,
                        )
                    }
                    MeasureAction(
                        Icons.Filled.Straighten,
                        stringResource(R.string.geocode_distance_from_point), pointMeasure,
                        profileLabel, imperial, fontSp, onDistanceFromPoint,
                    )
                    RouteActions(onSetStart, onSetEnd, onAddStep, fontSp, divider = false)
                }
            }
            /*
             * La croix sur une photo prend le rond sombre des boutons poses sur une image, comme celle
             * d'un waypoint sur son image de garde : une croix nue se perd sur un cliche sombre et
             * disparait sur un cliche clair. Sans photo, elle garde la croix ordinaire des autres
             * infobulles.
             */
            if (poi.imageUrl != null) {
                OverlayIconButton(
                    Icons.Filled.Close, R.string.action_close, onClose,
                    modifier = Modifier.align(Alignment.TopEnd).padding(OverlayInset),
                )
            } else {
                CloseCorner(onClose, Modifier.align(Alignment.TopEnd).padding(OverlayInset))
            }
        }
    }
    val fullscreenSource = poi.photo?.imageUrl(PoiPhoto.FULLSCREEN_WIDTH) ?: poi.imageUrl
    if (enlarged && fullscreenSource != null) FullscreenImageDialog(fullscreenSource) { enlarged = false }
}

/**
 * Le nom du lieu. Sur une photo ([onPhoto]), il garde un fond blanc, le meme que le titre d'une infobulle de
 * waypoint posee sur son image de garde : sur un cliche clair, un texte sans fond disparait. Sans photo, il
 * prend les couleurs du theme : la pastille blanche se voyait sur le fond de la bulle.
 *
 * Souligne et cliquable seulement si le lieu publie un site : un titre souligne qui ne mene nulle part
 * est pire qu'un titre ordinaire.
 */
@Composable
private fun Nom(poi: Poi, fontSp: Int, onOpenWeb: (String) -> Unit, onPhoto: Boolean) {
    val url = poi.webUrl
    // Sans nom, la categorie en tient lieu : une fontaine, des toilettes ou une aire de pique-nique n'en
    // portent presque jamais dans OpenStreetMap, et ce sont justement les lieux qu'on cherche. Un titre
    // vide laisserait l'infobulle s'ouvrir sur rien.
    val nom = poi.label.ifBlank { stringResource(poiCategoryNameRes(poi.category)) }
    Text(
        nom,
        fontSize = fontSp.sp, fontWeight = FontWeight.Bold,
        color = if (onPhoto) Color.Black else MaterialTheme.colorScheme.onSurface,
        maxLines = 2, overflow = TextOverflow.Ellipsis,
        textDecoration = if (url != null) TextDecoration.Underline else null,
        modifier = (if (url != null) Modifier.clickable { onOpenWeb(url) } else Modifier).then(
            if (onPhoto) Modifier.background(Color.White.copy(alpha = 0.85f), MaterialTheme.shapes.extraSmall)
                .padding(horizontal = 6.dp, vertical = 2.dp)
            else Modifier.padding(vertical = 2.dp),
        ),
    )
}

/**
 * Le lien vers la fiche Google Maps du lieu : son "G", a l'autre bout de la ligne de la categorie.
 *
 * **Ce que Google sait et que DATAtourisme ne dit pas** : les horaires du jour, le telephone, les avis, la
 * photo prise la semaine derniere. L'infobulle ne cherche pas a les reproduire - elle mene a l'endroit qui
 * les tient deja, et rend la main.
 *
 * La recherche vise le NOM et la commune plutot que les seules coordonnees : des coordonnees ouvrent une
 * epingle posee au milieu de rien, quand un nom tombe sur la fiche du lieu, avec tout ce qu'elle porte. Le
 * lieu sans nom - une fontaine, des toilettes - retombe sur ses coordonnees, faute de mieux : c'est encore
 * l'endroit exact, simplement sans fiche.
 *
 * Le "G" officiel, dans ses quatre couleurs (cf. `res/drawable/ic_google_g.xml`) : c'est la marque du
 * service vers lequel on part, et la reconnaitre est tout l'interet d'un bouton de cette taille. Pose avec
 * [Image] et non [Icon], qui le repeindrait d'une seule teinte.
 */
@Composable
private fun GoogleMapsLink(fontSp: Int, searching: Boolean, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val libelle = stringResource(R.string.poi_google_maps)
    val cible = (fontSp + 14).dp
    val dessin = (fontSp + 2).dp
    Box(
        // Decale de la moitie de sa marge interne : c'est le DESSIN du G qui doit tomber sur le bord droit
        // de la bulle - la ou s'arretent le nom et les libelles au-dessus -, non la cible tactile qui
        // l'entoure. Sans ce decalage, le pictogramme flottait a six points du bord, seul element de la
        // bulle a ne pas s'aligner sur sa marge.
        modifier.offset(x = (cible - dessin) / 2).size(cible).clip(CircleShape)
            .clickable(onClick = onOpen),
        contentAlignment = Alignment.Center,
    ) {
        if (searching) CircularProgressIndicator(Modifier.size(dessin), strokeWidth = 2.dp)
        else Image(painterResource(R.drawable.ic_google_g), libelle, Modifier.size(dessin))
    }
}

/**
 * L'URL de recherche Google Maps qui ouvre la fiche du lieu.
 *
 * La forme documentee par Google (`?api=1&query=`), la seule dont le contrat soit ecrit : les URL de carte
 * lues dans une barre d'adresse changent sans preavis. La commune accompagne TOUJOURS le nom : seul, il est
 * cherche dans le monde entier. Releve a Saillans (Drome) le 2026-12-27, "Le Baratie" ouvrait un restaurant de
 * Toulouse et "La Grande Rue" un vignoble de Bourgogne. Sans commune, les coordonnees : l'endroit exact sans
 * sa fiche vaut mieux que la fiche d'un homonyme.
 *
 * Point decimal impose pour les coordonnees, comme partout ailleurs : la virgule d'une locale francaise
 * separerait a la fois les decimales et les deux valeurs.
 */
internal fun googleMapsUrl(poi: Poi): String {
    val town = poi.city?.takeIf { it.isNotBlank() }
    val recherche = if (poi.label.isNotBlank() && town != null) "${poi.label}, $town"
        else "%.6f,%.6f".format(java.util.Locale.US, poi.lat, poi.lon)
    return "https://www.google.com/maps/search/?api=1&query=" +
        URLEncoder.encode(recherche, "UTF-8")
}

/** Ce qu'on attend la commune d'un lieu avant d'ouvrir Google Maps sur ses seules coordonnees. */
private const val TOWN_TIMEOUT_MS = 2_500L

/** Le credit de la photo, puis la source de la fiche avec sa date : la licence de DATAtourisme impose les deux. */
@Composable
private fun PoiCredits(poi: Poi, fontSp: Int) {
    if (!poi.isFromDatatourisme) return
    val source = listOfNotNull(poi.producer, DATATOURISME_NAME).joinToString(", ")
    val updatedOn = poi.updatedOn?.let(::localizedDate)
    val lines = listOfNotNull(
        poi.imageCredit?.takeIf { poi.imageUrl != null }?.let { stringResource(R.string.poi_photo_credit, it) },
        if (updatedOn == null) stringResource(R.string.poi_source, source)
        else stringResource(R.string.poi_source_dated, source, updatedOn),
    )
    Column(Modifier.padding(top = Spacing.xs)) {
        lines.forEach { line ->
            Text(line, fontSize = (fontSp - 4).sp, lineHeight = fontSp.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private const val DATATOURISME_NAME = "DATAtourisme"

/** Une date `AAAA-MM-JJ` ecrite dans la langue de l'application, null si elle est illisible. */
internal fun localizedDate(isoDate: String): String? = runCatching {
    LocalDate.parse(isoDate).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()))
}.getOrNull()

/** La couleur de la categorie, celle du marqueur. */
private fun categoryTint(poi: Poi): Color = Color(android.graphics.Color.parseColor(poiCategoryColor(poi.category)))

/** Le nom de la catégorie, au singulier, sur l'aplat de sa couleur : la même couleur que le marqueur qu'on vient de
 *  toucher, pour que l'infobulle se rattache d'un coup d'oeil au point qui l'a ouverte. */
@Composable
private fun CategoryChip(poi: Poi, fontSp: Int, modifier: Modifier = Modifier) {
    val teinte = categoryTint(poi)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(MaterialTheme.shapes.extraSmall)
            .background(teinte.copy(alpha = 0.15f))
            .padding(horizontal = 6.dp, vertical = 3.dp),
    ) {
        Icon(painterResource(poiIcon(poi.category)), null, Modifier.size((fontSp - 2).dp), tint = teinte)
        Spacer(Modifier.width(4.dp))
        Text(
            stringResource(poiCategoryNameRes(poi.category)),
            fontSize = (fontSp - 3).sp, color = teinte, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

