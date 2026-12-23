import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    id("com.google.gms.google-services") apply false
}

if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

android {
    namespace = "com.tanh.homecare_mobile"
    compileSdk {
        version = release(36)
    }

    val envFile = rootProject.file(".env")
    val envProps = Properties().apply {
        if (envFile.exists()) {
            envFile.inputStream().use { load(it) }
        }
    }
    fun resolveConfig(key: String, fallback: String): String {
        val raw = System.getenv(key)
            ?: envProps.getProperty(key)
            ?: (project.findProperty(key) as? String)
            ?: fallback
        return raw.trim().removeSurrounding("\"").removeSurrounding("'")
    }

    defaultConfig {
        applicationId = "com.tanh.homecare_mobile"
        minSdk = 24
        //noinspection OldTargetApi
        targetSdk = 36
        versionCode = 2
        versionName = "0.2.0-rc.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val apiBaseUrl = resolveConfig("API_BASE_URL", "http://10.0.2.2:8080/api/v1/")
        val webBaseUrl = resolveConfig("WEB_BASE_URL", "http://localhost:3000")
        val supabaseUrl = resolveConfig("SUPABASE_URL", "https://placeholder.supabase.co")
        val supabasePublishableKey = resolveConfig("SUPABASE_PUBLISHABLE_KEY", resolveConfig("SUPABASE_ANON_KEY", "placeholder-publishable-key"))
        val googleWebClientId = resolveConfig("GOOGLE_WEB_CLIENT_ID", "")

        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        buildConfigField("String", "WEB_BASE_URL", "\"$webBaseUrl\"")
        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", "\"$supabasePublishableKey\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$supabasePublishableKey\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
        manifestPlaceholders["appName"] = "HomeCare"
    }

    flavorDimensions += "role"
    productFlavors {
        create("customer") {
            dimension = "role"
            applicationIdSuffix = ".customer"
            versionNameSuffix = "-customer"
            manifestPlaceholders["appName"] = "HomeCare"
            buildConfigField("String", "APP_FLAVOR", "\"CUSTOMER\"")
        }
        create("technician") {
            dimension = "role"
            applicationIdSuffix = ".technician"
            versionNameSuffix = "-technician"
            manifestPlaceholders["appName"] = "HomeCare Thợ"
            buildConfigField("String", "APP_FLAVOR", "\"TECHNICIAN\"")
        }
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)

    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.datastore.preferences)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.androidx.browser)

    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.ktor.client.okhttp)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.identity.googleid)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
