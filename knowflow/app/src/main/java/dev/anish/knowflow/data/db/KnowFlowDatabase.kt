package dev.anish.knowflow.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        NoteEntity::class,
        TagEntity::class,
        NoteTagCrossRef::class,
        NoteLinkEntity::class,
        NoteFtsEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class KnowFlowDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun tagDao(): TagDao
    abstract fun noteLinkDao(): NoteLinkDao
}
