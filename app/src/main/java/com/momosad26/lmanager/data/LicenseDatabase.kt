package com.momosad26.lmanager.data

import android.content.Context
import androidx.room.Dao
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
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
    indices = [Index(value = ["appId"]), Index(value = ["issuedAt"]), Index(value = ["clientId"]), Index(value = ["appId","deviceCode"])]
)
data class IssuedLicenseEntity(
    @PrimaryKey val licenseId: String,
    val appId: String,
    val customerName: String,
    val deviceCode: String,
    val issuedAt: Long,
    val expiresAt: Long?,
    val isPerpetual: Boolean,
    val licenseJson: String,
    val clientId: String? = null,
    val replacedBy: String? = null,
    val remindedAt: Long? = null,
    val deletedAt: Long? = null,
    val annulledAt: Long? = null,
    val importedAt: Long? = null
)

@Entity(tableName = "clients")
data class Client(@PrimaryKey val id: String, val name: String, val phone: String)

@Entity(tableName = "issue_guard")
data class IssueGuard(@PrimaryKey val id: Int = 1, val boot: Int, val elapsed: Long, val wall: Long) {
    fun remaining(bootNow: Int): Int {
        val passed = if (boot == bootNow) android.os.SystemClock.elapsedRealtime() - elapsed
            else System.currentTimeMillis() - wall
        return ((30_000L - passed.coerceIn(0L, 30_000L) + 999L) / 1000L).toInt()
    }
}

private const val FILTER = """
 FROM issued_licenses l LEFT JOIN clients c ON c.id = l.clientId
 WHERE (:app IS NULL OR l.appId = :app)
 AND (instr(lower(l.customerName),lower(:q)) > 0 OR instr(lower(c.name),lower(:q)) > 0 OR instr(c.phone,:q) > 0 OR instr(lower(l.deviceCode),lower(:q)) > 0)
 AND ((:mode = 3 AND l.deletedAt IS NOT NULL) OR
      (l.deletedAt IS NULL AND (
        (:mode = 0 AND l.importedAt IS NOT NULL) OR
        (:mode = 1 AND l.importedAt IS NOT NULL AND l.annulledAt IS NULL AND l.replacedBy IS NULL
          AND l.expiresAt > :now AND l.expiresAt <= :now + 864000) OR
        (:mode = 2 AND l.importedAt IS NOT NULL AND l.annulledAt IS NULL AND l.clientId IS NULL) OR
        (:mode = 4 AND l.importedAt IS NULL AND l.annulledAt IS NULL)
      )))
"""

@Dao
interface LicenseDao {
    @Query("SELECT * FROM app_profiles ORDER BY createdAt DESC")
    fun observeApps(): Flow<List<AppProfileEntity>>

    @Query("DELETE FROM app_profiles WHERE id = :id")
    suspend fun deleteApp(id: String)

    @Query("SELECT * FROM clients ORDER BY name COLLATE NOCASE, id")
    fun clients(): Flow<List<Client>>

    @Query("SELECT * FROM clients")
    suspend fun allClients(): List<Client>

    @Query("SELECT * FROM app_profiles")
    suspend fun allApps(): List<AppProfileEntity>

