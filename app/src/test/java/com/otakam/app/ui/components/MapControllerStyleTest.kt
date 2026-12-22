package com.otakam.app.ui.components

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.maplibre.android.maps.Style
import org.robolectric.RobolectricTestRunner
import java.lang.reflect.Proxy

/**
 * Un style en cours de chargement, ou vide par la fermeture de la carte, ne se laisse pas interroger : MapLibre
 * leve une IllegalStateException, et la mesure plantait l'application en retirant son surlignage a ce moment.
 */
@RunWith(RobolectricTestRunner::class)
class MapControllerStyleTest {

    /** Un vrai [Style], bati sur une carte native qui ne fait rien : son constructeur est reserve a MapLibre. */
    private fun loadingStyle(): Style {
        val nativeMapClass = Class.forName("org.maplibre.android.maps.NativeMap")
        val nativeMap = Proxy.newProxyInstance(nativeMapClass.classLoader, arrayOf(nativeMapClass)) { _, method, _ ->
            when (method.returnType) {
                Boolean::class.javaPrimitiveType -> false
                Int::class.javaPrimitiveType -> 0
                Long::class.javaPrimitiveType -> 0L
                Float::class.javaPrimitiveType -> 0f
                Double::class.javaPrimitiveType -> 0.0
                List::class.java -> emptyList<Any>()
                else -> null
            }
        }
        return Style.Builder::class.java.getDeclaredMethod("build", nativeMapClass)
            .apply { isAccessible = true }.invoke(Style.Builder(), nativeMap) as Style
    }

    private fun Style.call(methodName: String) {
        Style::class.java.getDeclaredMethod(methodName).apply { isAccessible = true }.invoke(this)
    }

    private fun MapController.removeEverything() {
        setRouteHighlight(emptyList(), key = "measure")
        clearCursor()
        setLayers(emptyList(), 40f)
    }

    @Test fun `un style en chargement ne se demande pas`() {
        val controller = MapController()
        controller.style = loadingStyle()
        assertNull(controller.style)
        controller.removeEverything()
    }

    @Test fun `un style charge sert, puis plus rien apres la fermeture de la carte`() {
        val controller = MapController()
        val style = loadingStyle()
        controller.style = style
        style.call("onDidFinishLoadingStyle")
        assertNotNull(controller.style)
        style.call("clear")
        assertNull(controller.style)
        controller.removeEverything()
    }
}
