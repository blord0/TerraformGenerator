group = "org.terraform"

dependencies {
    compileOnly(group = "org.spigotmc", name = "spigot", version = "1.18-R0.1-SNAPSHOT")
    compileOnly(group = "dev.folia", name = "folia-api", version = "1.19.4-R0.1-SNAPSHOT")
    compileOnly("org.jetbrains:annotations:20.1.0")
    compileOnly("com.github.AvarionMC:yaml:1.1.7")

    // Dev tools under src/test run outside a server, so they need these at runtime.
    testImplementation(group = "org.spigotmc", name = "spigot", version = "1.18-R0.1-SNAPSHOT")
    testImplementation("org.jetbrains:annotations:20.1.0")
    testImplementation("com.github.AvarionMC:yaml:1.1.7")
}

// Set this to the lowest compat in implementation
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

// src/test only holds dev tools for now, so don't fail `test` for having no tests.
tasks.test {
    failOnNoDiscoveredTests = false
}

// Renders a biome map PNG without a server. See BiomeMapRenderer for options, e.g.
//   ./gradlew :common:renderBiomeMap --args="--seed 1234 --size 8192 --scale 4 --grid"
tasks.register<JavaExec>("renderBiomeMap") {
    group = "terraform"
    description = "Renders a top-down biome map to build/biome-maps"
    classpath = sourceSets["test"].runtimeClasspath
    mainClass.set("org.terraform.tools.BiomeMapRenderer")
    workingDir = rootDir
    maxHeapSize = "4g"
}