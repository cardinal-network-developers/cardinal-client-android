// Writes the typed records, app/src/main/java/network/cardinal/client/wire/Asks.java and Records.java,
// from the node's export, interface/interface.bin, read with the app's own Base.kt.
// `./gradlew :generator:generate` writes it; every build of the app runs
// `checkGenerated` first, which fails while it is out of date.
plugins {
    id("org.jetbrains.kotlin.jvm")
}

sourceSets {
    main {
        kotlin.srcDir("../app/src/main/java")
        kotlin.include("network/cardinal/client/Base.kt", "network/cardinal/client/generate/**")
    }
}

val export = rootProject.files("interface/interface.bin", "interface/FROM")
val generated = rootProject.files("app/src/main/java/network/cardinal/client/wire/Asks.java", "app/src/main/java/network/cardinal/client/wire/Records.java")

tasks.register<JavaExec>("generate") {
    group = "build"
    description = "Writes the typed records from interface/interface.bin."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("network.cardinal.client.generate.GeneratorKt")
    args("write", rootDir.absolutePath)
}

tasks.register<JavaExec>("checkGenerated") {
    group = "verification"
    description = "Fails while the typed records are not what interface/interface.bin gives."
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("network.cardinal.client.generate.GeneratorKt")
    args("check", rootDir.absolutePath)
    val stamp = layout.buildDirectory.file("checked")
    inputs.files(export, generated, sourceSets["main"].runtimeClasspath)
    outputs.file(stamp)
    doLast { stamp.get().asFile.writeText("checked\n") }
}
