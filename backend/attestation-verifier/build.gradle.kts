plugins {
    id("org.jetbrains.kotlin.jvm") version "2.2.0"
    application
}
dependencies {
    implementation("com.android.keyattestation:keyattestation:0.4-fv.be5bf303")
    implementation("com.google.code.gson:gson:2.11.0")
}
kotlin { jvmToolchain(21) }
application {
    mainClass.set("com.foliovault.attestation.MainKt")
    applicationDefaultJvmArgs = listOf("-Dfile.encoding=UTF-8")
}
