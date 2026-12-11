// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.test) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.androidx.baselineprofile) apply false
    id("org.jlleitschuh.gradle.ktlint") version "15.0.1"
    id("io.gitlab.arturbosch.detekt") version "1.23.8"
}