    @Query("SELECT * FROM issued_licenses")
    suspend fun exportHistory(): List<IssuedLicenseEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun importClients(rows: List<Client>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun importHistory(rows: List<IssuedLicenseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveClient(client: Client)

    @Query("DELETE FROM clients WHERE id = :id")
    suspend fun removeClient(id: String)

    @Query("UPDATE issued_licenses SET clientId = NULL WHERE clientId = :id")
    suspend fun unlink(id: String)

    @Query("UPDATE issued_licenses SET clientId = :client WHERE licenseId = :id")
    suspend fun link(id: String, client: String)

    @Query("UPDATE issued_licenses SET remindedAt = :now WHERE licenseId = :id")
    suspend fun remind(id: String, now: Long)

    @Query("SELECT l.*" + FILTER + " ORDER BY CASE WHEN :mode = 3 THEN l.deletedAt END DESC, CASE WHEN :mode = 1 THEN l.expiresAt END ASC, l.issuedAt DESC, l.licenseId LIMIT 10 OFFSET :skip")
    fun page(app: String?, q: String, mode: Int, now: Long, skip: Int): Flow<List<IssuedLicenseEntity>>

    @Query("SELECT count(*)" + FILTER)
    fun count(app: String?, q: String, mode: Int, now: Long): Flow<Int>

    @Query("UPDATE issued_licenses SET deletedAt = :stamp WHERE licenseId = :id AND deletedAt IS NULL")
    suspend fun trashLicense(id: String, stamp: Long): Int

    @Query("UPDATE issued_licenses SET deletedAt = NULL WHERE licenseId = :id AND deletedAt IS NOT NULL")
    suspend fun restoreLicense(id: String): Int

    // Trashed licenses remain in history but never count as renewal candidates.
    @Query("SELECT * FROM issued_licenses WHERE clientId = :id ORDER BY issuedAt DESC")
    fun licenses(id: String): Flow<List<IssuedLicenseEntity>>

    @Query("SELECT * FROM issued_licenses WHERE appId = :app AND deviceCode = :device AND deletedAt IS NULL AND annulledAt IS NULL AND importedAt IS NOT NULL ORDER BY isPerpetual DESC, expiresAt DESC, issuedAt DESC, licenseId DESC LIMIT 1")
    fun latest(app: String, device: String): Flow<IssuedLicenseEntity?>

    @Query("SELECT * FROM issued_licenses WHERE appId = :app AND deviceCode = :device AND deletedAt IS NULL AND annulledAt IS NULL AND importedAt IS NOT NULL ORDER BY isPerpetual DESC, expiresAt DESC, issuedAt DESC, licenseId DESC LIMIT 1")
    suspend fun current(app: String, device: String): IssuedLicenseEntity?

    @Query("SELECT * FROM issued_licenses WHERE appId = :app AND deviceCode = :device AND deletedAt IS NULL AND annulledAt IS NULL AND importedAt IS NOT NULL ORDER BY isPerpetual DESC, expiresAt DESC, issuedAt DESC, licenseId DESC")
    fun renewalCandidates(app: String, device: String): Flow<List<IssuedLicenseEntity>>

    @Query("SELECT * FROM issued_licenses WHERE appId = :app AND deviceCode = :device AND deletedAt IS NULL AND annulledAt IS NULL ORDER BY isPerpetual DESC, expiresAt DESC, issuedAt DESC, licenseId DESC")
    fun licensesForDevice(app: String, device: String): Flow<List<IssuedLicenseEntity>>

    @Query("SELECT * FROM issued_licenses WHERE licenseId = :id")
    suspend fun byId(id: String): IssuedLicenseEntity?

    @Query("UPDATE issued_licenses SET annulledAt = :stamp WHERE licenseId = :id AND annulledAt IS NULL")
    suspend fun annulLicense(id: String, stamp: Long): Int

    @Query("UPDATE issued_licenses SET importedAt = :stamp WHERE licenseId = :id AND deletedAt IS NULL AND annulledAt IS NULL")
    suspend fun setImportedAt(id: String, stamp: Long?): Int

    @Query("UPDATE issued_licenses SET replacedBy = NULL WHERE appId = :app AND deviceCode = :device AND replacedBy IN (SELECT licenseId FROM issued_licenses WHERE annulledAt IS NOT NULL)")
    suspend fun clearAnnulledLinks(app: String, device: String)

    @Query("UPDATE issued_licenses SET replacedBy = NULL WHERE licenseId = :id AND annulledAt IS NULL")
    suspend fun clearReplacement(id: String)

    @Query("""UPDATE issued_licenses SET replacedBy = :next
        WHERE appId = :app AND deviceCode = :device AND annulledAt IS NULL AND importedAt IS NOT NULL
          AND licenseId != :next AND (isPerpetual = 1 OR expiresAt > :now)""")
    suspend fun supersedeActive(app: String, device: String, next: String, now: Long): Int

    @Query("SELECT * FROM issue_guard WHERE id = 1")
    suspend fun guard(): IssueGuard?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveGuard(value: IssueGuard)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertApp(profile: AppProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreApp(profile: AppProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun restoreApps(profiles: List<AppProfileEntity>)

    @Query("SELECT * FROM issued_licenses WHERE appId = :appId AND deletedAt IS NULL ORDER BY issuedAt DESC")
    fun observeLicensesForApp(appId: String): Flow<List<IssuedLicenseEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertLicense(license: IssuedLicenseEntity)
}

@Database(entities = [AppProfileEntity::class, IssuedLicenseEntity::class, Client::class, IssueGuard::class], version = 5, exportSchema = false)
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
                ).addMigrations(object : Migration(1, 2) {
                    override fun migrate(db: SupportSQLiteDatabase) {
                        db.execSQL("CREATE TABLE clients (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, phone TEXT NOT NULL)")
                        db.execSQL("CREATE TABLE issue_guard (id INTEGER NOT NULL PRIMARY KEY, boot INTEGER NOT NULL, elapsed INTEGER NOT NULL, wall INTEGER NOT NULL)")
                        for (column in listOf("clientId TEXT", "replacedBy TEXT", "remindedAt INTEGER")) {
                            db.execSQL("ALTER TABLE issued_licenses ADD COLUMN $column")
                        }
                        db.execSQL("CREATE INDEX index_issued_licenses_clientId ON issued_licenses(clientId)")
                        db.execSQL("CREATE INDEX index_issued_licenses_appId_deviceCode ON issued_licenses(appId, deviceCode)")
                    }
                }, object : Migration(2, 3) {
                    override fun migrate(db: SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE issued_licenses ADD COLUMN deletedAt INTEGER")
                    }
                }, object : Migration(3, 4) {
                    override fun migrate(db: SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE issued_licenses ADD COLUMN annulledAt INTEGER")
                    }
                }, object : Migration(4, 5) {
                    override fun migrate(db: SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE issued_licenses ADD COLUMN importedAt INTEGER")
                        db.execSQL("UPDATE issued_licenses SET importedAt = issuedAt")
                    }
                }).build().also { INSTANCE = it }
            }
    }
}

