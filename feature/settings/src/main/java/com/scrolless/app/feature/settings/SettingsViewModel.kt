/*
 * Copyright (C) 2026 Scrolless
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.scrolless.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scrolless.app.core.repository.UserSettingsStore
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(private val userSettingsStore: UserSettingsStore) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        userSettingsStore.getAllowVideosSentByDm(),
        userSettingsStore.getTimerOverlayEnabled(),
        userSettingsStore.getIncludeStories(),
    ) { allowVideosSentByDm, timerOverlayEnabled, includeStories ->
        SettingsUiState(
            allowVideosSentByDm = allowVideosSentByDm,
            timerOverlayEnabled = timerOverlayEnabled,
            includeStories = includeStories,
        )
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(),
        )

    fun onIncludeStoriesChange(enabled: Boolean) {
        viewModelScope.launch {
            userSettingsStore.setIncludeStories(enabled)
        }
    }

    fun onAllowVideosSentByDmChange(checked: Boolean) {
        viewModelScope.launch {
            userSettingsStore.setAllowVideosSentByDm(checked)
        }
    }

    fun onTimerOverlayEnabledChange(checked: Boolean) {
        viewModelScope.launch {
            userSettingsStore.setTimerOverlayToggle(checked)
        }
    }
}

data class SettingsUiState(
    val includeStories: Boolean = false,
    val allowVideosSentByDm: Boolean = false,
    val timerOverlayEnabled: Boolean = true,
)
