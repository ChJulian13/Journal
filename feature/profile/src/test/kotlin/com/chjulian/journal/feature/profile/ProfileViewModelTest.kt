package com.chjulian.journal.feature.profile

import com.chjulian.journal.core.result.AppError
import com.chjulian.journal.core.result.Try
import com.chjulian.journal.domain.model.AvatarMode
import com.chjulian.journal.domain.model.CloudBackupConfig
import com.chjulian.journal.domain.model.LocalAiModelStatus
import com.chjulian.journal.domain.model.ProfileAvatarIconKey
import com.chjulian.journal.domain.model.ProfileAvatarShape
import com.chjulian.journal.domain.model.ProfileOverview
import com.chjulian.journal.domain.model.SecurityConfig
import com.chjulian.journal.domain.model.StorageBreakdown
import com.chjulian.journal.domain.model.UserGoal
import com.chjulian.journal.domain.model.UserProfile
import com.chjulian.journal.domain.model.WeeklyGoalRecord
import com.chjulian.journal.domain.usecase.ClearProfileAvatarUseCase
import com.chjulian.journal.domain.usecase.GetStorageBreakdownUseCase
import com.chjulian.journal.domain.usecase.ImportProfileAvatarUseCase
import com.chjulian.journal.domain.usecase.ObserveCloudBackupConfigUseCase
import com.chjulian.journal.domain.usecase.ObserveLocalAiStatusUseCase
import com.chjulian.journal.domain.usecase.ObserveProfileOverviewUseCase
import com.chjulian.journal.domain.usecase.ObserveSecurityConfigUseCase
import com.chjulian.journal.domain.usecase.SyncWeeklyGoalHistoryUseCase
import com.chjulian.journal.domain.usecase.UpdateProfileIdentityUseCase
import com.chjulian.journal.domain.usecase.UpdateSelectedGoalsUseCase
import com.chjulian.journal.domain.usecase.UpdateWeeklyGoalUseCase
import com.chjulian.journal.resources.R as StringsR
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val overviewFlow = MutableStateFlow(ProfileOverview())
    private val securityConfigFlow = MutableStateFlow(SecurityConfig())
    private val cloudBackupConfigFlow = MutableStateFlow(CloudBackupConfig())
    private val localAiStatusFlow = MutableStateFlow<LocalAiModelStatus>(LocalAiModelStatus.NotInstalled)

    private val observeProfileOverview: ObserveProfileOverviewUseCase = mockk()
    private val syncWeeklyGoalHistory: SyncWeeklyGoalHistoryUseCase = mockk()
    private val updateProfileIdentity: UpdateProfileIdentityUseCase = mockk()
    private val importProfileAvatar: ImportProfileAvatarUseCase = mockk()
    private val clearProfileAvatar: ClearProfileAvatarUseCase = mockk()
    private val updateSelectedGoals: UpdateSelectedGoalsUseCase = mockk()
    private val updateWeeklyGoal: UpdateWeeklyGoalUseCase = mockk()
    private val getStorageBreakdown: GetStorageBreakdownUseCase = mockk()
    private val observeSecurityConfig: ObserveSecurityConfigUseCase = mockk()
    private val observeCloudBackupConfig: ObserveCloudBackupConfigUseCase = mockk()
    private val observeLocalAiStatus: ObserveLocalAiStatusUseCase = mockk()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        every { observeProfileOverview() } returns overviewFlow
        every { observeSecurityConfig() } returns securityConfigFlow
        every { observeCloudBackupConfig() } returns cloudBackupConfigFlow
        every { observeLocalAiStatus() } returns localAiStatusFlow
        coEvery { syncWeeklyGoalHistory(any()) } returns Try.Success(Unit)
        coEvery { getStorageBreakdown() } returns Try.Success(StorageBreakdown())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel(): ProfileViewModel = ProfileViewModel(
        observeProfileOverview = observeProfileOverview,
        syncWeeklyGoalHistory = syncWeeklyGoalHistory,
        updateProfileIdentity = updateProfileIdentity,
        importProfileAvatar = importProfileAvatar,
        clearProfileAvatar = clearProfileAvatar,
        updateSelectedGoals = updateSelectedGoals,
        updateWeeklyGoal = updateWeeklyGoal,
        getStorageBreakdown = getStorageBreakdown,
        observeSecurityConfig = observeSecurityConfig,
        observeCloudBackupConfig = observeCloudBackupConfig,
        observeLocalAiStatus = observeLocalAiStatus,
    )

    @Test
    fun `observes overview and syncs weekly history once per distinct snapshot`() = runTest(testDispatcher) {
        val history = listOf(
            WeeklyGoalRecord(weekStartEpochDay = 20_000L, targetDays = 4, completedDays = 3, metGoal = false),
        )
        overviewFlow.value = ProfileOverview(weeklyHistory = history)

        val viewModel = createViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        coVerify(exactly = 1) { syncWeeklyGoalHistory(history) }

        // Unrelated overview change should not trigger a duplicate sync write.
        overviewFlow.value = overviewFlow.value.copy(
            profile = UserProfile(displayName = "Julian"),
            weeklyHistory = history,
        )
        advanceUntilIdle()

        coVerify(exactly = 1) { syncWeeklyGoalHistory(any()) }

        // Changed weekly snapshot should sync again.
        val updatedHistory = listOf(
            WeeklyGoalRecord(weekStartEpochDay = 20_000L, targetDays = 4, completedDays = 4, metGoal = true),
        )
        overviewFlow.value = overviewFlow.value.copy(weeklyHistory = updatedHistory)
        advanceUntilIdle()

        coVerify(exactly = 1) { syncWeeklyGoalHistory(updatedHistory) }
    }

    @Test
    fun `saveIdentity closes sheet and posts message on success`() = runTest(testDispatcher) {
        coEvery {
            updateProfileIdentity(
                displayName = "Julian",
                motto = "Un día a la vez",
                avatarMode = AvatarMode.ICON,
                avatarIconKey = ProfileAvatarIconKey.AUTO_AWESOME,
                avatarShape = ProfileAvatarShape.SUNNY,
            )
        } returns Try.Success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openEditIdentity()
        assertTrue(viewModel.uiState.value.showEditIdentitySheet)

        viewModel.saveIdentity(
            displayName = "Julian",
            motto = "Un día a la vez",
            avatarMode = AvatarMode.ICON,
            avatarIconKey = ProfileAvatarIconKey.AUTO_AWESOME,
            avatarShape = ProfileAvatarShape.SUNNY,
        )
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showEditIdentitySheet)
        assertEquals(
            ProfileStatusMessage.Resource(StringsR.string.profile_status_updated),
            viewModel.uiState.value.statusMessage,
        )
    }

    @Test
    fun `importAvatarPhoto refreshes storage and clears importing flag`() = runTest(testDispatcher) {
        val updatedStorage = StorageBreakdown(profileBytes = 42_000L)
        coEvery { importProfileAvatar("content://media/avatar.jpg") } returns Try.Success("profile/avatar.jpg")
        coEvery { getStorageBreakdown() } returnsMany listOf(
            Try.Success(StorageBreakdown()),
            Try.Success(updatedStorage),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.importAvatarPhoto("content://media/avatar.jpg")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isImportingAvatar)
        assertEquals(
            ProfileStatusMessage.Resource(StringsR.string.profile_status_photo_updated),
            viewModel.uiState.value.statusMessage,
        )
        assertEquals(updatedStorage, viewModel.uiState.value.storageBreakdown)
        coVerify(exactly = 1) { importProfileAvatar("content://media/avatar.jpg") }
    }

    @Test
    fun `importAvatarPhoto posts error message on failure`() = runTest(testDispatcher) {
        coEvery { importProfileAvatar("content://media/bad.jpg") } returns
            Try.Failure(AppError.Storage("No se pudo leer la imagen."))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.importAvatarPhoto("content://media/bad.jpg")
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isImportingAvatar)
        assertEquals(
            ProfileStatusMessage.Text("No se pudo leer la imagen."),
            viewModel.uiState.value.statusMessage,
        )
    }

    @Test
    fun `clearAvatarPhoto refreshes storage and posts confirmation`() = runTest(testDispatcher) {
        coEvery { clearProfileAvatar() } returns Try.Success(Unit)

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.clearAvatarPhoto()
        advanceUntilIdle()

        assertEquals(
            ProfileStatusMessage.Resource(StringsR.string.profile_status_photo_removed),
            viewModel.uiState.value.statusMessage,
        )
        coVerify(exactly = 1) { clearProfileAvatar() }
        coVerify(exactly = 2) { getStorageBreakdown() }
    }

    @Test
    fun `toggleGoal adds and removes goals and reverts on failure`() = runTest(testDispatcher) {
        overviewFlow.value = ProfileOverview(selectedGoals = setOf(UserGoal.GRATITUDE))
        coEvery { updateSelectedGoals(setOf(UserGoal.GRATITUDE, UserGoal.GOALS)) } returns Try.Success(Unit)
        coEvery { updateSelectedGoals(setOf(UserGoal.GRATITUDE)) } returns
            Try.Failure(AppError.Storage("Error al guardar."))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.toggleGoal(UserGoal.GOALS)
        advanceUntilIdle()

        assertEquals(setOf(UserGoal.GRATITUDE, UserGoal.GOALS), viewModel.uiState.value.overview.selectedGoals)
        coVerify(exactly = 1) { updateSelectedGoals(setOf(UserGoal.GRATITUDE, UserGoal.GOALS)) }

        viewModel.toggleGoal(UserGoal.GOALS)
        advanceUntilIdle()

        assertEquals(setOf(UserGoal.GRATITUDE, UserGoal.GOALS), viewModel.uiState.value.overview.selectedGoals)
        assertEquals(
            ProfileStatusMessage.Text("Error al guardar."),
            viewModel.uiState.value.statusMessage,
        )
    }

    @Test
    fun `setWeeklyGoalDays updates valid value and surfaces error for invalid value`() = runTest(testDispatcher) {
        coEvery { updateWeeklyGoal(5) } returns Try.Success(Unit)
        coEvery { updateWeeklyGoal(9) } returns
            Try.Failure(AppError.Validation("La meta semanal debe estar entre 1 y 7 días."))

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.setWeeklyGoalDays(5)
        advanceUntilIdle()

        assertEquals(5, viewModel.uiState.value.overview.profile.weeklyGoalDays)
        assertNull(viewModel.uiState.value.statusMessage)

        viewModel.setWeeklyGoalDays(9)
        advanceUntilIdle()

        assertEquals(5, viewModel.uiState.value.overview.profile.weeklyGoalDays)
        assertEquals(
            ProfileStatusMessage.Text("La meta semanal debe estar entre 1 y 7 días."),
            viewModel.uiState.value.statusMessage,
        )
    }

    @Test
    fun `openStorageSheet refreshes storage breakdown and dismissStorageSheet closes it`() = runTest(testDispatcher) {
        val refreshed = StorageBreakdown(
            imagesBytes = 10_000L,
            videosBytes = 25_000L,
            imagesCount = 2,
            videosCount = 1,
        )
        coEvery { getStorageBreakdown() } returnsMany listOf(
            Try.Success(StorageBreakdown()),
            Try.Success(refreshed),
        )

        val viewModel = createViewModel()
        advanceUntilIdle()

        viewModel.openStorageSheet()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.showStorageSheet)
        assertEquals(refreshed, viewModel.uiState.value.storageBreakdown)

        viewModel.dismissStorageSheet()
        assertFalse(viewModel.uiState.value.showStorageSheet)

        viewModel.clearStatusMessage()
        assertNull(viewModel.uiState.value.statusMessage)
    }
}
