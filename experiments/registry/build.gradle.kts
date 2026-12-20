plugins {
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    api(project(":core:model"))
    api(project(":core:experiment"))
    implementation(project(":core:protocol"))
    implementation(project(":experiments:stroop"))
    implementation(project(":experiments:visualsearch"))
    implementation(project(":experiments:signaldetection"))
    implementation(project(":experiments:changedetection"))
    implementation(project(":experiments:capture"))
    implementation(project(":experiments:baserate"))
    implementation(project(":experiments:bayes"))
    implementation(project(":experiments:confirmationbias"))
    testImplementation(libs.junit)
}
