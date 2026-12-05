plugins {
    id("java")
    id("application")
    id("org.openjfx.javafxplugin") version "0.1.0"
}

group = "retea"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

javafx {
    version = "17.0.9"
    modules("javafx.controls", "javafx.fxml")
}

dependencies {
    implementation("org.postgresql:postgresql:42.7.7")

    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass.set("gui.StartApplication")
}

tasks.test {
    useJUnitPlatform()
}

// config.properties e cautat relativ la directorul proiectului; fortam explicit
// directorul de lucru, ca sa nu conteze cum/de unde e pornit run-ul
tasks.named<JavaExec>("run") {
    workingDir = projectDir
}
