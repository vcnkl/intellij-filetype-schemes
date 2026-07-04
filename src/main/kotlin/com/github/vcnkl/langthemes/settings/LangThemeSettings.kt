package com.github.vcnkl.langthemes.settings

import com.intellij.openapi.components.PersistentStateComponent
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service
import com.intellij.util.xmlb.XmlSerializerUtil
import com.intellij.util.xmlb.annotations.XMap

/**
 * App-level persistent map from file type name to color scheme name.
 * Stored in `langThemeSettings.xml` in the IDE config directory.
 */
@Service(Service.Level.APP)
@State(
    name = "LangThemeSettings",
    storages = [Storage("langThemeSettings.xml")],
)
class LangThemeSettings : PersistentStateComponent<LangThemeSettings.State> {

    class State {
        // fileTypeName -> colorSchemeName
        @get:XMap
        var mappings: MutableMap<String, String> = mutableMapOf()
    }

    private var state = State()

    override fun getState(): State = state

    override fun loadState(state: State) {
        XmlSerializerUtil.copyBean(state, this.state)
    }

    /** Scheme name mapped to [fileTypeName], or null if unmapped. */
    fun schemeFor(fileTypeName: String): String? = state.mappings[fileTypeName]

    /** Copy of the current mappings for the settings UI. */
    fun mappingsSnapshot(): Map<String, String> = LinkedHashMap(state.mappings)

    /** Replaces all mappings (called by the settings page on apply). */
    fun replaceMappings(newMappings: Map<String, String>) {
        state.mappings = LinkedHashMap(newMappings)
    }

    companion object {
        @JvmStatic
        fun getInstance(): LangThemeSettings = service()
    }
}
