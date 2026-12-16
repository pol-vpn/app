package com.v2ray.ang.vm

import android.app.Application
import com.v2ray.ang.AppConfig
import com.v2ray.ang.dto.AppInfo
import com.v2ray.ang.handler.PolApps
import com.v2ray.ang.handler.PolAppsMode
import com.v2ray.ang.handler.SettingsChangeManager
import com.v2ray.ang.util.AppManagerUtil
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

/** State of Pol's simple app picker. Every change is saved at once; leaving the screen applies it. */
class PolAppsViewModel(application: Application) : BaseViewModel(application) {
    private val _mode = MutableStateFlow(PolApps.mode())
    val mode: StateFlow<PolAppsMode> = _mode.asStateFlow()

    private val _selection = MutableStateFlow<Set<String>>(PolApps.selection(_mode.value))
    val selection: StateFlow<Set<String>> = _selection.asStateFlow()

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    init {
        launchLoading {
            try {
                val selected = _selection.value
                _apps.value = withContext(Dispatchers.IO) {
                    val packageManager = app.packageManager
                    val collator = Collator.getInstance(Locale("fa"))
                    AppManagerUtil.loadNetworkAppList(app)
                        .filter { it.packageName != app.packageName }
                        // Hide system parts nobody would recognise, unless they matter here.
                        .filter {
                            !it.isSystemApp || it.packageName in selected ||
                                    PolApps.suggested(PolAppsMode.ONLY, listOf(it.packageName)).isNotEmpty() ||
                                    packageManager.getLaunchIntentForPackage(it.packageName) != null
                        }
                        .sortedWith(
                            compareByDescending<AppInfo> { it.packageName in selected }
                                .thenBy { it.isSystemApp }
                                .thenBy(collator) { it.appName }
                        )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LogUtil.e(AppConfig.TAG, "Pol: failed to load apps", e)
            }
        }
    }

    fun setMode(mode: PolAppsMode) {
        if (mode == _mode.value) return
        val saved = PolApps.selection(mode)
        _mode.value = mode
        update(saved)
    }

    fun toggle(packageName: String) {
        val current = _selection.value
        update(if (packageName in current) current - packageName else current + packageName)
    }

    /** Adds the suggested installed apps and returns how many were new. */
    fun addSuggested(): Int {
        val current = _selection.value
        val merged = current + PolApps.suggested(_mode.value, _apps.value.map { it.packageName })
        if (merged.size != current.size) update(merged)
        return merged.size - current.size
    }

    fun clear() = update(emptySet())

    private fun update(selection: Set<String>) {
        _selection.value = selection
        PolApps.save(_mode.value, selection)
        SettingsChangeManager.makeRestartService()
    }
}