/** Reconcile only local bookkeeping. Signed license JSON and dates are never rewritten. */
suspend fun LicenseDao.reconcileEntitlement(app: String, device: String, now: Long) {
    clearAnnulledLinks(app, device)
    val best = current(app, device) ?: return
    clearReplacement(best.licenseId)
    if (best.isPerpetual || (best.expiresAt ?: 0L) > now) {
        supersedeActive(app, device, best.licenseId, now)
    }
}

suspend fun LicenseDatabase.annulEmission(id: String, stamp: Long): Boolean = withTransaction {
    val dao = licenseDao()
    val row = dao.byId(id) ?: return@withTransaction false
    if (dao.annulLicense(id, stamp) != 1) return@withTransaction false
    dao.reconcileEntitlement(row.appId, row.deviceCode, stamp)
    true
}

suspend fun LicenseDatabase.updateImportStatus(
    id: String,
    importedAt: Long?,
    now: Long = System.currentTimeMillis() / 1000L
): Boolean = withTransaction {
    val dao = licenseDao()
    val row = dao.byId(id) ?: return@withTransaction false
    if (row.deletedAt != null || row.annulledAt != null || (row.importedAt == null) == (importedAt == null)) {
        return@withTransaction false
    }
    if (dao.setImportedAt(id, importedAt) != 1) return@withTransaction false
    dao.reconcileEntitlement(row.appId, row.deviceCode, now)
    true
}
