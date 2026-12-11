plugins {
    java
    `maven-publish`
    id("com.gradleup.shadow") version "9.6.1"
}

// version lives in gradle.properties, so CI can replace it with the tag
group = "by.ely"

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.grack:nanojson:1.10")

    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    // The agent runs inside the game JVM, and launchers run every Minecraft version before 1.17 on Java 8
    options.release = 8
    options.encoding = "UTF-8"
    // Suppress JDKs warning that Java 8 is obsolete, duh
    options.compilerArgs.add("-Xlint:-options")
}

tasks.jar {
    // the agent ships as shadowJar, which inherits this manifest
    enabled = false
    manifest {
        attributes(
            "Premain-Class" to "by.ely.legacy.online.OnlineFixes",
            "Implementation-Title" to project.name,
            "Implementation-Version" to project.version,
        )
    }
}

// launchers pass the game a single jar, so the dependencies must be inside it
tasks.shadowJar {
    archiveClassifier = ""
    // the game or its mods may bring their own copy
    relocate("com.grack.nanojson", "by.ely.legacy.online.shaded.nanojson")
    minimize()
    from("LICENSE") {
        into("META-INF")
    }
}

tasks.test {
    useJUnitPlatform()
    // AgentTest starts a separate JVM with the built jar as its -javaagent
    dependsOn(tasks.shadowJar)
    systemProperty("agentJar", tasks.shadowJar.get().archiveFile.get().asFile.absolutePath)
    systemProperty("agentVersion", project.version.toString())
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            from(components["shadow"])
            pom {
                licenses {
                    license {
                        name = "The Apache License, Version 2.0"
                        url = "https://www.apache.org/licenses/LICENSE-2.0.txt"
                    }
                }
            }
        }
    }
    repositories {
        maven {
            name = "ely"
            url = uri("https://maven.ely.by/" + if (project.version.toString().endsWith("-SNAPSHOT")) "snapshots" else "releases")
            // reads the elyUsername and elyPassword Gradle properties
            credentials(PasswordCredentials::class)
        }
    }
}
