package com.github.vcnkl.langthemes

import com.github.vcnkl.langthemes.settings.LangThemeSettings
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.editor.EditorKind
import com.intellij.openapi.editor.colors.EditorColorsManager
import com.intellij.openapi.editor.colors.EditorColorsScheme
import com.intellij.openapi.editor.ex.EditorEx
import com.intellij.openapi.fileEditor.FileDocumentManager

/**
 * Applies a color scheme to a single editor based on its file type. `setColorsScheme` only
 * affects that one editor, so split panes stay independent and the IDE theme is untouched.
 */
object EditorSchemeApplier {

    /** Recolors [editor] to its file type's scheme. Skips anything that isn't a tabbed file editor. */
    fun applyTo(editor: Editor) {
        if (editor !is EditorEx) return
        if (editor.editorKind != EditorKind.MAIN_EDITOR) return

        val file = FileDocumentManager.getInstance().getFile(editor.document)
        if (file == null || !file.isValid) return

        val colorsManager = EditorColorsManager.getInstance()
        val mappedName = LangThemeSettings.getInstance().schemeFor(file.fileType.name)
        val target: EditorColorsScheme =
            mappedName?.let { colorsManager.getScheme(it) } ?: colorsManager.globalScheme

        // Already right; leave it so we don't reset the editor's font zoom.
        if (editor.colorsScheme.name == target.name) return

        // Clone so font zoom on this editor can't leak to others on the same scheme.
        editor.setColorsScheme(target.clone() as EditorColorsScheme)
    }

    /** Recolors every open editor, e.g. after a settings change or a global scheme switch. */
    fun reapplyAll() {
        for (editor in EditorFactory.getInstance().allEditors) {
            applyTo(editor)
        }
    }
}
