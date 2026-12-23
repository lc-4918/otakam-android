package com.otakam.app.ui.settings

/** Les langues de l'aide en ligne : un dossier chacune (cf. docs/help et tools/help/build.py). */
internal val HelpLanguages = listOf("fr", "en", "es", "de", "it")

/**
 * L'adresse de l'aide dans la langue de l'application.
 *
 * L'aide n'est pas ecrite dans toutes les langues de l'application : le catalan et le basque ouvrent l'espagnol,
 * lu par ceux qui les parlent, et le reste ouvre l'anglais.
 */
internal fun helpUrl(language: String): String {
    val written = when (language) {
        in HelpLanguages -> language
        "ca", "eu" -> "es"
        else -> "en"
    }
    return "https://otakam.com/help/android/$written/"
}
