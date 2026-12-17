package com.ken.meeqat.ui.customize

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ken.meeqat.data.preferences.UserPreferencesRepository
import com.ken.meeqat.domain.model.AppFontOption
import com.ken.meeqat.domain.model.AppThemeOption
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.widget.MeeqatWidgetUpdater
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CustomizeViewModel(
    context: Context,
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val appContext = context.applicationContext

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UserPreferences()
        )

    fun setTheme(option: AppThemeOption) {
        viewModelScope.launch {
            preferencesRepository.setTheme(option)
            MeeqatWidgetUpdater.updateAllWidgets(appContext)
        }
    }

    fun setInterfaceScale(scale: Float) {
        viewModelScope.launch { preferencesRepository.setInterfaceScale(scale) }
    }

    fun setBoldText(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setBoldTextEnabled(enabled) }
    }

    fun setFontOption(font: AppFontOption) {
        viewModelScope.launch { preferencesRepository.setFontOption(font) }
    }
}
