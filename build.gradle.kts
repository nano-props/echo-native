plugins {
    application
    id("org.graalvm.buildtools.native") version "1.1.21"
}

repositories {
    mavenCentral()
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

application {
    mainClass = "echo.Main"
}

graalvmNative {
    toolchainDetection = false
    binaries {
        named("main") {
            imageName = "echo"
            buildArgs.add("-O2")
            resources.autodetect()
        }
    }
}
