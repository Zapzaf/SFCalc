plugins {
    java
    id("com.gradleup.shadow") version "9.6.1"
}

repositories {
    mavenLocal()
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
    maven("https://jitpack.io/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.249-stable")
    // Zapzaf/Slimefun4 fork with Minecraft 26.3 support, installed into mavenLocal from its release jar
    compileOnly("com.github.Zapzaf:Slimefun4:4.9-UNOFFICIAL-26.3")

    implementation("org.bstats:bstats-bukkit:3.1.0")

    compileOnly("com.google.code.findbugs:jsr305:3.0.2")
    compileOnly("org.projectlombok:lombok:1.18.48")
    annotationProcessor("org.projectlombok:lombok:1.18.48")
}

group = "io.github.seggan.sfcalc"
version = "1.0-26.3"

java {
    disableAutoTargetJvm()
    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.processResources {
    filesMatching("plugin.yml") {
        expand("version" to project.version)
    }
}

tasks.shadowJar {
    archiveClassifier.set("")
    archiveFileName.set("SFCalc-26.3.jar")

    relocate("org.bstats", "io.github.seggan.sfcalc.bstats")
}

tasks.build {
    dependsOn(tasks.shadowJar)
}
