plugins {
  java
  id("net.neoforged.moddev") version "2.0.148"
  id("com.diffplug.spotless") version "8.11.0"
}

val modId = providers.gradleProperty("mod_id").get()
val minecraftVersion = providers.gradleProperty("minecraft_version").get()

version = providers.gradleProperty("mod_version").get()

group = providers.gradleProperty("mod_group").get()

base { archivesName = "$modId-neoforge-$minecraftVersion" }

java { toolchain.languageVersion = JavaLanguageVersion.of(21) }

repositories {
  mavenCentral()
  exclusiveContent {
    forRepository { maven("https://api.modrinth.com/maven") }
    filter { includeGroup("maven.modrinth") }
  }
}

dependencies {
  compileOnly("maven.modrinth:irons-spells-n-spellbooks:slKLosTb") { isTransitive = false }
  compileOnly("maven.modrinth:tide:1ki6UyqV") { isTransitive = false }
  compileOnly("maven.modrinth:teallib:lZTBRemW") { isTransitive = false }
  compileOnly("maven.modrinth:naturalist:9Yn8ig4c") { isTransitive = false }
  compileOnly("maven.modrinth:createfluidlogistic:HiLD5edv") { isTransitive = false }
  compileOnly("maven.modrinth:punchy-fpa:83nCNSX4") { isTransitive = false }
}

neoForge {
  enable {
    version = providers.gradleProperty("neo_version").get()
    // The binary-patched API can produce different javac bridge methods on CI.
    isDisableRecompilation = false
  }
  runs {
    create("client") { client() }
    create("server") { server() }
  }
  mods { create(modId) { sourceSet(sourceSets.main.get()) } }
}

val metadata =
  listOf("minecraft_version", "neo_version", "mod_id", "mod_name", "mod_description", "mod_license")
    .associateWith { providers.gradleProperty(it).get().replace("\"", "\\\"") } +
    ("mod_version" to version.toString())

tasks.processResources {
  from("publishing/modrinth/icon.png") { rename { "logo.png" } }
  inputs.properties(metadata)
  filesMatching("META-INF/neoforge.mods.toml") { expand(metadata) }
}

spotless {
  java { googleJavaFormat("1.36.1") }
  kotlinGradle { ktfmt("0.65").googleStyle() }
}

tasks.withType<JavaCompile>().configureEach {
  options.release = 21
  options.encoding = "UTF-8"
  options.compilerArgs.addAll(listOf("-Xlint:all", "-Werror"))
}

tasks.jar {
  includeEmptyDirs = false
  isPreserveFileTimestamps = false
  isReproducibleFileOrder = true
  from("LICENSE") { into("META-INF") }
}

val regression =
  sourceSets.create("regression") {
    compileClasspath += sourceSets.main.get().output + sourceSets.main.get().compileClasspath
    runtimeClasspath += sourceSets.main.get().runtimeClasspath
  }

val climbingModelsTest =
  tasks.register<JavaExec>("climbingModelsTest") {
    classpath = regression.runtimeClasspath
    mainClass = "io.github.alittlemorecraft.held_models.ClimbingModelsTest"
  }

tasks.check { dependsOn(climbingModelsTest) }
