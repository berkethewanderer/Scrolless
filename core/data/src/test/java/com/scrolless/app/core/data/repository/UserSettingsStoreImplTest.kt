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
package com.scrolless.app.core.data.repository

import com.scrolless.app.core.data.database.dao.UserSettingsDao
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UserSettingsStoreImplTest : BaseTest() {

    @Test
    fun `getAllowVideosSentByDm waits for persisted value instead of emitting false on cold start`() = runTest {
        val dao = mockk<UserSettingsDao>(relaxed = true)
        val persistedFlow = MutableSharedFlow<Boolean>(replay = 0)
        every { dao.getAllowVideosSentByDm() } returns persistedFlow

        val store = UserSettingsStoreImpl(dao)
        val emissions = mutableListOf<Boolean>()
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            store.getAllowVideosSentByDm().collect { emissions += it }
        }

        assertTrue(emissions.isEmpty())

        persistedFlow.emit(true)
        assertEquals(true, store.getAllowVideosSentByDm().first())
        assertEquals(listOf(true), emissions)
        collectJob.cancel()
    }
}
