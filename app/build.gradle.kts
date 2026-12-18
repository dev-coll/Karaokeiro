import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.karaokebook"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.karaokebook"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

// --- Song catalog check -----------------------------------------------------
// Fails the build if assets/songs.csv breaks the CSV contract (see :csv module).
val csvValidator = configurations.create("csvValidator")
val songsCsv = layout.projectDirectory.file("src/main/assets/songs.csv")

val validateSongsCsv = tasks.register<JavaExec>("validateSongsCsv") {
    group = "verification"
    description = "Checks that assets/songs.csv matches the header number,name,author,beginning and the catalog rules."
    classpath = csvValidator
    mainClass.set("com.karaokebook.csv.ValidateSongsCsvKt")
    args(songsCsv.asFile.absolutePath)
    inputs.file(songsCsv)
    inputs.files(csvValidator)
    val stamp = layout.buildDirectory.file("songs-csv-validated.txt")
    outputs.file(stamp)
    doLast { stamp.get().asFile.writeText("ok") }
}
tasks.named("preBuild") { dependsOn(validateSongsCsv) }

dependencies {
    csvValidator(project(":csv"))
    implementation(project(":csv"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.core)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
}
