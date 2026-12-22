package com.otakam.app.data.publication

import com.otakam.app.data.db.LayerDao
import com.otakam.app.data.db.LayerEntity
import com.otakam.app.data.sync.SyncLayerFiles
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

/** Ce que la fenetre de publication demande : les champs que l'auteur a pu changer. */
data class PublicationDraft(
    val name: String,
    val description: String,
    val discipline: PublicationDiscipline,
    val licenseAccepted: Boolean,
)

/** Le sort d'une publication, d'une mise a jour ou d'un retrait. */
sealed interface PublicationOutcome {
    /** Publiee ou mise a jour : [pageUrl], sa page publique. */
    data class Published(val pageUrl: String?) : PublicationOutcome
    data object Withdrawn : PublicationOutcome
    /** La publication n'existe plus sur le site (retiree ailleurs, masquee) : la couche l'oublie. */
    data object Gone : PublicationOutcome
    /** Le serveur a refuse, avec son code stable ("outside_coverage", "daily_limit"...). */
    data class Refused(val code: String?) : PublicationOutcome
    data object NoLine : PublicationOutcome
    data object SignedOut : PublicationOutcome
    data object Offline : PublicationOutcome
}

/**
 * Publier une couche sur otakam.com, la mettre a jour, la retirer, et retenir l'identifiant de sa
 * publication dans la couche (colonne locale, base 105).
 *
 * [token] : la session du compte, null hors connexion. Le droit (premium, sans essai) se verifie avant, dans
 * l'ecran (PremiumFeature.PUBLISH), et le serveur le verifie encore (402 subscription_required).
 */
class LayerPublisher(
    private val api: PublicationApi,
    private val layers: LayerDao,
    private val files: SyncLayerFiles,
    private val token: () -> String?,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun publish(layer: LayerEntity, draft: PublicationDraft): PublicationOutcome =
        send(layer, draft) { session, request ->
            val existing = layer.publicationId
            if (existing == null) api.publish(session, request) else api.update(session, existing, request)
        }

    suspend fun withdraw(layer: LayerEntity): PublicationOutcome = withContext(io) {
        val id = layer.publicationId ?: return@withContext PublicationOutcome.Withdrawn
        val session = token() ?: return@withContext PublicationOutcome.SignedOut
        try {
            api.withdraw(session, id)
            layers.setPublicationId(layer.id, null)
            PublicationOutcome.Withdrawn
        } catch (refused: PublicationRefusedException) {
            forgetIfGone(layer, refused) ?: PublicationOutcome.Refused(refused.code)
        } catch (_: IOException) {
            PublicationOutcome.Offline
        }
    }

    private suspend fun send(
        layer: LayerEntity, draft: PublicationDraft,
        call: (String, PublishRequest) -> PublicationView,
    ): PublicationOutcome = withContext(io) {
        val session = token() ?: return@withContext PublicationOutcome.SignedOut
        val geoJson = files.readLayerGeoJson(layer) ?: return@withContext PublicationOutcome.NoLine
        val document = runCatching { PublicationDocument.linesOnly(geoJson) }.getOrNull()
            ?: return@withContext PublicationOutcome.NoLine
        val request = PublishRequest(
            name = draft.name.trim(), description = draft.description.trim(),
            discipline = draft.discipline.name, document = document, sourceNodeId = layer.uuid,
            licenseAccepted = draft.licenseAccepted,
        )
        try {
            val view = call(session, request)
            layers.setPublicationId(layer.id, view.id)
            PublicationOutcome.Published(view.pageUrl)
        } catch (refused: PublicationRefusedException) {
            forgetIfGone(layer, refused) ?: PublicationOutcome.Refused(refused.code)
        } catch (_: IOException) {
            PublicationOutcome.Offline
        }
    }

    /** Une publication que le site ne connait plus, ou qui a ete retiree : la couche l'oublie. */
    private suspend fun forgetIfGone(layer: LayerEntity, refused: PublicationRefusedException): PublicationOutcome? {
        val gone = layer.publicationId != null &&
            (refused.code == "publication_not_found" || refused.code == "withdrawn")
        if (!gone) return null
        layers.setPublicationId(layer.id, null)
        return PublicationOutcome.Gone
    }
}
