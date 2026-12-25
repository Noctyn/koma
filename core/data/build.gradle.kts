plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.sqldelight)
}

android {
    namespace = "app.copymanga.core.data"

    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }

    testOptions {
        unitTests.all {
            it.useJUnitPlatform()
        }
    }
}

sqldelight {
    databases {
        create("CopyMangaDatabase") {
            packageName.set("app.copymanga.core.data.db")
            dialect(libs.sqldelight.sqliteDialect338)
            schemaOutputDirectory.set(project.file("src/main/sqldelight"))
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        optIn.add("kotlinx.serialization.ExperimentalSerializationApi")
    }
}

dependencies {
    coreLibraryDesugaring(libs.android.desugar)

    api(projects.core.network)
    api(libs.bundles.sqldelight)
    implementation(libs.androidx.core)
    implementation(libs.timber)

    testImplementation(libs.bundles.test)
    testRuntimeOnly(libs.junit.platform.launcher)
}
