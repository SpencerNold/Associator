plugins {
    java
}

group = "me.spencernold.associator"
version = "1.0.0"

repositories {
    mavenCentral()
}

dependencies {
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.2")
    testImplementation("org.xerial:sqlite-jdbc:3.53.1.0")
}

tasks.test {
    useJUnitPlatform()
}