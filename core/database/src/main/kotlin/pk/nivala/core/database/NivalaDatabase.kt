package pk.nivala.core.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import pk.nivala.core.database.dao.DiaryDao
import pk.nivala.core.database.dao.FoodDao
import pk.nivala.core.database.entity.FoodEntity
import pk.nivala.core.database.entity.LogEntryEntity
import pk.nivala.core.database.entity.MetaEntity
import pk.nivala.core.database.entity.WaterEntity
import pk.nivala.core.database.entity.WeightEntity

@Database(
    entities = [FoodEntity::class, LogEntryEntity::class, WeightEntity::class, WaterEntity::class, MetaEntity::class],
    version = 3,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)],
)
abstract class NivalaDatabase : RoomDatabase() {
    abstract val foodDao: FoodDao
    abstract val diaryDao: DiaryDao

    companion object {
        const val NAME = "nivala.db"
    }
}
