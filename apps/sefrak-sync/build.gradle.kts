plugins {
    id("buildsrc.convention.kotlin-jvm")
    application
    alias(libs.plugins.ktor)
}

dependencies {
    implementation(libs.bundles.ktorEcosystem)
    implementation(libs.ktorUtils)
    implementation(libs.kotlinUtils)
    implementation(libs.bundles.kotlinxEcosystem)
    implementation(project(":libs:app-utils"))
    implementation(project(":libs:logging"))
}

application {
    mainClass = "no.kartverket.matrikkel.sefraksync.MainKt"
}
