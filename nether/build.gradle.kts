group = "org.terraformnether"

dependencies {
    compileOnly(project(":common"))
    compileOnly("io.papermc.paper:paper-api:1.21.11-R0.1-SNAPSHOT")
    compileOnly("org.jetbrains:annotations:20.1.0")
}

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.jar {
    val pluginYml = file("src/main/resources/plugin.yml").readText()
    val nameMatch = Regex("""(?m)^name:\s*(\S+)""").find(pluginYml)
    val versionMatch = Regex("""(?m)^version:\s*['"]?([^'"\r\n]+)['"]?""").find(pluginYml)
    archiveBaseName.set(nameMatch?.groupValues?.get(1) ?: "TerraformNether")
    archiveVersion.set(versionMatch?.groupValues?.get(1) ?: "0.1.0")
    archiveClassifier.set("")
}

tasks.register<Copy>("deploy") {
    dependsOn(tasks.named("jar"))

    from(layout.buildDirectory.dir("libs"))
    include("*.jar")
    into(rootProject.projectDir)

    doNotTrackState("Disable state tracking due to file access issues")
}
