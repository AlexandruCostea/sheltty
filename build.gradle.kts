buildscript {
    repositories { google() }
    dependencies {
        // Overrides the R8 9.5 that AGP 9.5.3 bundles: its threads race, so classes.dex differed
        // between builds (https://issuetracker.google.com/issues/554586985). Remove once AGP
        // bundles R8 9.6 or later.
        classpath(libs.r8)
    }
}

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.kover) apply false
    alias(libs.plugins.ktlint) apply false
}
