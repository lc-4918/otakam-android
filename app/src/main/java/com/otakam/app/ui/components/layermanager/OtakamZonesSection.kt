package com.otakam.app.ui.components.layermanager

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.otakam.app.R
import com.otakam.app.map.offline.TileMath
import java.text.DateFormat
import java.util.Date

/** Une zone hors ligne du fond Otakam, telle que la liste la montre. */
internal data class OtakamZoneItem(
    val id: String,
    val name: String,
    val bytes: Long,
    /** Faux apres la fin du droit : la zone reste, verrouillee. */
    val readable: Boolean,
    val validUntilMs: Long,
)

internal object OtakamZoneTags {
    const val Section = "otakam_zones"
    fun row(id: String) = "otakam_zone_$id"
    fun delete(id: String) = "otakam_zone_delete_$id"
    const val ConfirmDelete = "otakam_zone_confirm_delete"
}

/**
 * Les zones hors ligne du fond Otakam (TL-16), en tete des cartes hors ligne.
 *
 * Ce ne sont pas des cartes a choisir : le fond Otakam les lit de lui-meme, a la place du reseau. D'ou une
 * liste a part, qui dit ce que chaque zone occupe et jusqu'a quand elle se lit. Apres la fin du droit, une zone
 * reste sur le telephone, verrouillee, et se rouvre si le droit revient ; elle peut s'effacer pour faire de la
 * place (decisions du 2026-12-14).
 */
@Composable
internal fun OtakamZonesSection(zones: List<OtakamZoneItem>, onDelete: (String) -> Unit, modifier: Modifier = Modifier) {
    val palette = LocalLayerPanelPalette.current
    var deleting by remember { mutableStateOf<OtakamZoneItem?>(null) }
    Column(modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp).testTag(OtakamZoneTags.Section)) {
        val used = TileMath.formatSize(zones.sumOf { it.bytes })
        Text(
            stringResource(R.string.otakam_zones_title, used),
            style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = palette.content,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        zones.forEach { zone ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 2.dp).testTag(OtakamZoneTags.row(zone.id)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!zone.readable) {
                    Icon(Icons.Outlined.Lock, null, Modifier.size(16.dp), tint = palette.inactiveContent)
                }
                Column(Modifier.weight(1f)) {
                    Text(zone.name, style = MaterialTheme.typography.bodyMedium, color = palette.content,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val size = TileMath.formatSize(zone.bytes)
                    Text(
                        if (zone.readable) {
                            stringResource(R.string.otakam_zone_readable_until, size,
                                DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(zone.validUntilMs)))
                        } else {
                            stringResource(R.string.otakam_zone_locked, size)
                        },
                        style = MaterialTheme.typography.bodySmall, color = palette.inactiveContent,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                }
                IconButton(onClick = { deleting = zone }, modifier = Modifier.size(36.dp).testTag(OtakamZoneTags.delete(zone.id))) {
                    Icon(Icons.Outlined.Delete, stringResource(R.string.otakam_zone_delete), Modifier.size(20.dp),
                        tint = palette.content)
                }
            }
        }
    }
    deleting?.let { zone ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.otakam_zone_delete_title, zone.name)) },
            text = { Text(stringResource(R.string.otakam_zone_delete_text, TileMath.formatSize(zone.bytes))) },
            confirmButton = {
                Button(onClick = { onDelete(zone.id); deleting = null }, modifier = Modifier.testTag(OtakamZoneTags.ConfirmDelete)) {
                    Text(stringResource(R.string.otakam_zone_delete))
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { deleting = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}
