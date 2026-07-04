package com.github.vcnkl.langthemes

import com.github.vcnkl.langthemes.settings.LangThemeSettings
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.editor.EditorKind
import com.intellij.openapi.editor.colors.EditorColorsManager
import com.intellij.openapi.editor.colors.EditorColorsScheme
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileTypes.FileType
import com.intellij.openapi.fileTypes.PlainTextFileType
import com.intellij.testFramework.LightVirtualFile
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import javax.swing.Icon

/**
 * Drives editor creation with explicit file types and [EditorKind]s and checks the resulting
 * per-editor scheme, covering each requirement of the plugin.
 */
class EditorSchemeApplierTest : BasePlatformTestCase() {

    private val createdEditors = mutableListOf<Editor>()

    override fun tearDown() {
        try {
            val factory = EditorFactory.getInstance()
            createdEditors.forEach { if (!it.isDisposed) factory.releaseEditor(it) }
            createdEditors.clear()
            LangThemeSettings.getInstance().replaceMappings(emptyMap())
        } finally {
            super.tearDown()
        }
    }

    private fun createEditor(fileName: String, fileType: FileType, kind: EditorKind): Editor {
        val file = LightVirtualFile(fileName, fileType, "content")
        val document = FileDocumentManager.getInstance().getDocument(file)!!
        val editor = EditorFactory.getInstance().createEditor(document, project, kind)
        createdEditors += editor
        return editor
    }

    /** A bundled scheme that differs from the current global one. */
    private fun schemeOtherThanGlobal(): EditorColorsScheme {
        val manager = EditorColorsManager.getInstance()
        val global = manager.globalScheme
        return manager.allSchemes.first { it.name != global.name }
    }

    fun `test mapped file type gets its configured scheme`() {
        val target = schemeOtherThanGlobal()
        LangThemeSettings.getInstance()
            .replaceMappings(mapOf(PlainTextFileType.INSTANCE.name to target.name))

        val editor = createEditor("a.txt", PlainTextFileType.INSTANCE, EditorKind.MAIN_EDITOR)
        EditorSchemeApplier.applyTo(editor)

        assertEquals(target.name, editor.colorsScheme.name)
    }

    fun `test unmapped file type keeps global scheme`() {
        val global = EditorColorsManager.getInstance().globalScheme

        val editor = createEditor("b.txt", PlainTextFileType.INSTANCE, EditorKind.MAIN_EDITOR)
        EditorSchemeApplier.applyTo(editor)

        assertEquals(global.name, editor.colorsScheme.name)
    }

    fun `test console editor is left untouched`() {
        val target = schemeOtherThanGlobal()
        LangThemeSettings.getInstance()
            .replaceMappings(mapOf(PlainTextFileType.INSTANCE.name to target.name))

        val editor = createEditor("c.txt", PlainTextFileType.INSTANCE, EditorKind.CONSOLE)
        val before = editor.colorsScheme.name
        EditorSchemeApplier.applyTo(editor)

        assertEquals(before, editor.colorsScheme.name)
        assertFalse(editor.colorsScheme.name == target.name)
    }

    /** Two file types open at once (e.g. a split view) each keep their own scheme. */
    fun `test two file types hold independent schemes simultaneously`() {
        val global = EditorColorsManager.getInstance().globalScheme
        val other = schemeOtherThanGlobal()

        // PLAIN_TEXT is mapped; the fake type is left unmapped (-> global).
        LangThemeSettings.getInstance()
            .replaceMappings(mapOf(PlainTextFileType.INSTANCE.name to other.name))

        val mapped = createEditor("d.txt", PlainTextFileType.INSTANCE, EditorKind.MAIN_EDITOR)
        val unmapped = createEditor("e.ltfake", FakeFileType, EditorKind.MAIN_EDITOR)

        EditorSchemeApplier.applyTo(mapped)
        EditorSchemeApplier.applyTo(unmapped)

        assertEquals(other.name, mapped.colorsScheme.name)
        assertEquals(global.name, unmapped.colorsScheme.name)
        assertFalse(
            "two editors of different types must not share a scheme",
            mapped.colorsScheme.name == unmapped.colorsScheme.name,
        )
    }

    /** A minimal file type distinct from PLAIN_TEXT, for the split test. */
    private object FakeFileType : FileType {
        override fun getName(): String = "LANG_THEMES_FAKE"
        override fun getDescription(): String = "Lang Themes test type"
        override fun getDefaultExtension(): String = "ltfake"
        override fun getIcon(): Icon? = null
        override fun isBinary(): Boolean = false
    }
}
