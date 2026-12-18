plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.rimonier.criadordewidget"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.rimonier.criadordewidget"
        minSdk = 26
        targetSdk = 35
        versionCode = 3
        versionName = "3"
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
