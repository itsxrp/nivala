plugins {
    alias(libs.plugins.nivala.android.application)
    alias(libs.plugins.nivala.android.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "pk.nivala.app"
    defaultConfig {
        applicationId = "pk.nivala.app"
        versionCode = 5
        versionName = "1.1.0"
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Signed with the debug key until a release key is set up, so it can be installed for testing.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}

dependencies {
    implementation(project(":core:domain"))
    implementation(project(":core:data"))
    implementation(project(":core:presentation"))
    implementation(project(":core:design-system"))
    implementation(project(":core:reminders"))
    implementation(project(":feature:goal:presentation"))
    implementation(project(":feature:today:presentation"))
    implementation(project(":feature:food:presentation"))
    implementation(project(":feature:progress:presentation"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
}
