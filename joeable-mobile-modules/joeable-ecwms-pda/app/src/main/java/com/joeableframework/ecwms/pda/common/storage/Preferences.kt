package com.joeableframework.ecwms.pda.common.storage

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.joeableframework.ecwms.pda.BuildConfig
import kotlinx.coroutines.flow.map

private val Context.preferences by preferencesDataStore("terminal")

data class TerminalSettings(
    val server: String,
    val account: String,
    val lastIdentity: String?,
    val lastWarehouse: String?,
    val successSound: Boolean,
    val failureSound: Boolean,
    val haptics: Boolean,
    val continuous: Boolean
)

class Preferences(context: Context) {
    private val store = context.applicationContext.preferences
    private val server = stringPreferencesKey("server")
    private val account = stringPreferencesKey("account")
    private val identity = stringPreferencesKey("identity")
    private val warehouse = stringPreferencesKey("warehouse")
    enum class Toggle { SUCCESS, FAILURE, HAPTICS, CONTINUOUS }

    val settings = store.data.map { values ->
        fun flag(option: Toggle) = values[booleanPreferencesKey(option.name)] ?: true
        TerminalSettings(
            values[server] ?: if (BuildConfig.DEBUG) "http://10.0.2.2:18081/" else "",
            values[account].orEmpty(), values[identity], values[warehouse],
            flag(Toggle.SUCCESS), flag(Toggle.FAILURE), flag(Toggle.HAPTICS), flag(Toggle.CONTINUOUS)
        )
    }

    suspend fun toggle(option: Toggle, enabled: Boolean) {
        store.edit { it[booleanPreferencesKey(option.name)] = enabled }
    }

    suspend fun replaceServer(url: String) {
        store.edit {
            it[server] = url
            it.remove(account)
            it.remove(identity)
            it.remove(warehouse)
        }
    }

    suspend fun remember(user: String?) {
        store.edit { if (user == null) it.remove(account) else it[account] = user }
    }

    suspend fun select(rightsId: String, warehouseId: String) {
        store.edit {
            it[identity] = rightsId
            it[warehouse] = warehouseId
        }
    }
}
