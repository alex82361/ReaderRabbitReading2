import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.example.readerrabbitreading2"
    compileSdk = 36
    val kp = Properties()
    val keyPropsFile = rootProject.file("key.properties")
    if (keyPropsFile.exists()) kp.load(keyPropsFile.inputStream())
    signingConfigs {
        if (kp.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(kp.getProperty("storeFile", "release-keystore.jks"))
                storePassword = kp.getProperty("storePassword")
                keyAlias = kp.getProperty("keyAlias")
                keyPassword = kp.getProperty("keyPassword")
            }
        }
    }
    defaultConfig {
        applicationId = "com.example.readerrabbitreading2"
        minSdk = 26
        targetSdk = 36
        versionCode = 6
        versionName = "2.07-mp-vp-ad-faithful"
    }
    buildTypes { release { isMinifyEnabled = false; signingConfig = if (signingConfigs.names.contains("release")) signingConfigs.getByName("release") else null } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
}
dependencies {
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    testImplementation("junit:junit:4.13.2")
}
