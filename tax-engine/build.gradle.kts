plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

tasks.register<JavaExec>("exportBundledRules") {
    group = "build"
    description = "Writes verified bundled_rules.json into app assets"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("com.texcalculator.engine.rules.RuleManifestExporterKt")
    args("${rootProject.projectDir}/app/src/main/assets/rules/bundled_rules.json")
}
