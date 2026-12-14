package com.otakam.app.ui.basemap

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.otakam.app.basemap.TrialOutcome
import com.otakam.app.ui.routes.OtakamOffer
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** La page d'apercu du fond Otakam : le bouton d'essai tant qu'il est libre, puis "reserve aux comptes premium". */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr")
class OtakamOfferDialogTest {

    @get:Rule val compose = createComposeRule()

    @Test fun `un essai libre se lance depuis l apercu`() {
        var tried = 0
        compose.setContent { OtakamOfferDialog(OtakamOffer(), trialAvailable = true, onTry = { tried++ }, onDismiss = {}) }
        compose.onNodeWithText("Essayer 7 jours").assertIsDisplayed().performClick()
        assertEquals(1, tried)
        compose.onNodeWithText("Annuler").assertIsDisplayed()
    }

    @Test fun `un essai deja pris laisse seulement fermer`() {
        compose.setContent { OtakamOfferDialog(OtakamOffer(), trialAvailable = false, onTry = {}, onDismiss = {}) }
        compose.onNodeWithTag("otakam_offer_try").assertDoesNotExist()
        compose.onNodeWithText("L'essai de ce téléphone est terminé. Le fond Otakam est réservé aux comptes premium.")
            .assertIsDisplayed()
        compose.onNodeWithText("Fermer").assertIsDisplayed()
    }

    @Test fun `un essai refuse dit pourquoi`() {
        compose.setContent {
            OtakamOfferDialog(OtakamOffer(outcome = TrialOutcome.NOT_GENUINE), trialAvailable = true, onTry = {}, onDismiss = {})
        }
        compose.onNodeWithTag("otakam_offer_error").assertIsDisplayed()
        compose.onNodeWithText("L'essai demande l'application installée depuis le Play Store, sur un téléphone non modifié.")
            .assertIsDisplayed()
    }
}
