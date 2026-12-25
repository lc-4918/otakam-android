package com.otakam.app.ui.onboarding

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.otakam.app.R
import com.otakam.app.account.Account
import com.otakam.app.account.AccountSession
import com.otakam.app.account.AccountState
import com.otakam.app.account.ExternalBrowser
import com.otakam.app.ui.premium.PremiumFeature
import com.otakam.app.ui.premium.PremiumOfferHost
import com.otakam.app.ui.premium.rememberPremiumGate
import com.otakam.app.ui.account.ProfileHeader
import com.otakam.app.ui.account.SignInDialog
import com.otakam.app.ui.account.providerLabel
import com.otakam.app.ui.account.rememberBasemapAccess
import com.otakam.app.ui.account.signInErrorText
import com.otakam.app.ui.premium.rememberPremiumStatus
import com.otakam.app.ui.theme.BrandName
import com.otakam.app.ui.theme.OtakamDark
import com.otakam.app.ui.theme.brandedText
import com.otakam.app.ui.tour.GuidedTour
import com.otakam.app.ui.tour.TourStartContent
import kotlinx.coroutines.launch

/** Les pages de l'accueil : le compte, les boutons de la carte, puis les visites guidees. */
internal enum class OnboardingPage { ACCOUNT, BUTTONS, TOURS }

private const val GoogleProvider = "google"

/**
 * L'accueil du premier lancement (maquette docs/test-onboarding.html, variante A bis choisie par Luc le
 * 2026-12-22) : le compte sur la crete en plein ecran, les boutons masques de la carte, puis "Par ou commencer ?"
 * avec les visites guidees.
 *
 * Il se montre A LA PLACE de la carte et non par-dessus : elle demande l'autorisation de localisation des son
 * ouverture, et la question tomberait au milieu de l'accueil.
 *
 * Un utilisateur connecte passe aussi par la page du compte : sa carte de profil y remplace le formulaire.
 *
 * @param showsButtonsPage faux pour une application deja utilisee : le compte mene droit aux visites.
 * @param shownButtons les boutons facultatifs allumes dans les reglages.
 * @param onButtonsChosen le choix de la page des boutons, a ecrire dans les reglages.
 * @param onOpenMap l'accueil est fini : la carte s'ouvre.
 */
@Composable
internal fun OnboardingScreen(
    session: AccountSession?,
    showsButtonsPage: Boolean,
    completedTours: Set<GuidedTour>,
    shownButtons: Set<OptionalMapButton>,
    onButtonsChosen: (Set<OptionalMapButton>) -> Unit,
    onChooseTour: (GuidedTour) -> Unit,
    onAllTours: () -> Unit,
    onOpenMap: () -> Unit,
) {
    var page by rememberSaveable { mutableStateOf(OnboardingPage.ACCOUNT) }
    var signInOpen by rememberSaveable { mutableStateOf(false) }
    var error by rememberSaveable { mutableStateOf<Int?>(null) }
    // Null tant que rien n'est touche : la page montre alors les reglages. Rien ne s'ecrit avant "Continuer".
    var chosenButtons by rememberSaveable { mutableStateOf<ArrayList<OptionalMapButton>?>(null) }
    val premiumGate = rememberPremiumGate()

    val accountState = session?.state?.collectAsState()?.value
    val account = (accountState as? AccountState.SignedIn)?.account
    val signedIn = account != null
    // La page du compte reste affichee : sa carte de profil confirme la connexion.
    LaunchedEffect(signedIn) { if (signedIn) signInOpen = false }
    val pageAfterAccount = if (showsButtonsPage) OnboardingPage.BUTTONS else OnboardingPage.TOURS
    // Le retour de Google. Suivi d'ici et non de la page du compte : la session s'ouvre un instant avant que
    // l'issue ne soit publiee, et une issue que personne ne lit fermerait la prochaine fenetre de connexion.
    val externalOutcome = session?.externalOutcome?.collectAsState()?.value
    LaunchedEffect(externalOutcome, signInOpen) {
        if (externalOutcome == null || signInOpen) return@LaunchedEffect
        session.consumeExternalOutcome()
        error = signInErrorText(externalOutcome)
    }

    LightSystemBarIcons(onDarkBottom = page == OnboardingPage.ACCOUNT)
    when (page) {
        OnboardingPage.ACCOUNT -> AccountPage(
            session = session, account = account, message = error, onMessage = { error = it },
            onSignIn = { error = null; signInOpen = true },
            onContinue = { page = pageAfterAccount },
        )
        OnboardingPage.BUTTONS -> {
            BackHandler { page = OnboardingPage.ACCOUNT }
            val shown = chosenButtons?.toSet() ?: shownButtons
            val poiButton = OptionalMapButton.POINTS_OF_INTEREST
            ButtonsPage(shown, onChange = { buttons ->
                // Les points d'interet sont premium : les allumer propose l'essai (Luc, 2026-12-25).
                if (poiButton in buttons && poiButton !in shown) {
                    premiumGate.require(PremiumFeature.POI) { chosenButtons = ArrayList(buttons) }
                } else {
                    chosenButtons = ArrayList(buttons)
                }
            }, onContinue = {
                onButtonsChosen(shown)
                page = OnboardingPage.TOURS
            })
            PremiumOfferHost(premiumGate, onProfile = { page = OnboardingPage.ACCOUNT }, session = session)
        }
        OnboardingPage.TOURS -> {
            BackHandler { page = if (showsButtonsPage) OnboardingPage.BUTTONS else OnboardingPage.ACCOUNT }
            ToursPage(completedTours, onChooseTour, onAllTours, onOpenMap)
        }
    }
    if (signInOpen && session != null) SignInDialog(session, onDismiss = { signInOpen = false })
}

