package com.texcalculator.app.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.texcalculator.app.data.local.CalculationDao
import com.texcalculator.app.data.local.RuleCatalogDao
import com.texcalculator.app.data.local.TexDatabase
import com.texcalculator.app.data.remote.RuleManifestService
import com.texcalculator.engine.TaxCalculationEngine
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.ConnectionSpec
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tex_user_prefs")

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        context.dataStore

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): TexDatabase =
        Room.databaseBuilder(context, TexDatabase::class.java, "tex_calculator.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideCalculationDao(db: TexDatabase): CalculationDao = db.calculationDao()

    @Provides
    fun provideRuleCatalogDao(db: TexDatabase): RuleCatalogDao = db.ruleCatalogDao()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
        .connectionSpecs(listOf(ConnectionSpec.MODERN_TLS, ConnectionSpec.COMPATIBLE_TLS))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    @Provides
    @Singleton
    fun provideRuleManifestService(okHttpClient: OkHttpClient, json: Json): RuleManifestService {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl("https://raw.githubusercontent.com/")
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(RuleManifestService::class.java)
    }

    @Provides
    @Singleton
    fun provideTaxCalculationEngine(): TaxCalculationEngine = TaxCalculationEngine()
}
