package com.github.vcnkl.langthemes

import com.intellij.openapi.editor.event.EditorFactoryEvent
import com.intellij.openapi.editor.event.EditorFactoryListener

/**
 * Colors each new editor as it's created. Every split pane fires its own event, so two
 * file types side by side get their own scheme.
 */
internal class LangThemeEditorFactoryListener : EditorFactoryListener {
    override fun editorCreated(event: EditorFactoryEvent) {
        EditorSchemeApplier.applyTo(event.editor)
    }
}
