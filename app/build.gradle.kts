import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.google.services)   // reads app/google-services.json (Firebase)
}

// EmailJS keys live in local.properties (never committed). Each groupmate adds them on their own computer.
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

fun localValue(key: String): String = "\"" + localProperties.getProperty(key, "") + "\""

android {
    namespace = "com.itismob.s02.mco2.lgroup3.p2pedia"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.itismob.s02.mco2.lgroup3.p2pedia"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Used by EmailCodeSender to email the password reset code
        buildConfigField("String", "EMAILJS_SERVICE_ID", localValue("emailjs.serviceId"))
        buildConfigField("String", "EMAILJS_TEMPLATE_ID", localValue("emailjs.templateId"))
        buildConfigField("String", "EMAILJS_PUBLIC_KEY", localValue("emailjs.publicKey"))
        buildConfigField("String", "EMAILJS_PRIVATE_KEY", localValue("emailjs.privateKey"))
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)

    // Google sign-in: Credential Manager shows the Google account picker, Firebase Auth checks the account
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.credentials)
    implementation(libs.credentials.play.services.auth)
    implementation(libs.googleid)

    // OpenStreetMap rendering
    implementation(libs.osmdroid.android)

    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}