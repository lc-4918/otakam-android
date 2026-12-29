package com.otakam.app.help

import android.app.Instrumentation
import android.graphics.Bitmap
import android.graphics.Point
import android.graphics.Rect
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getAllSemanticsNodes
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.AnnotatedString
import org.json.JSONArray
import org.json.JSONObject
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import java.io.File

/** Le repere de la page cachee du gestionnaire de cartes (LayerManagerTags.HiddenPage). */
private const val HiddenPageTag = "layer_hidden_page"

/**
 * Pilote l'application de l'interieur, en temps reel : trouve un element par son repere de test ou son texte, le
 * touche pour de vrai, et photographie l'ecran entier, carte comprise.
 *
 * Pas de ComposeTestRule : elle attend que l'ecran soit au repos, ce que la carte et les animations n'offrent pas.
 */
class AppPilot(private val instrumentation: Instrumentation, private val outputDirectory: File, private val scene: String) {
    private val automation = instrumentation.uiAutomation
    private val captures = JSONObject()
    private val screen = instrumentation.targetContext.getSystemService(android.view.WindowManager::class.java)
        .maximumWindowMetrics.bounds

    // ---------- trouver ----------

    private fun <T> onMain(block: () -> T): T {
        var result: Result<T>? = null
        instrumentation.runOnMainSync { result = runCatching(block) }
        return result!!.getOrThrow()
    }

    private class Found(val node: SemanticsNode, val bounds: Rect)

    /** Tous les elements visibles, fenetre du dessus en dernier. */
    private fun nodes(): List<Found> = WindowInspector.getGlobalWindowViews().flatMap { window ->
        val roots = mutableListOf<RootForTest>()
        fun visit(view: View) {
            if (view is RootForTest) roots += view
            if (view is ViewGroup) for (index in 0 until view.childCount) visit(view.getChildAt(index))
        }
        visit(window)
        roots.flatMap { root ->
            val origin = IntArray(2)
            (root as View).getLocationOnScreen(origin)
            root.semanticsOwner.getAllSemanticsNodes(mergingEnabled = false).filterNot(::isInHiddenPage).map { node ->
                val box = node.boundsInRoot
                Found(node, Rect(
                    box.left.toInt() + origin[0], box.top.toInt() + origin[1],
                    box.right.toInt() + origin[0], box.bottom.toInt() + origin[1],
                ))
            }.filter { !it.bounds.isEmpty && Rect.intersects(it.bounds, screen) }
        }
    }

    /**
     * Le gestionnaire de cartes garde composee la page qu'il ne montre pas, avec les memes reperes de test : sans ce
     * tri, une pastille se posait sur le bouton de la page cachee.
     */
    private fun isInHiddenPage(node: SemanticsNode): Boolean =
        generateSequence(node.parent) { it.parent }.any { it.config.getOrNull(SemanticsProperties.TestTag) == HiddenPageTag }

    private fun textsOf(node: SemanticsNode): List<String> = buildList {
        node.config.getOrNull(SemanticsProperties.Text)?.forEach { add(it.text) }
        node.config.getOrNull(SemanticsProperties.ContentDescription)?.let(::addAll)
        node.config.getOrNull(SemanticsProperties.EditableText)?.let { add(it.text) }
    }

    /** [target] : un repere de test precede de `#`, sinon un texte ou une description, a l'identique. */
    private fun matches(target: String, node: SemanticsNode) =
        if (target.startsWith("#")) node.config.getOrNull(SemanticsProperties.TestTag) == target.drop(1)
        else target in textsOf(node)

    private fun find(target: String, occurrence: Int = 0): Found? = onMain {
        nodes().filter { matches(target, it.node) }.let { if (occurrence < 0) it.lastOrNull() else it.getOrNull(occurrence) }
    }

    fun shown(target: String): Boolean = find(target) != null

    fun boundsOf(target: String, occurrence: Int = 0): Rect = waitFor(target, occurrence).bounds

    /** Le texte de tout ce qui est a l'ecran : ce que dit une capture ratee. */
    fun describe(): String = onMain {
        nodes().mapNotNull { found ->
            val tag = found.node.config.getOrNull(SemanticsProperties.TestTag)
            val texts = textsOf(found.node)
            if (tag == null && texts.isEmpty()) null else "${tag?.let { "#$it " }.orEmpty()}${texts.joinToString("|")} ${found.bounds.toShortString()}"
        }.joinToString("\n")
    }

