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
package com.scrolless.app.feature.home

import androidx.lifecycle.viewModelScope
import com.scrolless.app.core.model.BlockOption
import com.scrolless.app.core.model.BlockingConfig
import com.scrolless.app.core.model.BlockingSettings
import com.scrolless.app.core.model.IntervalUsage
import com.scrolless.app.core.model.SessionSegment
import com.scrolless.app.core.model.usage.DailyUsageTotal
import com.scrolless.app.core.repository.BlockingConfigRepository
import com.scrolless.app.core.repository.SessionSegmentStore
import com.scrolless.app.core.repository.UserSettingsStore
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelPauseTest {

    private val mainDispatcher = UnconfinedTestDispatcher()
    private lateinit var settingsStore: FakeUserSettingsStore
    private lateinit var blockingConfigRepository: FakeBlockingConfigRepository
    private lateinit var sessionSegmentStore: FakeSessionSegmentStore
    private lateinit var viewModel: HomeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
        settingsStore = FakeUserSettingsStore()
        blockingConfigRepository = FakeBlockingConfigRepository()
        sessionSegmentStore = FakeSessionSegmentStore()
        viewModel = HomeViewModel(
            userSettingsStore = settingsStore,
            blockingConfigRepository = blockingConfigRepository,
            sessionSegmentStore = sessionSegmentStore,
        )
    }

    @After
    fun tearDown() {
        viewModel.viewModelScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun `onPauseToggle true sets 15 minute pause and false resumes immediately`() = runTest {
        val states = mutableListOf<HomeUiState>()
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { states += it }
        }
        try {
            val initialState = states.last()
            assertEquals(BlockOption.BlockAll, initialState.blockOption)
            assertEquals(TimeUnit.MINUTES.toMillis(15), initialState.pauseDurationMillis)
            assertEquals(0L, initialState.pauseUntilMillis)

            val beforePause = System.currentTimeMillis()
            viewModel.onPauseToggle(true)
            val afterPause = System.currentTimeMillis()

            val pausedUntil = states.last().pauseUntilMillis
            val expectedMin = beforePause + TimeUnit.MINUTES.toMillis(15)
            val expectedMax = afterPause + TimeUnit.MINUTES.toMillis(15)
            assertTrue(
                "Expected pauseUntil ($pausedUntil) in [$expectedMin, $expectedMax]",
                pausedUntil in expectedMin..expectedMax,
            )

            viewModel.onPauseToggle(false)
            assertEquals(0L, states.last().pauseUntilMillis)
        } finally {
            collectJob.cancel()
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `onBlockOptionSelected clears active pause to resume blocking immediately`() = runTest {
        val states = mutableListOf<HomeUiState>()
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect { states += it }
        }
        try {
            viewModel.onPauseToggle(true)
            assertTrue(states.last().pauseUntilMillis > 0L)

            viewModel.onBlockOptionSelected(BlockOption.BlockAll)
            assertEquals(0L, states.last().pauseUntilMillis)
            assertEquals(BlockOption.BlockAll, states.last().blockOption)
        } finally {
            collectJob.cancel()
            viewModel.viewModelScope.cancel()
        }
    }

    private class FakeUserSettingsStore : UserSettingsStore {
        private val pauseUntil = MutableStateFlow(0L)
        private val overlayX = MutableStateFlow(0)
        private val overlayY = MutableStateFlow(0)

        override suspend fun setTimerOverlayToggle(enabled: Boolean) = Unit
        override fun getTimerOverlayEnabled(): Flow<Boolean> = flowOf(false)
        override fun getTimerOverlayPositionY(): StateFlow<Int> = overlayY
        override suspend fun setTimerOverlayPositionY(positionY: Int) {
            overlayY.value = positionY
        }

        override fun getTimerOverlayPositionX(): StateFlow<Int> = overlayX
        override suspend fun setTimerOverlayPositionX(positionX: Int) {
            overlayX.value = positionX
        }

        override fun getWaitingForAccessibility(): Flow<Boolean> = flowOf(false)
        override suspend fun setWaitingForAccessibility(waiting: Boolean) = Unit
        override fun getHasSeenAccessibilityExplainer(): Flow<Boolean> = flowOf(true)
        override suspend fun setHasSeenAccessibilityExplainer(seen: Boolean) = Unit
        override fun getHasSeenBackgroundSetup(): Flow<Boolean> = flowOf(true)
        override suspend fun setHasSeenBackgroundSetup(seen: Boolean) = Unit
        override fun getPauseUntil(): Flow<Long> = pauseUntil
        override suspend fun setPauseUntil(pauseUntil: Long) {
            this.pauseUntil.value = pauseUntil
        }

        override fun getPauseDuration(): Flow<Long> = flowOf(TimeUnit.MINUTES.toMillis(15))
        override suspend fun setPauseDuration(durationMillis: Long) = Unit
        override fun getAllowVideosSentByDm(): Flow<Boolean> = flowOf(true)
        override suspend fun setAllowVideosSentByDm(checked: Boolean) = Unit
        override fun getIncludeStories(): Flow<Boolean> = flowOf(false)
        override suspend fun setIncludeStories(enabled: Boolean) = Unit
        override fun getFirstLaunchAt(): Flow<Long> = flowOf(0L)
        override fun getFirstLaunchDate(): Flow<LocalDate?> = flowOf(LocalDate.now())
        override fun getHasSeenReviewPrompt(): Flow<Boolean> = flowOf(true)
        override suspend fun setHasSeenReviewPrompt(seen: Boolean) = Unit
        override fun getReviewPromptAttemptCount(): Flow<Int> = flowOf(0)
        override suspend fun setReviewPromptAttemptCount(count: Int) = Unit
        override fun getReviewPromptLastAttemptAt(): Flow<Long> = flowOf(0L)
        override suspend fun setReviewPromptLastAttemptAt(timestamp: Long) = Unit
    }

    private class FakeBlockingConfigRepository : BlockingConfigRepository {
        private val config = MutableStateFlow(
            BlockingConfig(
                activeOption = BlockOption.BlockAll,
                settings = BlockingSettings(),
                intervalUsage = IntervalUsage.NOT_STARTED,
            ),
        )

        override fun observeConfig(): Flow<BlockingConfig> = config
        override suspend fun getConfig(): BlockingConfig = config.value
        override suspend fun setActiveOption(option: BlockOption) {
            config.value = config.value.copy(activeOption = option)
        }

        override suspend fun configureDailyLimit(limitMillis: Long) = Unit
        override suspend fun configureIntervalTimer(allowanceMillis: Long, intervalLengthMillis: Long) = Unit
        override suspend fun recordIntervalUsage(sessionStartMillis: Long, sessionEndMillis: Long): IntervalUsage =
            IntervalUsage.NOT_STARTED
    }

    private class FakeSessionSegmentStore : SessionSegmentStore {
        override fun observeTotalDuration(date: LocalDate): Flow<Long> = flowOf(0L)
        override suspend fun getTodayTotalDurationSnapshot(): Long = 0L
        override fun getListSessionSegments(startDate: LocalDate, endDateInclusive: LocalDate): Flow<List<SessionSegment>> =
            flowOf(emptyList())

        override fun getDailyUsageTotals(startDate: LocalDate, endDateInclusive: LocalDate): Flow<List<DailyUsageTotal>> =
            flowOf(emptyList())

        override suspend fun addSessionSegment(sessionSegment: SessionSegment): Long = 1L
        override suspend fun updateSessionSegmentDuration(lastSessionId: Long, sessionTime: Long) = Unit
        override suspend fun replaceSessionSegmentsForDate(date: LocalDate, sessionSegments: List<SessionSegment>) = Unit
    }
}
