plugins {
    alias(libs.plugins.nivala.android.compose)
}

dependencies {
    implementation(project(":core:domain"))
    implementation(libs.androidx.lifecycle.runtime.compose)
}
