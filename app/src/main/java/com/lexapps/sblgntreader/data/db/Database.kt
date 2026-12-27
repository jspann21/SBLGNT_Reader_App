package com.lexapps.sblgntreader.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BookEntity::class,
        ChapterEntity::class,
        VerseEntity::class,
        ParagraphEntity::class,
        VocabMetadataEntity::class,
        WordEntity::class,
        WordCountEntity::class,
        GlobalStatEntity::class,
        ProperNounForm::class,
        BookWordTotal::class,
        BookLemmaStat::class,
        PosLemmaStat::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(VocabularyLevelsConverter::class)
abstract class SblgntDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun chapterDao(): ChapterDao
    abstract fun verseDao(): VerseDao
    abstract fun paragraphDao(): ParagraphDao
    abstract fun vocabMetadataDao(): VocabMetadataDao
    abstract fun statsDao(): StatsDao
    abstract fun wordDao(): WordDao

    companion object {
        private const val ASSET = "database/sblgnt_data.db"
        private val corpusFile = Regex("corpus(-[0-9a-f]{16})?\\.db")

        fun build(context: Context): SblgntDatabase {
            val app = context.applicationContext
            // Course changes replace the bundled data without changing Room's schema.
            val digest = app.assets.open("$ASSET.sha256").bufferedReader().use { it.readText() }
            val name = "corpus-${digest.take(16)}.db"
            require(corpusFile.matches(name))
            return Room.databaseBuilder(app, SblgntDatabase::class.java, name)
                .createFromAsset(ASSET)
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        // Retire only old corpus copies after Room opens the replacement.
                        for (file in app.databaseList()) {
                            if (file != name && corpusFile.matches(file)) app.deleteDatabase(file)
                        }
                    }
                })
                .build()
        }
    }
}
