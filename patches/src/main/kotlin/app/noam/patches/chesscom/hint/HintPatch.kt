package app.noam.patches.chesscom.hint

import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.noam.patches.chesscom.arrows.arrowsPatch
import app.noam.patches.chesscom.shared.Constants
import app.noam.patches.chesscom.shared.markFeaturePatched
import app.noam.patches.chesscom.stockfish.stockfishPatch
import org.w3c.dom.Document
import org.w3c.dom.Element

private const val BUTTON_CLASS = "app.noam.extension.chesscom.arrows.ArrowsButton"

private val CONTROL_BARS = mapOf(
    "live_game_control_view" to ("chatControlView" to "analyzeControlViewContainer"),
    "daily_game_control_view" to ("chatControlView" to "analyzeControlViewContainer"),
)

private fun Document.elementWithId(id: String): Element {
    val all = getElementsByTagName("*")
    for (i in 0 until all.length) {
        val element = all.item(i) as Element
        if (element.getAttribute("android:id").substringAfter('/') == id) return element
    }
    throw PatchException("$id was not found")
}

private fun Document.addString(name: String, value: String) {
    val resources = documentElement
    val strings = resources.getElementsByTagName("string")
    if ((0 until strings.length).any { (strings.item(it) as Element).getAttribute("name") == name }) return
    resources.appendChild(createElement("string").apply {
        setAttribute("name", name)
        textContent = value
    })
}

private val hintResourcePatch = resourcePatch(
    description = "Adds the Hint button to live and daily game controls.",
) {
    execute {
        document("res/values/strings.xml").use { document ->
            document.addString("morphe_hint", "Hint")
        }
        runCatching {
            document("res/values-tr/strings.xml").use { document ->
                document.addString("morphe_hint", "İpucu")
            }
        }
        CONTROL_BARS.forEach { (layout, neighbours) ->
            document("res/layout/$layout.xml").use { document ->
                val (beforeId, afterId) = neighbours
                val before = document.elementWithId(beforeId)
                val arrows = document.elementWithId("morpheArrowsControlView")
                val hint = document.createElement(BUTTON_CLASS).apply {
                    setAttribute("android:id", "@+id/morpheHintControlView")
                    setAttribute("android:tag", "hint")
                    setAttribute("android:layout_width", "0dp")
                    setAttribute("android:layout_height", "wrap_content")
                    setAttribute("android:contentDescription", "@string/morphe_hint")
                    setAttribute("app:icon", "@drawable/glyph_device_bulb_fill")
                    setAttribute("app:text", "@string/morphe_hint")
                    setAttribute("app:layout_constraintTop_toTopOf", "parent")
                    setAttribute("app:layout_constraintBottom_toBottomOf", "parent")
                    setAttribute("app:layout_constraintStart_toEndOf", "@+id/$beforeId")
                    setAttribute("app:layout_constraintEnd_toStartOf", "@+id/morpheArrowsControlView")
                    setAttribute("app:layout_constraintWidth_max", "@dimen/bottom_button_max_width")
                }
                before.setAttribute("app:layout_constraintEnd_toStartOf", "@+id/morpheHintControlView")
                arrows.setAttribute("app:layout_constraintStart_toEndOf", "@+id/morpheHintControlView")
                arrows.parentNode.insertBefore(hint, arrows)
            }
        }
    }
}

@Suppress("unused")
val hintPatch = bytecodePatch(
    name = "Hint in live games",
    description = "Adds a configurable Stockfish Hint button to live and daily games.",
) {
    compatibleWith(Constants.COMPATIBILITY)
    dependsOn(arrowsPatch, stockfishPatch, hintResourcePatch)

    execute {
        markFeaturePatched("hintPatched")
    }
}
