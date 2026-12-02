// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false

// build.gradle.kts (Raíz del Proyecto) plugins {
        id("com.google.devtools.ksp") version "2.2.10-2.0.2" apply false

    // Actividad 8: plugin de servicios de Google (Firebase)
    id("com.google.gms.google-services") version "4.6.0" apply false
}