    private fun waitFor(target: String, occurrence: Int = 0, timeoutMs: Long = 12_000): Found {
        val end = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < end) {
            find(target, occurrence)?.let { return it }
            Thread.sleep(80)
        }
        error("introuvable : $target\n${describe()}")
    }

    fun await(target: String, timeoutMs: Long = 12_000) { waitFor(target, timeoutMs = timeoutMs) }

    fun awaitGone(target: String, timeoutMs: Long = 60_000) {
        val end = SystemClock.uptimeMillis() + timeoutMs
        while (shown(target)) {
            check(SystemClock.uptimeMillis() < end) { "toujours la : $target" }
            Thread.sleep(120)
        }
    }

    // ---------- toucher ----------

    fun settle(ms: Long = 700) = Thread.sleep(ms)

    private fun send(action: Int, x: Float, y: Float, downTime: Long) {
        val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, x, y, 0)
        event.source = android.view.InputDevice.SOURCE_TOUCHSCREEN
        automation.injectInputEvent(event, true)
        event.recycle()
    }

    fun tapAt(x: Int, y: Int) {
        val downTime = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, x.toFloat(), y.toFloat(), downTime)
        Thread.sleep(50)
        send(MotionEvent.ACTION_UP, x.toFloat(), y.toFloat(), downTime)
        settle()
    }

    fun longPressAt(x: Int, y: Int) {
        val downTime = SystemClock.uptimeMillis()
        send(MotionEvent.ACTION_DOWN, x.toFloat(), y.toFloat(), downTime)
        Thread.sleep(900)
        send(MotionEvent.ACTION_UP, x.toFloat(), y.toFloat(), downTime)
        settle()
    }

    fun drag(fromX: Int, fromY: Int, toX: Int, toY: Int, durationMs: Long = 500) {
        val downTime = SystemClock.uptimeMillis()
        val steps = 25
        send(MotionEvent.ACTION_DOWN, fromX.toFloat(), fromY.toFloat(), downTime)
        for (step in 1..steps) {
            Thread.sleep(durationMs / steps)
            send(MotionEvent.ACTION_MOVE, fromX + (toX - fromX) * step / steps.toFloat(), fromY + (toY - fromY) * step / steps.toFloat(), downTime)
        }
        Thread.sleep(120)
        send(MotionEvent.ACTION_UP, toX.toFloat(), toY.toFloat(), downTime)
        settle()
    }

    /** Prend une pastille de la carte par un appui long, la fait glisser, et la depose. */
    fun holdAndDrag(from: Point, to: Point) {
        val downTime = SystemClock.uptimeMillis()
        val steps = 25
        send(MotionEvent.ACTION_DOWN, from.x.toFloat(), from.y.toFloat(), downTime)
        Thread.sleep(900)
        for (step in 1..steps) {
            Thread.sleep(30)
            send(MotionEvent.ACTION_MOVE, from.x + (to.x - from.x) * step / steps.toFloat(), from.y + (to.y - from.y) * step / steps.toFloat(), downTime)
        }
        Thread.sleep(300)
        send(MotionEvent.ACTION_UP, to.x.toFloat(), to.y.toFloat(), downTime)
        settle()
    }

    /** Ou la carte montre ce lieu, en pixels de l'ecran. Sert quand elle s'est cadree seule. */
    fun screenPointOf(lat: Double, lon: Double): Point = onMain {
        fun mapIn(view: View): MapView? = when (view) {
            is MapView -> view
            is ViewGroup -> (0 until view.childCount).firstNotNullOfOrNull { mapIn(view.getChildAt(it)) }
            else -> null
        }
        val mapView = WindowInspector.getGlobalWindowViews().firstNotNullOf(::mapIn)
        val origin = IntArray(2).also(mapView::getLocationOnScreen)
        var place: Point? = null
        // Carte deja prete : la reponse arrive avant le retour de l'appel.
        mapView.getMapAsync { map ->
            val inside = map.projection.toScreenLocation(LatLng(lat, lon))
            place = Point(inside.x.toInt() + origin[0], inside.y.toInt() + origin[1])
        }
        checkNotNull(place) { "carte pas prete" }
    }

    /** Ecarte deux doigts autour du centre, a l'horizontale. */
    fun pinch(centerX: Int, centerY: Int, fromGap: Int, toGap: Int) {
        val downTime = SystemClock.uptimeMillis()
        val properties = Array(2) { finger -> MotionEvent.PointerProperties().apply { id = finger; toolType = MotionEvent.TOOL_TYPE_FINGER } }
        fun sendTwo(action: Int, count: Int, gap: Int) {
            val places = Array(2) { finger -> MotionEvent.PointerCoords().apply {
                x = (centerX + if (finger == 0) -gap else gap).toFloat(); y = centerY.toFloat(); pressure = 1f; size = 1f
            } }
            val event = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), action, count, properties, places, 0, 0, 1f, 1f, 0, 0,
                android.view.InputDevice.SOURCE_TOUCHSCREEN, 0)
            automation.injectInputEvent(event, true)
            event.recycle()
        }
        val second = 1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT
        sendTwo(MotionEvent.ACTION_DOWN, 1, fromGap)
        sendTwo(MotionEvent.ACTION_POINTER_DOWN or second, 2, fromGap)
        for (step in 1..20) { Thread.sleep(20); sendTwo(MotionEvent.ACTION_MOVE, 2, fromGap + (toGap - fromGap) * step / 20) }
        sendTwo(MotionEvent.ACTION_POINTER_UP or second, 2, toGap)
        sendTwo(MotionEvent.ACTION_UP, 1, toGap)
        settle()
    }

    fun tap(target: String, occurrence: Int = 0) {
        waitFor(target, occurrence)
        settle(250)
        val bounds = waitFor(target, occurrence).bounds
        tapAt(bounds.centerX(), bounds.centerY())
    }

    /** Amene l'element dans la vue en faisant defiler la liste [list], puis s'arrete. */
    fun scrollTo(target: String, list: String, down: Boolean = true) {
        repeat(25) {
            val area = waitFor(list).bounds
            val found = find(target)
            if (found != null && found.bounds.top > area.top + 40 && found.bounds.bottom < area.bottom - 60) return
            val high = area.top + area.height() / 4
            val low = area.bottom - area.height() / 4
            val x = area.left + 30
            if (down) drag(x, low, x, high, 350) else drag(x, high, x, low, 350)
        }
        error("pas atteint : $target\n${describe()}")
    }

    fun type(target: String, text: String) {
        waitFor(target)
        onMain {
            nodes().first { matches(target, it.node) }.node.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString(text))
        }
        settle()
    }

    /** Remplit le champ de saisie de rang [index], en partant du haut. */
    fun typeInto(index: Int, text: String) {
        onMain {
            nodes().filter { SemanticsActions.SetText in it.node.config }.sortedBy { it.bounds.top }[index]
                .node.config[SemanticsActions.SetText].action!!.invoke(AnnotatedString(text))
        }
        settle()
    }

    /** Touche le premier element dont un texte commence par [prefix], hors champ de saisie. */
    fun tapStarting(prefix: String, timeoutMs: Long = 15_000) {
        val end = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < end) {
            val found = onMain {
                nodes().firstOrNull { SemanticsActions.SetText !in it.node.config && textsOf(it.node).any { text -> text.startsWith(prefix) } }
            }
            if (found != null) return tapAt(found.bounds.centerX(), found.bounds.centerY())
            Thread.sleep(150)
        }
        error("rien ne commence par : $prefix\n${describe()}")
    }

    fun back() {
        automation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK)
        settle()
    }

    fun shell(command: String): String =
        android.os.ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand(command))
            .bufferedReader().use { it.readText() }

    // ---------- photographier ----------

    /** Un message ou un appel affiche par une autre application ne doit jamais finir sur une image publique. */
    private fun requireOwnScreen() {
        val focused = shell("dumpsys window").lineSequence().firstOrNull { "mFocusedApp=" in it }.orEmpty()
        check("com.otakam.app.help/" in focused) { "une autre application est au premier plan" }
    }

    /**
     * La capture [name]. [marks] : les elements que le texte de l'aide numerote, dans l'ordre ; leur place est
     * ecrite a cote de l'image, en fraction de l'ecran.
     */
    fun shot(name: String, vararg marks: String) {
        settle(500)
        requireOwnScreen()
        val bitmap = automation.takeScreenshot() ?: error("capture impossible : $name")
        requireOwnScreen()
        val positions = JSONArray()
        marks.forEach { mark ->
            val bounds = boundsOf(mark)
            positions.put(JSONArray(listOf(
                bounds.left.toDouble() / bitmap.width, bounds.top.toDouble() / bitmap.height,
                bounds.right.toDouble() / bitmap.width, bounds.bottom.toDouble() / bitmap.height,
            )))
        }
        File(outputDirectory, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        captures.put(name, positions)
        File(outputDirectory, "marks-$scene.json").writeText(captures.toString())
    }
}
