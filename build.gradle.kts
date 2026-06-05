plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.hilt.android) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.spotless)
}

// Kotlin formatter/linter ("Prettier" equivalent). Run `./gradlew spotlessApply`
// to format, `./gradlew spotlessCheck` to verify in CI.
spotless {
    kotlin {
        target("**/*.kt")
        targetExclude("**/build/**", "**/cpp/include/**")
        ktlint("1.2.1").editorConfigOverride(
            mapOf(
                // Compose composables are intentionally PascalCase, and the project
                // uses wildcard imports / top-level vals — don't fight those.
                "ktlint_standard_function-naming" to "disabled",
                "ktlint_standard_property-naming" to "disabled",
                "ktlint_standard_no-wildcard-imports" to "disabled",
                "ktlint_standard_filename" to "disabled",
                "ktlint_function_signature_body_expression_wrapping" to "default",
            ),
        )
    }
    kotlinGradle {
        target("**/*.gradle.kts")
        ktlint("1.2.1")
    }
}
