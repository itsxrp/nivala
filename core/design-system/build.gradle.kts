plugins {
    alias(libs.plugins.nivala.android.compose)
}

dependencies {
    api(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(project(":core:domain"))
}
