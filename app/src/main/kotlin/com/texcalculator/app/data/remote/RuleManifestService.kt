package com.texcalculator.app.data.remote

import com.texcalculator.engine.rules.RuleBundleManifest
import retrofit2.http.GET
import retrofit2.http.Url

interface RuleManifestService {
    @GET
    suspend fun fetchRuleManifest(@Url url: String): RuleBundleManifest
}
