package es.acompanha.data.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import es.acompanha.data.local.AcompanhaDatabase
import es.acompanha.data.local.dao.EventDao
import es.acompanha.data.local.dao.AutonomyDao
import es.acompanha.data.local.dao.ContactDao
import es.acompanha.data.local.dao.FamilyLinkDao
import es.acompanha.data.local.dao.FamilyDao
import es.acompanha.data.local.dao.HistoryDao
import es.acompanha.data.local.dao.MedicationDao
import es.acompanha.data.local.dao.OccurrenceDao
import es.acompanha.data.local.dao.ReminderDao
import es.acompanha.data.local.dao.SyncQueueDao
import es.acompanha.data.local.dao.UserDao
import es.acompanha.data.repository.EventRepositoryImpl
import es.acompanha.data.repository.AutonomyRepositoryImpl
import es.acompanha.data.repository.ContactRepositoryImpl
import es.acompanha.data.repository.FamilyLinkRepositoryImpl
import es.acompanha.data.repository.FamilyRepositoryImpl
import es.acompanha.data.repository.HistoryRepositoryImpl
import es.acompanha.data.repository.MedicationRepositoryImpl
import es.acompanha.data.repository.OccurrenceRepositoryImpl
import es.acompanha.data.repository.ReminderRepositoryImpl
import es.acompanha.data.repository.SyncQueueRepositoryImpl
import es.acompanha.data.repository.UserRepositoryImpl
import es.acompanha.domain.repository.EventRepository
import es.acompanha.domain.repository.AutonomyRepository
import es.acompanha.domain.repository.ContactRepository
import es.acompanha.domain.repository.FamilyLinkRepository
import es.acompanha.domain.repository.FamilyRepository
import es.acompanha.domain.repository.HistoryRepository
import es.acompanha.domain.repository.MedicationRepository
import es.acompanha.domain.repository.OccurrenceRepository
import es.acompanha.domain.repository.ReminderRepository
import es.acompanha.domain.repository.SyncQueueRepository
import es.acompanha.domain.repository.UserRepository
import es.acompanha.domain.usecase.ConfirmOccurrenceUseCase
import es.acompanha.domain.usecase.ObserveSelfManagementPermissionsUseCase
import es.acompanha.domain.usecase.UpdateSelfManagementPermissionsUseCase
import es.acompanha.domain.usecase.AcceptFamilyLinkUseCase
import es.acompanha.domain.usecase.CreateFamilyLinkUseCase
import es.acompanha.domain.usecase.ObserveFamilyLinkUseCase
import es.acompanha.domain.usecase.RevokeFamilyLinkUseCase
import es.acompanha.domain.usecase.CreateUserUseCase
import es.acompanha.domain.usecase.ObserveContactsUseCase
import es.acompanha.domain.usecase.UpsertContactUseCase
import es.acompanha.domain.usecase.DeleteContactUseCase
import es.acompanha.domain.usecase.DeleteEventUseCase
import es.acompanha.domain.usecase.DeleteMedicationUseCase
import es.acompanha.domain.usecase.DeleteReminderUseCase
import es.acompanha.domain.usecase.EnsureLocalUserUseCase
import es.acompanha.domain.usecase.GetReminderUseCase
import es.acompanha.domain.usecase.MarkOccurrenceDueUseCase
import es.acompanha.domain.usecase.ObserveEventsUseCase
import es.acompanha.domain.usecase.ObserveMedicationsUseCase
import es.acompanha.domain.usecase.ObserveNextOccurrenceUseCase
import es.acompanha.domain.usecase.ObserveUpcomingOccurrencesUseCase
import es.acompanha.domain.usecase.SetOccurrenceNotificationUseCase
import es.acompanha.domain.usecase.ObserveRemindersUseCase
import es.acompanha.domain.usecase.ObserveTodayOccurrencesUseCase
import es.acompanha.domain.usecase.ObserveUsersUseCase
import es.acompanha.domain.usecase.RescheduleAllRemindersUseCase
import es.acompanha.domain.usecase.RescheduleAllActivitiesUseCase
import es.acompanha.domain.usecase.SnoozeOccurrenceUseCase
import es.acompanha.domain.usecase.UpsertEventUseCase
import es.acompanha.domain.usecase.UpsertMedicationUseCase
import es.acompanha.domain.usecase.UpsertReminderUseCase
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS autonomy_permissions (
                    ownerUserId TEXT NOT NULL PRIMARY KEY,
                    reminders INTEGER NOT NULL DEFAULT 0,
                    medications INTEGER NOT NULL DEFAULT 0,
                    calendar INTEGER NOT NULL DEFAULT 0
                )""".trimIndent(),
            )
        }
    }

    private val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS family_links (
                    id TEXT NOT NULL PRIMARY KEY,
                    elderUserId TEXT NOT NULL,
                    familyUserId TEXT NOT NULL,
                    inviteCode TEXT NOT NULL,
                    status TEXT NOT NULL,
                    createdAtEpochMillis INTEGER NOT NULL
                )""".trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_family_links_inviteCode ON family_links(inviteCode)")
        }
    }

    private val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE occurrences ADD COLUMN notificationEnabled INTEGER NOT NULL DEFAULT 1")
            db.execSQL(
                """CREATE TABLE IF NOT EXISTS contacts (
                    id TEXT NOT NULL PRIMARY KEY,
                    name TEXT NOT NULL,
                    phoneNumber TEXT NOT NULL,
                    notes TEXT,
                    createdAtEpochMillis INTEGER NOT NULL
                )""".trimIndent(),
            )
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AcompanhaDatabase =
        Room.databaseBuilder(
            context,
            AcompanhaDatabase::class.java,
            "acompanha.db",
        ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()

    @Provides fun provideUserDao(db: AcompanhaDatabase): UserDao = db.userDao()
    @Provides fun provideFamilyDao(db: AcompanhaDatabase): FamilyDao = db.familyDao()
    @Provides fun provideFamilyLinkDao(db: AcompanhaDatabase): FamilyLinkDao = db.familyLinkDao()
    @Provides fun provideAutonomyDao(db: AcompanhaDatabase): AutonomyDao = db.autonomyDao()
    @Provides fun provideReminderDao(db: AcompanhaDatabase): ReminderDao = db.reminderDao()
    @Provides fun provideMedicationDao(db: AcompanhaDatabase): MedicationDao = db.medicationDao()
    @Provides fun provideEventDao(db: AcompanhaDatabase): EventDao = db.eventDao()
    @Provides fun provideOccurrenceDao(db: AcompanhaDatabase): OccurrenceDao = db.occurrenceDao()
    @Provides fun provideHistoryDao(db: AcompanhaDatabase): HistoryDao = db.historyDao()
    @Provides fun provideSyncQueueDao(db: AcompanhaDatabase): SyncQueueDao = db.syncQueueDao()
    @Provides fun provideContactDao(db: AcompanhaDatabase): ContactDao = db.contactDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds @Singleton
    abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository

    @Binds @Singleton
    abstract fun bindFamilyRepository(impl: FamilyRepositoryImpl): FamilyRepository

    @Binds @Singleton
    abstract fun bindFamilyLinkRepository(impl: FamilyLinkRepositoryImpl): FamilyLinkRepository

    @Binds @Singleton
    abstract fun bindAutonomyRepository(impl: AutonomyRepositoryImpl): AutonomyRepository

    @Binds @Singleton
    abstract fun bindContactRepository(impl: ContactRepositoryImpl): ContactRepository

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
    fun provideObserveContacts(repository: es.acompanha.domain.repository.ContactRepository) =
        ObserveContactsUseCase(repository)

    @Provides
    fun provideUpsertContact(repository: es.acompanha.domain.repository.ContactRepository) =
        UpsertContactUseCase(repository)

    @Provides
    fun provideDeleteContact(repository: es.acompanha.domain.repository.ContactRepository) =
        DeleteContactUseCase(repository)

    @Provides
    fun provideObserveFamilyLink(repo: FamilyLinkRepository) = ObserveFamilyLinkUseCase(repo)

    @Provides
    fun provideCreateFamilyLink(repo: FamilyLinkRepository) = CreateFamilyLinkUseCase(repo)

    @Provides
    fun provideAcceptFamilyLink(repo: FamilyLinkRepository) = AcceptFamilyLinkUseCase(repo)

    @Provides
    fun provideRevokeFamilyLink(repo: FamilyLinkRepository) = RevokeFamilyLinkUseCase(repo)

    @Provides
    fun provideObserveUsers(repo: UserRepository) = ObserveUsersUseCase(repo)

    @Provides
    fun provideObserveSelfManagementPermissions(repo: AutonomyRepository) =
        ObserveSelfManagementPermissionsUseCase(repo)

    @Provides
    fun provideUpdateSelfManagementPermissions(repo: AutonomyRepository) =
        UpdateSelfManagementPermissionsUseCase(repo)

    @Provides
    fun provideEnsureLocalUser(repo: UserRepository) = EnsureLocalUserUseCase(repo)

    @Provides
    fun provideCreateUser(repo: UserRepository) = CreateUserUseCase(repo)

    @Provides
    fun provideObserveReminders(repo: ReminderRepository) = ObserveRemindersUseCase(repo)

    @Provides
    fun provideObserveMedications(repo: MedicationRepository) = ObserveMedicationsUseCase(repo)

    @Provides
    fun provideObserveEvents(repo: EventRepository) = ObserveEventsUseCase(repo)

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
    fun provideObserveUpcoming(
        occurrenceRepository: OccurrenceRepository,
    ) = ObserveUpcomingOccurrencesUseCase(occurrenceRepository)

    @Provides
    fun provideSetOccurrenceNotification(
        occurrenceRepository: OccurrenceRepository,
    ) = SetOccurrenceNotificationUseCase(occurrenceRepository)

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

    @Provides
    fun provideUpsertMedication(
        medicationRepository: MedicationRepository,
        occurrenceRepository: OccurrenceRepository,
        historyRepository: HistoryRepository,
    ) = UpsertMedicationUseCase(medicationRepository, occurrenceRepository, historyRepository)

    @Provides
    fun provideDeleteMedication(
        medicationRepository: MedicationRepository,
        occurrenceRepository: OccurrenceRepository,
        historyRepository: HistoryRepository,
    ) = DeleteMedicationUseCase(medicationRepository, occurrenceRepository, historyRepository)

    @Provides
    fun provideUpsertEvent(
        eventRepository: EventRepository,
        occurrenceRepository: OccurrenceRepository,
        historyRepository: HistoryRepository,
    ) = UpsertEventUseCase(eventRepository, occurrenceRepository, historyRepository)

    @Provides
    fun provideDeleteEvent(
        eventRepository: EventRepository,
        occurrenceRepository: OccurrenceRepository,
        historyRepository: HistoryRepository,
    ) = DeleteEventUseCase(eventRepository, occurrenceRepository, historyRepository)

    @Provides
    fun provideRescheduleAllActivities(
        rescheduleReminders: RescheduleAllRemindersUseCase,
        medicationRepository: MedicationRepository,
        eventRepository: EventRepository,
        occurrenceRepository: OccurrenceRepository,
    ) = RescheduleAllActivitiesUseCase(
        rescheduleReminders,
        medicationRepository,
        eventRepository,
        occurrenceRepository,
    )

}
