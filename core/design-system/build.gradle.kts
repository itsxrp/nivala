plugins {
    alias(libs.plugins.nivala.android.compose)
}

dependencies {
    api(libs.compose.material3)
    implementation(project(":core:domain"))
}
