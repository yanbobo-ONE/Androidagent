package com.yanbo.androidagent.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(database: SupportSQLiteDatabase) {
        database.execSQL("""
            CREATE TABLE IF NOT EXISTS `task_run` (
                `runId` TEXT NOT NULL,
                `taskId` TEXT NOT NULL,
                `startedAtEpochMs` INTEGER NOT NULL,
                `finishedAtEpochMs` INTEGER,
                `status` TEXT NOT NULL,
                `finalState` TEXT,
                `deviceSummary` TEXT,
                `clickCount` INTEGER NOT NULL DEFAULT 0,
                `successCount` INTEGER NOT NULL DEFAULT 0,
                `failureCount` INTEGER NOT NULL DEFAULT 0,
                `durationMs` INTEGER NOT NULL DEFAULT 0,
                PRIMARY KEY(`runId`)
            )
        """)
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_task_run_startedAtEpochMs` ON `task_run` (`startedAtEpochMs`)")
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_task_run_status` ON `task_run` (`status`, `startedAtEpochMs`)")
        database.execSQL("""
            CREATE TABLE IF NOT EXISTS `run_artifact` (
                `artifactId` TEXT NOT NULL,
                `runId` TEXT NOT NULL,
                `type` TEXT NOT NULL,
                `relativePath` TEXT NOT NULL,
                `sha256` TEXT,
                `createdAtEpochMs` INTEGER NOT NULL,
                `retentionExpiresAtEpochMs` INTEGER,
                PRIMARY KEY(`artifactId`)
            )
        """)
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_run_artifact_runId` ON `run_artifact` (`runId`, `createdAtEpochMs`)")
        database.execSQL("CREATE INDEX IF NOT EXISTS `index_run_artifact_type` ON `run_artifact` (`type`, `createdAtEpochMs`)")
    }
}
