package com.texcalculator.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        CalculationEntity::class,
        RulePackEntity::class,
        JurisdictionEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class TexDatabase : RoomDatabase() {
    abstract fun calculationDao(): CalculationDao
    abstract fun ruleCatalogDao(): RuleCatalogDao
}
