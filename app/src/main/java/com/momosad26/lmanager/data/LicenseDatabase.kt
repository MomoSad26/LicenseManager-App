package com.momosad26.lmanager.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "app_profiles")
data class AppProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val packageId: String,
    val keyAlias: String,
    val createdAt: Long
)

@Entity(
    tableName = "issued_licenses",
    indices = [Index(value = ["appId"]), Index(value = ["issuedAt"])]
)
data class IssuedLicenseEntity(
    @PrimaryKey val licenseId: String,
    val appId: String,
    val customerName: String,
    val deviceCode: String,
    val issuedAt: Long,
    val expiresAt: Long?,
    val isPerpetual: Boolean,
    val licenseJson: String
)

@Dao
interface LicenseDao {
    @Query("SELECT * FROM app_profiles ORDER BY createdAt DESC")
    fun observeApps(): Flow<List<AppProfileEntity>>

    @Query("DELETE FROM app_profiles WHERE id = :id")
    suspend fun deleteApp(id: String)

    @Query("SELECT * FROM issued_licenses ORDER BY issuedAt DESC")
    fun observeAllLicenses(): Flow<List<IssuedLicenseEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertApp(profile: AppProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreApp(profile: AppProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreApps(profiles: List<AppProfileEntity>)

    @Query("SELECT * FROM issued_licenses WHERE appId = :appId ORDER BY issuedAt DESC")
    fun observeLicensesForApp(appId: String): Flow<List<IssuedLicenseEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLicense(license: IssuedLicenseEntity)
}

@Database(entities = [AppProfileEntity::class, IssuedLicenseEntity::class], version = 1, exportSchema = false)
abstract class LicenseDatabase : RoomDatabase() {
    abstract fun licenseDao(): LicenseDao

    companion object {
        @Volatile private var INSTANCE: LicenseDatabase? = null

        fun get(context: Context): LicenseDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LicenseDatabase::class.java,
                    "lmanager.db"
                ).build().also { INSTANCE = it }
            }
    }
}
