package com.github.vcnkl.langthemes.settings

import com.github.vcnkl.langthemes.EditorSchemeApplier
import com.intellij.openapi.editor.colors.EditorColorsManager
import com.intellij.openapi.editor.colors.EditorColorsScheme
import com.intellij.openapi.fileTypes.FileType
import com.intellij.openapi.fileTypes.FileTypeManager
import com.intellij.openapi.options.Scheme
import com.intellij.openapi.options.SearchableConfigurable
import com.intellij.openapi.ui.ComboBox
import com.intellij.ui.SimpleListCellRenderer
import com.intellij.ui.ToolbarDecorator
import com.intellij.ui.components.JBLabel
import com.intellij.ui.table.TableView
import com.intellij.util.ui.ColumnInfo
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.ListTableModel
import java.awt.BorderLayout
import java.awt.Component
import javax.swing.DefaultCellEditor
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JTable
import javax.swing.table.DefaultTableCellRenderer
import javax.swing.table.TableCellEditor
import javax.swing.table.TableCellRenderer

/**
 * Maps file types to editor color schemes. Only internal names are persisted; apply()
 * recolors open editors.
 */
class LangThemeConfigurable : SearchableConfigurable {

    private data class Mapping(var fileType: String, var scheme: String)

    private val fileTypes: List<FileType> by lazy {
        FileTypeManager.getInstance().registeredFileTypes
            .filter { it.name.isNotBlank() }
            .distinctBy { it.name }
            .sortedBy { fileTypeLabel(it).lowercase() }
    }

    private val schemes: List<EditorColorsScheme> by lazy {
        EditorColorsManager.getInstance().allSchemes
            .distinctBy { it.name }
            .sortedBy { schemeLabel(it).lowercase() }
    }

    private val fileTypeRenderer = object : DefaultTableCellRenderer() {
        override fun getTableCellRendererComponent(
            t: JTable, value: Any?, sel: Boolean, foc: Boolean, r: Int, c: Int,
        ): Component {
            super.getTableCellRendererComponent(t, value, sel, foc, r, c)
            val ft = value as? FileType
            text = ft?.let { fileTypeLabel(it) }.orEmpty()
            icon = ft?.icon
            return this
        }
    }

    private val schemeRenderer = object : DefaultTableCellRenderer() {
        override fun getTableCellRendererComponent(
            t: JTable, value: Any?, sel: Boolean, foc: Boolean, r: Int, c: Int,
        ): Component {
            super.getTableCellRendererComponent(t, value, sel, foc, r, c)
            icon = null
            text = (value as? EditorColorsScheme)?.let { schemeLabel(it) }.orEmpty()
            return this
        }
    }

    private val model = ListTableModel<Mapping>(FileTypeColumn(), SchemeColumn())
    private val table = TableView(model)
    private var root: JComponent? = null

    override fun getId(): String = ID

    override fun getDisplayName(): String = "File Type Schemes"

    override fun createComponent(): JComponent {
        reloadModel()
        table.setShowGrid(false)

        val tablePanel = ToolbarDecorator.createDecorator(table)
            .setAddAction {
                model.addRow(
                    Mapping(
                        fileTypes.firstOrNull()?.name.orEmpty(),
                        schemes.firstOrNull()?.name.orEmpty(),
                    ),
                )
                val newRow = model.rowCount - 1
                if (newRow >= 0) table.selectionModel.setSelectionInterval(newRow, newRow)
            }
            .setRemoveAction {
                val row = table.selectedRow
                if (row >= 0) model.removeRow(table.convertRowIndexToModel(row))
            }
            .disableUpDownActions()
            .createPanel()

        val description = JBLabel(
            "<html>Choose an editor color scheme per file type. Files whose type is not listed " +
                "use the IDE's default scheme. This changes only the editor's syntax colors for " +
                "matching files &mdash; not the IDE theme, terminal, consoles or other open files." +
                "</html>",
        ).apply { border = JBUI.Borders.emptyBottom(8) }

        val panel = JPanel(BorderLayout()).apply {
            border = JBUI.Borders.empty(10)
            add(description, BorderLayout.NORTH)
            add(tablePanel, BorderLayout.CENTER)
        }
        root = panel
        return panel
    }

    override fun isModified(): Boolean =
        currentMappingsFromModel() != LangThemeSettings.getInstance().mappingsSnapshot()

    override fun apply() {
        // Commit any in-progress cell edit before reading the model.
        if (table.isEditing) table.cellEditor?.stopCellEditing()
        LangThemeSettings.getInstance().replaceMappings(currentMappingsFromModel())
        EditorSchemeApplier.reapplyAll()
    }

    override fun reset() {
        reloadModel()
    }

    override fun disposeUIResources() {
        root = null
    }

    private fun reloadModel() {
        val rows = LangThemeSettings.getInstance().mappingsSnapshot()
            .map { (fileType, scheme) -> Mapping(fileType, scheme) }
            .sortedBy { it.fileType }
            .toMutableList()
        model.items = rows
    }

    private fun currentMappingsFromModel(): Map<String, String> {
        val result = LinkedHashMap<String, String>()
        for (item in model.items) {
            if (item.fileType.isNotBlank() && item.scheme.isNotBlank()) {
                result[item.fileType] = item.scheme // last row wins on duplicate file type
            }
        }
        return result
    }

    private fun fileTypeLabel(fileType: FileType): String =
        fileType.description.ifBlank { fileType.name }

    // Strip the internal editable-copy prefix, e.g. "_@user_Darcula" -> "Darcula".
    private fun schemeLabel(scheme: EditorColorsScheme): String =
        scheme.name.removePrefix(Scheme.EDITABLE_COPY_PREFIX)

    private inner class FileTypeColumn : ColumnInfo<Mapping, FileType>("File Type") {
        override fun valueOf(item: Mapping): FileType? = fileTypes.firstOrNull { it.name == item.fileType }
        override fun setValue(item: Mapping, value: FileType?) { item.fileType = value?.name.orEmpty() }
        override fun isCellEditable(item: Mapping): Boolean = true
        override fun getRenderer(item: Mapping): TableCellRenderer = fileTypeRenderer
        override fun getEditor(item: Mapping): TableCellEditor {
            val combo = ComboBox(fileTypes.toTypedArray())
            combo.renderer = SimpleListCellRenderer.create { label, value, _ ->
                label.text = value?.let { fileTypeLabel(it) }.orEmpty()
                label.icon = value?.icon
            }
            return DefaultCellEditor(combo)
        }
    }

    private inner class SchemeColumn : ColumnInfo<Mapping, EditorColorsScheme>("Color Scheme") {
        override fun valueOf(item: Mapping): EditorColorsScheme? = schemes.firstOrNull { it.name == item.scheme }
        override fun setValue(item: Mapping, value: EditorColorsScheme?) { item.scheme = value?.name.orEmpty() }
        override fun isCellEditable(item: Mapping): Boolean = true
        override fun getRenderer(item: Mapping): TableCellRenderer = schemeRenderer
        override fun getEditor(item: Mapping): TableCellEditor {
            val combo = ComboBox(schemes.toTypedArray())
            combo.renderer = SimpleListCellRenderer.create { label, value, _ ->
                label.text = value?.let { schemeLabel(it) }.orEmpty()
            }
            return DefaultCellEditor(combo)
        }
    }

    companion object {
        const val ID = "com.github.vcnkl.langthemes.settings.LangThemeConfigurable"
    }
}
