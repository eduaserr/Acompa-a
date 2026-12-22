package es.acompanha.data.di

import android.content.Context
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import es.acompanha.data.local.AcompanhaDatabase
import es.acompanha.data.local.dao.EventDao
import es.acompanha.data.local.dao.FamilyDao
import es.acompanha.data.local.dao.HistoryDao
import es.acompanha.data.local.dao.MedicationDao
import es.acompanha.data.local.dao.OccurrenceDao
import es.acompanha.data.local.dao.ReminderDao
import es.acompanha.data.local.dao.SyncQueueDao
import es.acompanha.data.local.dao.UserDao
import es.acompanha.data.repository.EventRepositoryImpl
import es.acompanha.data.repository.FamilyRepositoryImpl
import es.acompanha.data.repository.HistoryRepositoryImpl
import es.acompanha.data.repository.MedicationRepositoryImpl
import es.acompanha.data.repository.OccurrenceRepositoryImpl
import es.acompanha.data.repository.ReminderRepositoryImpl
import es.acompanha.data.repository.SyncQueueRepositoryImpl
import es.acompanha.data.repository.UserRepositoryImpl
import es.acompanha.domain.repository.EventRepository
import es.acompanha.domain.repository.FamilyRepository
import es.acompanha.domain.repository.HistoryRepository
import es.acompanha.domain.repository.MedicationRepository
import es.acompanha.domain.repository.OccurrenceRepository
import es.acompanha.domain.repository.ReminderRepository
import es.acompanha.domain.repository.SyncQueueRepository
import es.acompanha.domain.repository.UserRepository
import es.acompanha.domain.usecase.ConfirmOccurrenceUseCase
import es.acompanha.domain.usecase.CreateUserUseCase
import es.acompanha.domain.usecase.DeleteReminderUseCase
import es.acompanha.domain.usecase.EnsureLocalUserUseCase
import es.acompanha.domain.usecase.GetReminderUseCase
import es.acompanha.domain.usecase.MarkOccurrenceDueUseCase
import es.acompanha.domain.usecase.ObserveNextOccurrenceUseCase
import es.acompanha.domain.usecase.ObserveRemindersUseCase
import es.acompanha.domain.usecase.ObserveTodayOccurrencesUseCase
import es.acompanha.domain.usecase.ObserveUsersUseCase
import es.acompanha.domain.usecase.RescheduleAllRemindersUseCase
import es.acompanha.domain.usecase.SnoozeOccurrenceUseCase
import es.acompanha.domain.usecase.UpsertReminderUseCase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AcompanhaDatabase =
        Room.databaseBuilder(
            context,
            AcompanhaDatabase::class.java,
            "acompanha.db",
        ).fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides fun provideUserDao(db: AcompanhaDatabase): UserDao = db.userDao()
    @Provides fun provideFamilyDao(db: AcompanhaDatabase): FamilyDao = db.familyDao()
    @Provides fun provideReminderDao(db: AcompanhaDatabase): ReminderDao = db.reminderDao()
    @Provides fun provideMedicationDao(db: AcompanhaDatabase): MedicationDao = db.medicationDao()
    @Provides fun provideEventDao(db: AcompanhaDatabase): EventDao = db.eventDao()
    @Provides fun provideOccurrenceDao(db: AcompanhaDatabase): OccurrenceDao = db.occurrenceDao()
    @Provides fun provideHistoryDao(db: AcompanhaDatabase): HistoryDao = db.historyDao()
    @Provides fun provideSyncQueueDao(db: AcompanhaDatabase): SyncQueueDao = db.syncQueueDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds @Singleton
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository

    @Binds @Singleton
    abstract fun bindFamilyRepository(impl: FamilyRepositoryImpl): FamilyRepository

    @Binds @Singleton
    abstract fun bindReminderRepository(impl: ReminderRepositoryImpl): ReminderRepository

    @Binds @Singleton
    abstract fun bindMedicationRepository(impl: MedicationRepositoryImpl): MedicationRepository

    @Binds @Singleton
    abstract fun bindEventRepository(impl: EventRepositoryImpl): EventRepository

    @Binds @Singleton
    abstract fun bindOccurrenceRepository(impl: OccurrenceRepositoryImpl): OccurrenceRepository

    @Binds @Singleton
    abstract fun bindHistoryRepository(impl: HistoryRepositoryImpl): HistoryRepository

    @Binds @Singleton
    abstract fun bindSyncQueueRepository(impl: SyncQueueRepositoryImpl): SyncQueueRepository
}

@Module
@InstallIn(SingletonComponent::class)
object UseCaseModule {

    @Provides
    fun provideObserveUsers(repo: UserRepository) = ObserveUsersUseCase(repo)

    @Provides
    fun provideEnsureLocalUser(repo: UserRepository) = EnsureLocalUserUseCase(repo)

    @Provides
    fun provideCreateUser(repo: UserRepository) = CreateUserUseCase(repo)

    @Provides
    fun provideObserveReminders(repo: ReminderRepository) = ObserveRemindersUseCase(repo)

    @Provides
    fun provideGetReminder(repo: ReminderRepository) = GetReminderUseCase(repo)

    @Provides
    fun provideUpsertReminder(
        reminderRepository: ReminderRepository,
        occurrenceRepository: OccurrenceRepository,
        historyRepository: HistoryRepository,
    ) = UpsertReminderUseCase(reminderRepository, occurrenceRepository, historyRepository)

    @Provides
    fun provideDeleteReminder(
        reminderRepository: ReminderRepository,
        occurrenceRepository: OccurrenceRepository,
        historyRepository: HistoryRepository,
    ) = DeleteReminderUseCase(reminderRepository, occurrenceRepository, historyRepository)

    @Provides
    fun provideObserveToday(
        occurrenceRepository: OccurrenceRepository,
    ) = ObserveTodayOccurrencesUseCase(occurrenceRepository)

    @Provides
    fun provideObserveNext(
        occurrenceRepository: OccurrenceRepository,
    ) = ObserveNextOccurrenceUseCase(occurrenceRepository)

    @Provides
    fun provideConfirmOccurrence(
        occurrenceRepository: OccurrenceRepository,
        historyRepository: HistoryRepository,
    ) = ConfirmOccurrenceUseCase(occurrenceRepository, historyRepository)

    @Provides
    fun provideMarkOccurrenceDue(
        occurrenceRepository: OccurrenceRepository,
        historyRepository: HistoryRepository,
    ) = MarkOccurrenceDueUseCase(occurrenceRepository, historyRepository)

    @Provides
    fun provideSnoozeOccurrence(
        occurrenceRepository: OccurrenceRepository,
        historyRepository: HistoryRepository,
    ) = SnoozeOccurrenceUseCase(occurrenceRepository, historyRepository)

    @Provides
    fun provideRescheduleAllReminders(
        reminderRepository: ReminderRepository,
        occurrenceRepository: OccurrenceRepository,
    ) = RescheduleAllRemindersUseCase(reminderRepository, occurrenceRepository)
}