/**
 * Les icones du systeme, claires sur les photos ; en bas, elles suivent la page. L'aspect d'avant revient quand
 * l'accueil se ferme, et la carte pose alors le sien (cf. StatusBarAppearanceEffect).
 */
@Composable
private fun LightSystemBarIcons(onDarkBottom: Boolean) {
    val view = LocalView.current
    val darkNavigationIcons = !onDarkBottom && MaterialTheme.colorScheme.surface.luminance() > 0.5f
    DisposableEffect(view, darkNavigationIcons) {
        val window = (view.context as? Activity)?.window ?: return@DisposableEffect onDispose { }
        val bars = WindowCompat.getInsetsController(window, view)
        val statusBefore = bars.isAppearanceLightStatusBars
        val navigationBefore = bars.isAppearanceLightNavigationBars
        bars.isAppearanceLightStatusBars = false
        bars.isAppearanceLightNavigationBars = darkNavigationIcons
        onDispose {
            bars.isAppearanceLightStatusBars = statusBefore
            bars.isAppearanceLightNavigationBars = navigationBefore
        }
    }
}

/*
 * La crete, au cadrage regle par Luc sur la maquette (zoom 143, x 18, y 100). La photo livree est deja coupee de son
 * ciel et de sa droite : elle remplit l'ecran sans zoom, et ce biais retrouve le meme bord gauche.
 */
private val RidgeAlignment = BiasAlignment(horizontalBias = -0.346f, verticalBias = 1f)

private val VeilColor = Color(0xFF0D1408)
private const val VeilAlpha = 0.82f

/** Ou commence le voile et ou il est plein, en parts de la hauteur, pour un texte qui commence a [textTop]. */
internal fun veilRange(textTop: Float): Pair<Float, Float> {
    val start = (textTop - 0.14f).coerceIn(0f, 0.9f)
    return start to (textTop + 0.10f).coerceIn(start + 0.01f, 0.99f)
}

