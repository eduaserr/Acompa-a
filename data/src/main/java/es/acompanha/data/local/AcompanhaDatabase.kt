package es.acompanha.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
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
import es.acompanha.data.local.entity.EventEntity
import es.acompanha.data.local.entity.AutonomyPermissionsEntity
import es.acompanha.data.local.entity.ContactEntity
import es.acompanha.data.local.entity.FamilyLinkEntity
import es.acompanha.data.local.entity.FamilyGroupEntity
import es.acompanha.data.local.entity.GroupMemberEntity
import es.acompanha.data.local.entity.MedicationEntity
import es.acompanha.data.local.entity.MedicationScheduleEntity
import es.acompanha.data.local.entity.OccurrenceEntity
import es.acompanha.data.local.entity.ReminderEntity
import es.acompanha.data.local.entity.ReminderHistoryEntity
import es.acompanha.data.local.entity.SyncQueueEntity
import es.acompanha.data.local.entity.UserEntity

@Database(
    entities = [
        UserEntity::class,
        AutonomyPermissionsEntity::class,
        FamilyLinkEntity::class,
        FamilyGroupEntity::class,
        GroupMemberEntity::class,
        ReminderEntity::class,
        MedicationEntity::class,
        MedicationScheduleEntity::class,
        EventEntity::class,
        OccurrenceEntity::class,
        ReminderHistoryEntity::class,
        SyncQueueEntity::class,
        ContactEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class AcompanhaDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun familyDao(): FamilyDao
    abstract fun autonomyDao(): AutonomyDao
    abstract fun familyLinkDao(): FamilyLinkDao
    abstract fun reminderDao(): ReminderDao
    abstract fun medicationDao(): MedicationDao
    abstract fun eventDao(): EventDao
    abstract fun occurrenceDao(): OccurrenceDao
    abstract fun historyDao(): HistoryDao
    abstract fun syncQueueDao(): SyncQueueDao
    abstract fun contactDao(): ContactDao
}
