plugins {
    bluemap.implementation
}

dependencies {
    api ( project( ":common" ) )
    api ( libs.commons.cli )

    val brotli4jVersion = "1.16.0"
    implementation ( "com.aayushatharva.brotli4j:brotli4j:$brotli4jVersion" )
    runtimeOnly ( "com.aayushatharva.brotli4j:native-windows-x86_64:$brotli4jVersion" )
    runtimeOnly ( "com.aayushatharva.brotli4j:native-windows-aarch64:$brotli4jVersion" )
    runtimeOnly ( "com.aayushatharva.brotli4j:native-linux-x86_64:$brotli4jVersion" )
    runtimeOnly ( "com.aayushatharva.brotli4j:native-linux-aarch64:$brotli4jVersion" )
    runtimeOnly ( "com.aayushatharva.brotli4j:native-linux-armv7:$brotli4jVersion" )
    runtimeOnly ( "com.aayushatharva.brotli4j:native-linux-ppc64le:$brotli4jVersion" )
    runtimeOnly ( "com.aayushatharva.brotli4j:native-linux-riscv64:$brotli4jVersion" )
    runtimeOnly ( "com.aayushatharva.brotli4j:native-linux-s390x:$brotli4jVersion" )
    runtimeOnly ( "com.aayushatharva.brotli4j:native-osx-x86_64:$brotli4jVersion" )
    runtimeOnly ( "com.aayushatharva.brotli4j:native-osx-aarch64:$brotli4jVersion" )
}

tasks.jar {
    manifest.attributes (
        "Main-Class" to "de.bluecolored.bluemap.cli.BlueMapCLI"
    )
}
