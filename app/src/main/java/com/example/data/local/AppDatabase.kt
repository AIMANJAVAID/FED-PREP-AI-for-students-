package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        StudentProfileEntity::class,
        ResearchSessionEntity::class,
        QuizEntity::class,
        McqQuestionEntity::class,
        QuizAttemptEntity::class,
        QuestionResponseEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studentProfileDao(): StudentProfileDao
    abstract fun researchSessionDao(): ResearchSessionDao
    abstract fun quizDao(): QuizDao
    abstract fun quizAttemptDao(): QuizAttemptDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE student_profile ADD COLUMN firebaseUid TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE student_profile ADD COLUMN curriculumTrack TEXT NOT NULL DEFAULT 'REGULAR_NEW_SCHEME'")
                db.execSQL("ALTER TABLE student_profile ADD COLUMN selectedSubjectIdsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE student_profile ADD COLUMN onboardingCompleted INTEGER NOT NULL DEFAULT 1")

                db.execSQL("ALTER TABLE research_sessions ADD COLUMN curriculumName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE research_sessions ADD COLUMN curriculumVersion TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE research_sessions ADD COLUMN officialSourceUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE research_sessions ADD COLUMN sourcePublicationDate TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE research_sessions ADD COLUMN applicableExamYear TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE research_sessions ADD COLUMN verificationDate TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE quizzes ADD COLUMN curriculumVersion TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE quiz_attempts ADD COLUMN classLevel INTEGER NOT NULL DEFAULT 9")
                db.execSQL("ALTER TABLE quiz_attempts ADD COLUMN academicSession TEXT NOT NULL DEFAULT '2026-2027'")
                db.execSQL("ALTER TABLE quiz_attempts ADD COLUMN curriculumVersion TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE student_profile ADD COLUMN email TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE student_profile ADD COLUMN photoUrl TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "fedprep_fbise_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
