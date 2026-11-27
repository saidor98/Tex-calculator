package com.texcalculator.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CalculationDao {
    @Query("SELECT * FROM calculations ORDER BY updatedAtEpochMillis DESC")
    fun observeAll(): Flow<List<CalculationEntity>>

    @Query("SELECT * FROM calculations WHERE isSaved = 1 ORDER BY updatedAtEpochMillis DESC")
    fun observeSaved(): Flow<List<CalculationEntity>>

    @Query("SELECT * FROM calculations ORDER BY updatedAtEpochMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 5): Flow<List<CalculationEntity>>

    @Query("SELECT * FROM calculations WHERE id = :id")
    suspend fun getById(id: Long): CalculationEntity?

    @Query("SELECT * FROM calculations WHERE id = :id")
    fun observeById(id: Long): Flow<CalculationEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CalculationEntity): Long

    @Query("UPDATE calculations SET isSaved = :isSaved, updatedAtEpochMillis = :updatedAt WHERE id = :id")
    suspend fun updateSaved(id: Long, isSaved: Boolean, updatedAt: Long)

    @Query("UPDATE calculations SET title = :title, updatedAtEpochMillis = :updatedAt WHERE id = :id")
    suspend fun rename(id: Long, title: String, updatedAt: Long)

    @Query("DELETE FROM calculations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM calculations WHERE isSaved = 0")
    suspend fun clearUnsavedHistory()

    @Query("DELETE FROM calculations")
    suspend fun clearAllHistory()

    @Query("SELECT * FROM calculations ORDER BY updatedAtEpochMillis DESC")
    suspend fun getAllOnce(): List<CalculationEntity>
}

@Dao
interface RuleCatalogDao {
    @Query("SELECT * FROM jurisdictions ORDER BY isEnabled DESC, countryName ASC")
    fun observeJurisdictions(): Flow<List<JurisdictionEntity>>

    @Query("SELECT * FROM jurisdictions WHERE countryCode = :countryCode LIMIT 1")
    suspend fun getJurisdictionByCode(countryCode: String): JurisdictionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJurisdictions(items: List<JurisdictionEntity>)

    @Query("SELECT * FROM rule_packs WHERE isActive = 1 ORDER BY countryCode ASC, taxYear DESC")
    fun observeActiveRulePacks(): Flow<List<RulePackEntity>>

    @Query("SELECT * FROM rule_packs WHERE rulePackId = :rulePackId ORDER BY version DESC")
    fun observeRuleVersions(rulePackId: String): Flow<List<RulePackEntity>>

    @Query("SELECT * FROM rule_packs WHERE countryCode = :countryCode AND taxType = :taxType AND taxYear = :taxYear AND isActive = 1 LIMIT 1")
    suspend fun getActiveRulePack(countryCode: String, taxType: String, taxYear: String): RulePackEntity?

    @Query("SELECT * FROM rule_packs WHERE countryCode = :countryCode AND taxType = :taxType AND isActive = 1 ORDER BY taxYear DESC LIMIT 1")
    suspend fun getLatestActiveRulePack(countryCode: String, taxType: String): RulePackEntity?

    @Query("SELECT * FROM rule_packs WHERE idWithVersion = :idWithVersion LIMIT 1")
    suspend fun getByIdWithVersion(idWithVersion: String): RulePackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRulePacks(packs: List<RulePackEntity>)

    @Query("UPDATE rule_packs SET isActive = 0 WHERE rulePackId = :rulePackId")
    suspend fun deactivateRulePackVersions(rulePackId: String)

    @Query("UPDATE rule_packs SET isActive = 1 WHERE idWithVersion = :idWithVersion")
    suspend fun activateRulePackVersion(idWithVersion: String)

    @Query("SELECT COUNT(*) FROM rule_packs")
    suspend fun countRulePacks(): Int
}
