plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.voxelcraft.game"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.voxelcraft.game"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
        
        // اطمینان از اینکه فقط معماری گوشی تو (arm64-v8a) بیلد میشه
        ndk {
            abiFilters.add("arm64-v8a")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        // این خط تضمین می‌کنه فایل‌های .so موقع بیلد حذف نشن
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("com.badlogicgames.gdx:gdx:1.11.0")
    implementation("com.badlogicgames.gdx:gdx-backend-android:1.11.0")
    
    // اضافه کردن وابستگی بومی (Native) برای معماری arm64-v8a
    implementation("com.badlogicgames.gdx:gdx-platform:1.11.0:natives-arm64-v8a")
}
