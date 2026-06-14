package dev.anish.accesscheck.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

@Database(
    entities = [
        AuditEntity::class,
        AuditItemEntity::class,
        TemplateEntity::class,
        SavedCheckEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AccessCheckDatabase : RoomDatabase() {
    abstract fun auditDao(): AuditDao
    abstract fun auditItemDao(): AuditItemDao
    abstract fun templateDao(): TemplateDao
    abstract fun savedCheckDao(): SavedCheckDao
}

class Converters {
    @TypeConverter
    fun fromItemStatus(value: ItemStatus): String = value.name

    @TypeConverter
    fun toItemStatus(value: String): ItemStatus = ItemStatus.valueOf(value)
}
