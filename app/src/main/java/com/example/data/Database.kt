package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "generations")
data class GujaratiPostGeneration(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val topic: String,
    val timestamp: Long = System.currentTimeMillis(),
    
    // Reel Data
    val reelImageDirection: String,
    val reelTitle: String,
    val reelPointsString: String, // Comma or special separator delimited points
    val reelCta: String,
    
    // Post Data
    val postTitle: String,
    val postParagraph: String,
    
    // SEO Data
    val keywordsString: String,
    val hashtagsString: String
) {
    // Helper to get reel points list
    fun getReelPoints(): List<String> {
        if (reelPointsString.isEmpty()) return emptyList()
        return reelPointsString.split("|||")
    }

    // Helper to get keywords list
    fun getKeywords(): List<String> {
        if (keywordsString.isEmpty()) return emptyList()
        return keywordsString.split("|||")
    }

    // Helper to get hashtags list
    fun getHashtags(): List<String> {
        if (hashtagsString.isEmpty()) return emptyList()
        return hashtagsString.split("|||")
    }
}

@Dao
interface GujaratiPostDao {
    @Query("SELECT * FROM generations ORDER BY timestamp DESC")
    fun getAllGenerations(): Flow<List<GujaratiPostGeneration>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGeneration(generation: GujaratiPostGeneration): Long

    @Query("DELETE FROM generations WHERE id = :id")
    suspend fun deleteGeneration(id: Int)

    @Query("DELETE FROM generations")
    suspend fun clearAll()
}

@Database(entities = [GujaratiPostGeneration::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun postDao(): GujaratiPostDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "gujarati_social_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
