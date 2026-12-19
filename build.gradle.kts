import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform") version "2.4.0"
    id("com.vanniktech.maven.publish") version "0.37.0"
    id("com.android.kotlin.multiplatform.library") version "9.5.3"
    id("org.jetbrains.dokka") version "2.3.1"
}

group = "io.github.alexmaryin.metarkt"
version = "1.2.3"

kotlin {
    explicitApi()

    jvm()
    android {
        namespace = "io.github.alexmaryin.metarkt"
        compileSdk = 37
        minSdk = 24

        withHostTest {}

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }
    iosX64()
    iosArm64()
    iosSimulatorArm64()
    linuxX64()

    sourceSets {
        getByName("commonMain") {
            dependencies {
                api(kotlin("stdlib"))
                // Date-time
                implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.9.0")
            }
        }
        getByName("commonTest") {
            dependencies {
                implementation(kotlin("test"))
            }
        }
    }
}

mavenPublishing {
    publishToMavenCentral()
    signAllPublications()
    coordinates(group.toString(), "metarkt", version.toString())
    pom {
        name = "MetarKt library"
        description = "Provides parsing of raw METAR string to pure Kotlin data classes"
        inceptionYear = "2021"
        url = "https://github.com/alexmaryin/metarKt"
        licenses {
            license {
                name = "MIT"
                url = "https://opensource.org/licenses/MIT"
            }
        }
        developers {
            developer {
                id = "alexmaryin"
                name = "Alex Maryin"
                email = "java.ul@gmail.com"
            }
        }
        scm {
            url = "https://github.com/alexmaryin/metarKt"
        }
        properties.put("kotlin.minimum.version", "2.4.0")
    }
}
dokka {
    moduleName.set("MetarKt")
}
