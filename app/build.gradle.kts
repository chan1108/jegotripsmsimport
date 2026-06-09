plugins {
    id("com.android.application")
}

android {
    namespace = "com.chan.jegotripsmsimport"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.chan.jegotripsmsimport"
        minSdk = 23
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation("io.realm:realm-android-library:10.19.0")
    testImplementation("junit:junit:4.13.2")
}
