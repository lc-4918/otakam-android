package com.otakam.app.ui.tour

import android.content.Context
import androidx.core.content.edit
import com.otakam.app.R
import com.otakam.app.basemap.OtakamBasemap
import com.otakam.app.data.db.CompositeEntity
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.data.db.ProviderEntity
import com.otakam.app.data.repo.LocalImagePath
import com.otakam.app.data.repo.OtakamRepository
import com.otakam.app.domain.model.PointFeature
import com.otakam.app.domain.model.PropValue
import com.otakam.app.domain.model.Sample
import com.otakam.app.domain.model.TrackPoint
import com.otakam.app.routing.RouteOutcome
import com.otakam.app.ui.planner.StepTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** La trace d'exemple d'une visite, telle qu'elle est dans la bibliotheque : sa couche, son waypoint, son profil. */
class DemoTrack(val layer: LayerEntity, val waypoint: PointFeature, val samples: List<Sample>)

/** Le GPX de la trace d'exemple : le parcours de la visite du calcul d'itineraire, et un point d'eau. */
internal object DemoTrackGpx {
    /** Des noms propres : ils ne se traduisent pas. */
    const val NAME = "Annecy - Faverges"
    private const val WAYPOINT_LINK = "https://www.openstreetmap.org"

    fun points(route: DemoRoute): List<TrackPoint> {
        val stops = listOf(DemoPlace.ANNECY, DemoPlace.TALLOIRES, DemoPlace.DOUSSARD, DemoPlace.FAVERGES)
        return (route.route(stops.map { StepTarget.Place(it.place) }) as RouteOutcome.Done).result.points
    }

    fun write(points: List<TrackPoint>, waypointName: String, waypointText: String, photoPath: String): String = buildString {
        // Au tiers du parcours : sur la trace, et loin de ses bouts.
        val stop = points[points.size / 3]
        append("""<?xml version="1.0" encoding="UTF-8"?><gpx version="1.1" creator="Otakam" xmlns="http://www.topografix.com/GPX/1/1">""")
        append("<metadata><name>").append(NAME).append("</name></metadata>")
        // Son altitude aussi : sans elle, l'import la demandait a l'IGN, et la visite attendait la reponse.
        append("""<wpt lat="${stop.lat}" lon="${stop.lon}"><ele>${stop.ele}</ele><name>""").append(escaped(waypointName)).append("</name>")
        append("<desc>").append(escaped(waypointText)).append("</desc>")
        // L'import ne garde d'un <link> que les photos : une adresse seule dans le commentaire devient un lien.
        append("<cmt>").append(WAYPOINT_LINK).append("</cmt>")
        append("<photo>").append(escaped(photoPath)).append("</photo></wpt>")
        append("<trk><name>").append(NAME).append("</name><trkseg>")
        points.forEach { append("""<trkpt lat="${it.lat}" lon="${it.lon}"><ele>${it.ele}</ele></trkpt>""") }
        append("</trkseg></trk></gpx>")
    }

    private fun escaped(text: String) = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
}

/**
 * Range la trace d'exemple dans la bibliotheque le temps d'une visite, et l'en retire.
 *
 * Une vraie couche, pour que le menu, le profil et l'infobulle soient les vrais ; `localOnly`, elle ne part
 * jamais au compte. Son identifiant est garde : l'application fermee en pleine visite, la trace restee la est
 * retiree au lancement suivant.
 */
class DemoTrackStore(private val context: Context, private val repository: OtakamRepository) {
    private val mutex = Mutex()
    private val preferences get() = context.getSharedPreferences("guided_tour_demo", Context.MODE_PRIVATE)

    /** La trace d'exemple, importee si elle n'y est pas, en tete de la bibliotheque. */
    suspend fun obtain(route: DemoRoute): DemoTrack = mutex.withLock {
        withContext(Dispatchers.IO) {
            val layer = existing() ?: importTrack(route)
            DemoTrack(layer, repository.loadLayer(layer).features.first(), repository.loadProfiles(layer).first().samples)
        }
    }

    /** La trace d'exemple retiree en entier, meme si l'ecran qui le demande disparait entre-temps. */
    suspend fun remove() = withContext(NonCancellable + Dispatchers.IO) {
        mutex.withLock {
            if (!preferences.contains(KEY_LAYER)) return@withLock
            existing()?.let { layer ->
                // La photo du waypoint est une copie faite a l'import : elle part avec la couche.
                repository.loadLayer(layer).features.flatMap { it.props.values }.filterIsInstance<PropValue.Image>()
                    .forEach { File(LocalImagePath.resolve(it.path)).delete() }
                repository.deleteLayer(layer)
            }
            preferences.edit(commit = true) { remove(KEY_LAYER) }
        }
    }

    private suspend fun existing(): LayerEntity? =
        preferences.getLong(KEY_LAYER, -1L).takeIf { it >= 0 }?.let { repository.layers.byId(it) }

    private suspend fun importTrack(route: DemoRoute): LayerEntity {
        val photo = File(context.cacheDir, PHOTO_NAME)
        try {
            context.assets.open("demo/$PHOTO_NAME").use { input -> photo.outputStream().use { input.copyTo(it) } }
            val gpx = DemoTrackGpx.write(
                DemoTrackGpx.points(route), context.getString(R.string.tour_demo_waypoint_name),
                context.getString(R.string.tour_demo_waypoint_text), photo.path,
            )
            val id = repository.importLayer(gpx.toByteArray(), "${DemoTrackGpx.NAME}.gpx", null, localOnly = true).layerId
            preferences.edit(commit = true) { putLong(KEY_LAYER, id) }
            repository.library.placeAt("layer", id, null, 0)
            return repository.layers.byId(id) ?: error("demo track not found after import")
        } finally {
            photo.delete()
        }
    }

    private companion object {
        const val KEY_LAYER = "layer_id"
        const val PHOTO_NAME = "eau-potable.jpg"
    }
}

/** Les cartes d'exemple que le gestionnaire de couches montre pendant une visite. Elles ne sont jamais ecrites. */
internal object DemoMaps {
    private const val AREA_ID = "tour_downloaded_area"

    /** Une carte hybride faite de deux cartes livrees : une couche transparente sur un fond a tuiles image. */
    fun hybrid(providers: List<ProviderEntity>, name: String): CompositeEntity {
        val foreground = providers.firstOrNull { it.id == "af3v" } ?: providers.firstOrNull { it.transparent }
        val background = providers.firstOrNull { it.id == "osm" }
            ?: providers.firstOrNull { !it.transparent && it.type != "DEM" }
        return CompositeEntity(
            id = Long.MAX_VALUE, name = name, foregroundProviderId = foreground?.id.orEmpty(),
            backgroundProviderId = background?.id.orEmpty(), foregroundOpacity = 1f, checkedOrder = Int.MIN_VALUE,
        )
    }

    /** Une carte telechargee, en tete de la page principale. */
    fun downloadedArea(name: String) = ProviderEntity(
        id = AREA_ID, name = name, groupName = "Local", type = "MBTILES", urlTemplate = "", builtin = false,
        checkedOrder = Int.MIN_VALUE,
    )

    /** Sans fichier, la carte telechargee d'exemple n'a pas d'apercu : elle prend celui du fond Otakam. */
    fun fixedThumbnail(providerId: String) =
        if (providerId == AREA_ID) OtakamBasemap.fixedThumbnail(OtakamBasemap.PROVIDER_ID) else null
}
