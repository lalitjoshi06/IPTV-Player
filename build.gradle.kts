buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        // Glide 5.0.10 constrains kotlin-stdlib to 2.4.x. Raise AGP 9's
        // built-in Kotlin compiler to match, otherwise compilation fails with
        // "Module was compiled with an incompatible version of Kotlin".
        classpath("org.jetbrains.kotlin:kotlin-gradle-plugin:2.4.20")
    }
}

plugins {
    id("com.android.application") version "9.5.3" apply false
}
