package com.github.vcnkl.langthemes

import com.intellij.openapi.editor.colors.EditorColorsListener
import com.intellij.openapi.editor.colors.EditorColorsScheme

/**
 * Reapplies schemes when the global editor scheme changes, so unmapped editors follow the
 * new default while mapped editors keep their override.
 */
internal class LangThemeColorSchemeListener : EditorColorsListener {
    override fun globalSchemeChange(scheme: EditorColorsScheme?) {
        EditorSchemeApplier.reapplyAll()
    }
}