/** La page du compte. Toujours sur sa photo assombrie : ses couleurs sont celles du theme sombre, quel que soit le theme. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountPage(
    session: AccountSession?,
    account: Account?,
    @StringRes message: Int?,
    onMessage: (Int?) -> Unit,
    onSignIn: () -> Unit,
    onContinue: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }

    fun open(address: String): Boolean = ExternalBrowser.open(context, address).also { opened ->
        if (!opened) onMessage(R.string.account_error_no_browser)
    }

    fun continueWithGoogle() {
        if (busy || session == null) return
        busy = true
        onMessage(null)
        scope.launch {
            // Le serveur d'abord : sans reseau, le navigateur n'ouvrirait qu'une page d'erreur.
            val offered = GoogleProvider in session.providers()
            busy = false
            if (offered) open(session.beginExternalSignIn(GoogleProvider)) else onMessage(R.string.account_error_external)
        }
    }

    // L'inscription se fait sur le site ; au retour, la page dit comment finir.
    fun register() {
        if (session != null && open(session.sitePage("/account/register"))) onMessage(R.string.onboarding_register_next)
    }

    var contentHeight by remember { mutableIntStateOf(0) }
    MaterialTheme(colorScheme = OtakamDark, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        val scheme = MaterialTheme.colorScheme
        BoxWithConstraints(Modifier.fillMaxSize().background(VeilColor).testTag("onboarding_account")) {
            val screenHeight = maxHeight
            Image(
                painterResource(R.drawable.onboarding_ridge), null, Modifier.fillMaxSize(),
                alignment = RidgeAlignment, contentScale = ContentScale.Crop,
            )
            // Le voile suit la hauteur du texte : une grande police le fait monter, et la lecture ne depend pas de la photo.
            Box(Modifier.fillMaxSize().drawBehind {
                drawRect(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.27f), 0.14f to Color.Transparent))
                val (start, full) = veilRange(1f - (contentHeight / size.height).coerceAtMost(1f))
                drawRect(Brush.verticalGradient(
                    start to VeilColor.copy(alpha = 0f), full to VeilColor.copy(alpha = VeilAlpha), 1f to VeilColor.copy(alpha = 0.94f),
                ))
            })
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).heightIn(min = screenHeight),
                verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    Modifier.onSizeChanged { contentHeight = it.height }.widthIn(max = 480.dp).fillMaxWidth()
                        .statusBarsPadding().navigationBarsPadding().padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(painterResource(R.drawable.ic_otakam_logo), null, Modifier.size(40.dp), tint = scheme.onSurface)
                        Text(brandedText(BrandName), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    }
                    Text(stringResource(R.string.onboarding_title), Modifier.semantics { heading() },
                        style = MaterialTheme.typography.displaySmall.copy(lineBreak = LineBreak.Heading), color = Color.White)
                    if (account != null) SignedInCard(account, onContinue)
                    else {
                        AccountBenefits.forEach { benefit ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Filled.Check, null, Modifier.padding(top = 2.dp).size(20.dp), tint = scheme.onSurface)
                                Text(stringResource(benefit), style = MaterialTheme.typography.bodyLarge, color = Color.White)
                            }
                        }
                        if (message != null) Text(
                            stringResource(message), Modifier.testTag("onboarding_message").semantics { liveRegion = LiveRegionMode.Polite },
                            style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface,
                        )
                        Button(
                            onClick = ::continueWithGoogle, enabled = !busy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = scheme.onPrimaryContainer, contentColor = scheme.onPrimary,
                                disabledContainerColor = scheme.onPrimaryContainer, disabledContentColor = scheme.onPrimary,
                            ),
                            modifier = Modifier.padding(top = 10.dp).fillMaxWidth().heightIn(min = 52.dp).testTag("onboarding_google"),
                        ) {
                            // Le G de Google garde ses couleurs : il lui faut un fond blanc.
                            Box(Modifier.size(28.dp).background(Color.White, CircleShape), contentAlignment = Alignment.Center) {
                                if (busy) CircularProgressIndicator(Modifier.size(20.dp), color = scheme.onPrimary, strokeWidth = 2.dp)
                                else Image(painterResource(R.drawable.ic_google_g), null, Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(stringResource(R.string.account_continue_with, providerLabel(GoogleProvider)),
                                style = MaterialTheme.typography.titleMedium)
                        }
                        OutlinedButton(
                            onClick = ::register, border = BorderStroke(1.dp, Color.White),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("onboarding_register"),
                        ) { Text(stringResource(R.string.account_create), style = MaterialTheme.typography.titleMedium) }
                        // Deux textes longs dans certaines langues : ils passent l'un sous l'autre plutot que de se couper.
                        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            val linkColors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                            TextButton(onClick = onSignIn, colors = linkColors, modifier = Modifier.testTag("onboarding_sign_in")) {
                                Text(stringResource(R.string.onboarding_have_account))
                            }
                            TextButton(onClick = onContinue, colors = linkColors, modifier = Modifier.testTag("onboarding_skip")) {
                                Text(stringResource(R.string.onboarding_skip))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A la place du formulaire, l'en-tete de l'onglet Profil en carte, et de quoi continuer (demande de Luc, 2026-12-23). */
@Composable
private fun SignedInCard(account: Account, onContinue: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val premium = rememberPremiumStatus().premium
    val premiumUntilMs = rememberBasemapAccess()?.state?.collectAsState()?.value?.untilMs
    Surface(
        Modifier.padding(top = 10.dp).fillMaxWidth().testTag("onboarding_signed_in"),
        shape = MaterialTheme.shapes.large, color = scheme.surfaceContainer,
    ) {
        Column {
            ProfileHeader(account, premium, premiumUntilMs, onEditUsername = null)
            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = scheme.onPrimaryContainer, contentColor = scheme.onPrimary),
                modifier = Modifier.padding(16.dp).fillMaxWidth().heightIn(min = 52.dp).testTag("onboarding_account_continue"),
            ) { Text(stringResource(R.string.action_continue), style = MaterialTheme.typography.titleMedium) }
        }
    }
}

/** Ce qu'apporte le compte : gratuit, le site pour planifier, l'essai de 7 jours (Luc, 2026-12-22). */
private val AccountBenefits = listOf(
    R.string.onboarding_account_text, R.string.onboarding_account_site, R.string.onboarding_account_trial,
)

/** La page des visites : la vallee en bandeau, l'essentiel des visites, et la carte toujours a un geste. */
@Composable
private fun ToursPage(completed: Set<GuidedTour>, onChoose: (GuidedTour) -> Unit, onAllTours: () -> Unit, onOpenMap: () -> Unit) {
    // Une Surface, et non un simple fond : elle donne aussi leur couleur aux textes du theme sombre.
    Surface(Modifier.fillMaxSize().testTag("onboarding_tours"), color = MaterialTheme.colorScheme.surface) {
        BoxWithConstraints {
            val photoHeight = (maxHeight * 0.27f).coerceAtMost(280.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TourStartContent(
                    completed, onChoose, onAllTours, photoHeight = photoHeight,
                    rowColor = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = onOpenMap,
                    modifier = Modifier.navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp).widthIn(max = 480.dp)
                        .fillMaxWidth().heightIn(min = 52.dp).testTag("onboarding_open_map"),
                ) { Text(stringResource(R.string.onboarding_open_map), style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}
