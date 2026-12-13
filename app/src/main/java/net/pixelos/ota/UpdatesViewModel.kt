/*
 * SPDX-FileCopyrightText: The LineageOS Project
 * SPDX-License-Identifier: Apache-2.0
 */

package net.pixelos.ota

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.pixelos.ota.data.ChangelogState
import net.pixelos.ota.data.RomInfo
import net.pixelos.ota.data.Update
import net.pixelos.ota.updatescheck.UpdatesCheckModel
import net.pixelos.ota.updatescheck.UpdatesCheckState

private const val TAG = "UpdatesViewModel"

class UpdatesViewModel(
    application: Application,
) : AndroidViewModel(application) {
    data class UiState(
        val updates: List<Update> = emptyList(),
        val isCheckingForUpdates: Boolean = false,
        val isOnline: Boolean = true,
        val lastCheckedTimestamp: Long = 0L,
        val hasUpdateCheckFailed: Boolean = false,
        val changelogState: ChangelogState = ChangelogState.Idle,
        val romInfo: RomInfo = RomInfo(),
    ) {
        val updatesCheckModel = UpdatesCheckModel(
            state = when {
                isCheckingForUpdates -> UpdatesCheckState.Checking
                !isOnline -> UpdatesCheckState.NoInternet
                hasUpdateCheckFailed -> UpdatesCheckState.Error
                else -> UpdatesCheckState.Idle
            },
            lastCheckedTimestamp = lastCheckedTimestamp,
            canCheckForUpdates = isOnline && !isCheckingForUpdates,
        )
    }

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()
    val uiStateLive: LiveData<UiState> = _uiState.asLiveData()

    private val updaterApplication = getApplication<UpdaterApplication>()
    private val repository = updaterApplication.updatesRepository
    private val appStateRepository = updaterApplication.appStateRepository
    private val changelogRepository = updaterApplication.changelogRepository
    private val romInfoRepository = updaterApplication.romInfoRepository
    private val networkMonitor = updaterApplication.networkMonitor
    private var changelogJob: Job? = null
    private var romInfoJob: Job? = null

    init {
        viewModelScope.launch {
            appStateRepository.lastCheckedTimestampFlow.collect { ts ->
                _uiState.update { it.copy(lastCheckedTimestamp = ts) }
            }
        }

        viewModelScope.launch {
            repository.observeLocalUpdates().collect { updates ->
                _uiState.update { it.copy(updates = updates) }
            }
        }

        viewModelScope.launch {
            networkMonitor.networkState
                .distinctUntilChangedBy { it.isOnline }
                .collect { networkState ->
                    _uiState.update { it.copy(isOnline = networkState.isOnline) }
                    // The changelog and the maintainer's info show on every
                    // screen, with or without an update; retry once online.
                    if (networkState.isOnline) {
                        loadChangelog()
                        loadRomInfo()
                    }
                }
        }
    }

    fun fetchUpdates() {
        if (_uiState.value.isCheckingForUpdates) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCheckingForUpdates = true,
                    hasUpdateCheckFailed = false,
                )
            }
            try {
                val fetchedAt = repository.fetchUpdates()
                fetchedAt?.let { fetchedAt ->
                    appStateRepository.setLastCheckedTimestamp(fetchedAt)
                }
                _uiState.update { it.copy(isCheckingForUpdates = false) }
                // A check may find a new build: read its changelog and the
                // info again instead of keeping what was loaded before.
                loadChangelog(force = true)
                loadRomInfo(force = true)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch updates", e)
                _uiState.update {
                    it.copy(
                        isCheckingForUpdates = false,
                        hasUpdateCheckFailed = true,
                    )
                }
            }
        }
    }

    private fun loadChangelog(force: Boolean = false) {
        if (changelogJob?.isActive == true ||
            (!force && _uiState.value.changelogState is ChangelogState.Loaded)
        ) {
            return
        }
        changelogJob = viewModelScope.launch {
            // A refresh keeps the changelog on screen until the new one is in.
            if (_uiState.value.changelogState !is ChangelogState.Loaded) {
                _uiState.update { it.copy(changelogState = ChangelogState.Loading) }
            }
            val state = try {
                ChangelogState.Loaded(changelogRepository.fetchChangelog(refresh = force))
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch changelog", e)
                // A failed refresh keeps the changelog that was loaded.
                _uiState.value.changelogState as? ChangelogState.Loaded ?: ChangelogState.Error
            }
            _uiState.update { it.copy(changelogState = state) }
        }
    }

    private fun loadRomInfo(force: Boolean = false) {
        if (romInfoJob?.isActive == true || (!force && !_uiState.value.romInfo.isEmpty)) {
            return
        }
        romInfoJob = viewModelScope.launch {
            try {
                val info = romInfoRepository.fetchRomInfo()
                _uiState.update { it.copy(romInfo = info) }
            } catch (e: Exception) {
                // Keep whatever was shown before; the info is optional.
                Log.e(TAG, "Failed to fetch ROM info", e)
            }
        }
    }
}
