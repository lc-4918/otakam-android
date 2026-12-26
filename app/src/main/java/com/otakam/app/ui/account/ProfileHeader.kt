package com.otakam.app.ui.account

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.otakam.app.R
import com.otakam.app.account.Account
import com.otakam.app.account.ProfileImages
import com.otakam.app.ui.premium.PremiumBadge
import coil3.compose.AsyncImage
import java.io.File
import java.text.DateFormat
import java.util.Date

/** Le cadrage retenu par Luc sur la maquette (x 50, y 68), rapporte a l'image, deja rognee en haut et en bas. */
private val LakeAlignment = BiasAlignment(horizontalBias = 0f, verticalBias = 0.02f)

private val HeaderHeight = 190.dp
private val VeilColor = Color(0xFF0A1004)
private const val VeilAlpha = 0.44f

/** Le voile du bas de la photo : le nom reste lisible, le sommet et le ciel restent intacts. */
private val PhotoVeil = Brush.verticalGradient(
    0.2f to VeilColor.copy(alpha = 0f),
    0.55f to VeilColor.copy(alpha = VeilAlpha * 0.55f),
    1f to VeilColor.copy(alpha = VeilAlpha),
)

/** Une photo choisie peut etre toute blanche (neige, ciel) : son voile couvre plus haut et plus fort. */
private val ChosenPhotoVeil = Brush.verticalGradient(
    0f to VeilColor.copy(alpha = 0.1f),
    0.5f to VeilColor.copy(alpha = 0.45f),
    1f to VeilColor.copy(alpha = 0.65f),
)

internal val PhotoTextShadow = Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 2f), blurRadius = 6f)

/**
 * La tete de l'onglet Profil : la photo en bandeau sous les onglets, l'initiale et le pseudonyme dessus, et
 * la puce doree d'un compte premium, avec sa fin s'il en a une (maquette docs/test-profil.html, choix de Luc du
 * 2026-12-22). Le bouton en haut a droite, ou toucher le pseudonyme, ouvre la personnalisation : pseudonyme, photo
 * de profil et image de fond. Le bandeau grandit avec la police du telephone plutot que de couper le texte.
 *
 * @param onCustomize null pour un profil qui ne se change pas d'ici (accueil du premier lancement).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileHeader(
    account: Account, premium: Boolean, premiumUntilMs: Long?, onCustomize: (() -> Unit)?,
    images: ProfileImages = rememberProfileImages(account),
) {
    val typography = MaterialTheme.typography
    Box(Modifier.fillMaxWidth().heightIn(min = HeaderHeight).testTag("profile_header"), contentAlignment = Alignment.BottomStart) {
        ProfileCover(images.cover, Modifier.matchParentSize())
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ProfileAvatar(account, images.avatar)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    Modifier.clip(RoundedCornerShape(8.dp))
                        .then(if (onCustomize == null) Modifier else Modifier.clickable(
                            onClickLabel = stringResource(R.string.profile_customize_title), role = Role.Button, onClick = onCustomize,
                        ))
                        .heightIn(min = 48.dp).testTag("profile_header_name"),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        account.username, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = typography.headlineSmall.copy(shadow = PhotoTextShadow),
                    )
                }
                if (premium) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        PremiumBadge()
                        if (premiumUntilMs != null) {
                            Text(
                                stringResource(R.string.profile_premium_until,
                                    DateFormat.getDateInstance(DateFormat.LONG).format(Date(premiumUntilMs))),
                                color = Color.White, style = typography.bodySmall.copy(shadow = PhotoTextShadow),
                                modifier = Modifier.align(Alignment.CenterVertically).testTag("profile_premium_until"),
                            )
                        }
                    }
                }
            }
        }
        if (onCustomize != null) {
            IconButton(onCustomize, Modifier.align(Alignment.TopEnd).padding(4.dp).testTag("profile_customize")) {
                Box(Modifier.size(36.dp).background(VeilColor.copy(alpha = 0.55f), CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Palette, stringResource(R.string.profile_customize_title), Modifier.size(20.dp), tint = Color.White)
                }
            }
        }
    }
}

/** L'image de fond choisie, ou le lac, sous le voile qui garde le nom lisible. */
@Composable
internal fun ProfileCover(cover: File?, modifier: Modifier = Modifier) {
    Box(modifier.background(VeilColor)) {
        if (cover == null) {
            Image(
                painterResource(R.drawable.profile_turquoise_lake), null, Modifier.matchParentSize(),
                alignment = LakeAlignment, contentScale = ContentScale.Crop,
            )
        } else {
            AsyncImage(cover, null, Modifier.matchParentSize().testTag("profile_cover_image"), contentScale = ContentScale.Crop)
        }
        Box(Modifier.matchParentSize().background(if (cover == null) PhotoVeil else ChosenPhotoVeil))
    }
}

/** La photo de profil cerclee de blanc, ou l'initiale du pseudonyme. */
@Composable
internal fun ProfileAvatar(account: Account, avatar: File?) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.size(60.dp).border(2.dp, Color.White, CircleShape).padding(2.dp)
            .clip(CircleShape).background(scheme.primary),
        contentAlignment = Alignment.Center,
    ) {
        if (avatar == null) {
            Text(accountInitial(account), color = scheme.onPrimary, style = MaterialTheme.typography.headlineMedium)
        } else {
            AsyncImage(avatar, null, Modifier.matchParentSize().testTag("profile_avatar_image"), contentScale = ContentScale.Crop)
        }
    }
}
