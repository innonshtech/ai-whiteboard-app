package com.avitrisphare.whiteboard.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [NoteEntity::class, FolderEntity::class, ThreeDModelEntity::class, ThreeDModelPartEntity::class],
    version = 7,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class NoteDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun folderDao(): FolderDao
    abstract fun threeDModelDao(): ThreeDModelDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE notes ADD COLUMN tags TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE notes ADD COLUMN folder TEXT NOT NULL DEFAULT ''")
            }
        }
        
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            }
        }
        
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN canvasBackground TEXT NOT NULL DEFAULT 'dark'")
            }
        }
        
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `folders` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `parentId` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `folderId` TEXT")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `sourceUri` TEXT")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `contentJson` TEXT")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `subtitle` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `three_d_models` (" +
                        "`id` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`category` TEXT NOT NULL, " +
                        "`description` TEXT NOT NULL, " +
                        "`version` INTEGER NOT NULL, " +
                        "`remoteGlbUrl` TEXT NOT NULL, " +
                        "`thumbnailUrl` TEXT, " +
                        "`localGlbPath` TEXT, " +
                        "`fileSizeBytes` INTEGER NOT NULL, " +
                        "`checksumSha256` TEXT NOT NULL, " +
                        "`defaultAnimation` TEXT, " +
                        "`supportedAnimationsJson` TEXT NOT NULL, " +
                        "`supportsAnimation` INTEGER NOT NULL, " +
                        "`isDownloaded` INTEGER NOT NULL, " +
                        "`isActive` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_three_d_models_category_isActive` " +
                        "ON `three_d_models` (`category`, `isActive`)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `model_parts` (" +
                        "`partId` TEXT NOT NULL, " +
                        "`modelId` TEXT NOT NULL, " +
                        "`nodeName` TEXT NOT NULL, " +
                        "`label` TEXT NOT NULL, " +
                        "`description` TEXT NOT NULL, " +
                        "`hotspotEnabled` INTEGER NOT NULL, " +
                        "`hotspotOffsetJson` TEXT, " +
                        "`sortOrder` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`partId`, `modelId`), " +
                        "FOREIGN KEY(`modelId`) REFERENCES `three_d_models`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_model_parts_modelId` " +
                        "ON `model_parts` (`modelId`)"
                )
            }
        }
    }
}
