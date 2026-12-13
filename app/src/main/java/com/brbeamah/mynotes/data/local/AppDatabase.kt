package com.brbeamah.mynotes.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.brbeamah.mynotes.data.model.IntervalUnit
import com.brbeamah.mynotes.data.model.MediaOwnerType
import com.brbeamah.mynotes.data.model.TaskType

class Converters {
    @TypeConverter
    fun fromTaskType(value: TaskType): String = value.name

    @TypeConverter
    fun toTaskType(value: String): TaskType = TaskType.valueOf(value)

    @TypeConverter
    fun fromIntervalUnit(value: IntervalUnit?): String? = value?.name

    @TypeConverter
    fun toIntervalUnit(value: String?): IntervalUnit? = value?.let { IntervalUnit.valueOf(it) }

    @TypeConverter
    fun fromMediaOwnerType(value: MediaOwnerType): String = value.name

    @TypeConverter
    fun toMediaOwnerType(value: String): MediaOwnerType = MediaOwnerType.valueOf(value)
}

@Database(
    entities = [
        TagGroupEntity::class,
        TagEntity::class,
        TaskEntity::class,
        TaskTagCrossRef::class,
        ReferenceSpecEntity::class,
        MaintenanceLogEntity::class,
        NoteEntity::class,
        NoteTagCrossRef::class,
        MediaAttachmentEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun myNotesDao(): MyNotesDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "mynotes.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
