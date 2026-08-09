// Compatibility Mapping:
// AGP 8.8.0 requires Gradle 8.10.2+, fully compatible with Gradle 9.5.0
// Kotlin 2.1.0 is compatible with AGP 8.8.0 and requires Compose Compiler Plugin 2.1.0
// Compose BOM 2025.01.00 is compatible with Compose Compiler Plugin 2.1.0

plugins {
    id("com.android.application") version "8.8.0" apply false
    id("org.jetbrains.kotlin.android") version "2.1.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.0" apply false
}
