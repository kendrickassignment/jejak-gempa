plugins {
    id("com.android.application")
}

android {
    namespace = "id.jejakgempa"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    buildToolsVersion = "37.0.0"
    defaultConfig {
        minSdk = 26
        applicationId = "id.jejakgempa"
        targetSdk = 37
        versionCode = 2
        versionName = "2.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    lint {
        checkDependencies = true
        checkReleaseBuilds = true
    }
    dynamicFeatures += setOf(":favorite")
    buildFeatures { viewBinding = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    api("androidx.navigation:navigation-dynamic-features-fragment:2.10.2")
    debugImplementation("com.squareup.leakcanary:leakcanary-android:2.14")
    androidTestImplementation("com.squareup.leakcanary:leakcanary-android-instrumentation:2.14")
    androidTestImplementation("androidx.test:core-ktx:1.7.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    androidTestImplementation("androidx.test.ext:junit-ktx:1.3.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    api(project(":core"))
    api("androidx.constraintlayout:constraintlayout:2.2.2")
    api("androidx.core:core-ktx:1.20.0")
    api("androidx.appcompat:appcompat:1.8.0")
    api("androidx.lifecycle:lifecycle-runtime-ktx:2.11.1")
    api("androidx.lifecycle:lifecycle-viewmodel-ktx:2.11.1")
    api("androidx.navigation:navigation-fragment-ktx:2.10.2")
    api("androidx.navigation:navigation-ui-ktx:2.10.2")
    api("androidx.recyclerview:recyclerview:1.4.0")
    api("com.google.android.material:material:1.14.0")
}
