package io.github.yeiner00.testudio.data.repository

import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * How the library lays out deck groups: the order the user gave them and which ones are
 * collapsed. Groups only exist as a name on their decks, so this is kept apart from Room.
 * With no [prefs] it lives only in memory (tests).
 */
class GroupLayoutStore(private val prefs: SharedPreferences? = null) {

    private val _order = MutableStateFlow(prefs?.getString(KEY_ORDER, null).decodeList())
    /** Group names in the user's order. May hold names no longer in use, or miss new ones. */
    val order: StateFlow<List<String>> = _order.asStateFlow()

    private val _collapsed = MutableStateFlow(prefs?.getString(KEY_COLLAPSED, null).decodeList().toSet())
    /** Collapsed groups; [UNGROUPED_KEY] stands for "Sin grupo". */
    val collapsed: StateFlow<Set<String>> = _collapsed.asStateFlow()

    fun setOrder(names: List<String>) {
        _order.value = names.distinct()
        persist()
    }

    fun toggleCollapsed(name: String) {
        _collapsed.update { if (name in it) it - name else it + name }
        persist()
    }

    /** Keeps a group's place and collapsed state when it is renamed; blank [newName] forgets it. */
    fun rename(oldName: String, newName: String) {
        _order.update { names ->
            val renamed = if (newName.isBlank()) names - oldName else names.map { if (it == oldName) newName else it }
            renamed.distinct()
        }
        _collapsed.update { set ->
            if (oldName !in set) set else if (newName.isBlank()) set - oldName else set - oldName + newName
        }
        persist()
    }

    private fun persist() {
        prefs?.edit()
            ?.putString(KEY_ORDER, _order.value.encodeList())
            ?.putString(KEY_COLLAPSED, _collapsed.value.toList().encodeList())
            ?.apply()
    }

    companion object {
        /** Can't clash with a real group: those are typed by the user and have no control chars. */
        const val UNGROUPED_KEY = "\u0001sin-grupo"
        private const val KEY_ORDER = "group_order_v1"
        private const val KEY_COLLAPSED = "group_collapsed_v1"
        // Group names are trimmed and single-spaced, so they never contain a newline.
        private const val SEPARATOR = "\n"

        private fun List<String>.encodeList(): String = joinToString(SEPARATOR)

        private fun String?.decodeList(): List<String> =
            if (this == null) emptyList() else split(SEPARATOR).filter { it.isNotEmpty() }

        /**
         * Orders [groups] by the user's [order]; groups not placed yet go last, alphabetically.
         */
        fun applyOrder(groups: Collection<String>, order: List<String>): List<String> {
            val present = groups.toSet()
            val placed = order.filter { it in present }
            val rest = (present - placed.toSet()).sortedWith(String.CASE_INSENSITIVE_ORDER)
            return placed + rest
        }
    }
}
