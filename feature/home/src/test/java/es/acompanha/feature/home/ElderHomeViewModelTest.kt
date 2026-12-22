package es.acompanha.feature.home

import es.acompanha.domain.model.Occurrence
import es.acompanha.domain.model.OccurrenceStatus
import es.acompanha.domain.model.User
import es.acompanha.domain.repository.OccurrenceRepository
import es.acompanha.domain.repository.UserRepository
import es.acompanha.domain.usecase.EnsureLocalUserUseCase
import es.acompanha.domain.usecase.ObserveNextOccurrenceUseCase
import es.acompanha.domain.usecase.ObserveTodayOccurrencesUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ElderHomeViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_hasGreetingAndDate() {
        val userRepo = FakeUserRepository()
        val occurrenceRepo = FakeOccurrenceRepository()
        val viewModel = ElderHomeViewModel(
            ensureLocalUser = EnsureLocalUserUseCase(userRepo),
            observeTodayOccurrences = ObserveTodayOccurrencesUseCase(occurrenceRepo),
            observeNextOccurrence = ObserveNextOccurrenceUseCase(occurrenceRepo),
        )

        val state = viewModel.uiState.value
        assertTrue(state.greeting.isNotBlank())
        assertTrue(state.formattedDate.isNotBlank())
    }
}

private class FakeUserRepository : UserRepository {
    private val users = mutableMapOf<String, User>()

    override fun observeUsers(): Flow<List<User>> = MutableStateFlow(users.values.toList())

    override suspend fun getUser(id: String): User? = users[id]

    override suspend fun upsert(user: User) {
        users[user.id] = user
    }
}

private class FakeOccurrenceRepository : OccurrenceRepository {
    override fun observeForDay(
        ownerUserId: String,
        dayStartMillis: Long,
        dayEndMillis: Long,
    ): Flow<List<Occurrence>> = flowOf(emptyList())

    override fun observeNext(ownerUserId: String, fromEpochMillis: Long): Flow<Occurrence?> =
        flowOf(null)

    override fun observeUpcoming(ownerUserId: String, fromEpochMillis: Long): Flow<List<Occurrence>> =
        flowOf(emptyList())

    override suspend fun setNotificationEnabled(id: String, enabled: Boolean) = Unit

    override suspend fun getOccurrence(id: String): Occurrence? = null

    override suspend fun getSchedulable(fromEpochMillis: Long): List<Occurrence> = emptyList()

    override suspend fun getOpenBySource(sourceId: String): List<Occurrence> = emptyList()

    override suspend fun upsert(occurrence: Occurrence) = Unit

    override suspend fun upsertAll(occurrences: List<Occurrence>) = Unit

    override suspend fun updateStatus(
        id: String,
        status: OccurrenceStatus,
        completedAtEpochMillis: Long?,
    ) = Unit

    override suspend fun deleteBySource(sourceId: String) = Unit

    override suspend fun deleteOpenBySource(sourceId: String, fromEpochMillis: Long) = Unit
}
