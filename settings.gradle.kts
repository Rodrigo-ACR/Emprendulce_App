// Dónde busca Gradle los plugins y las librerías (repositorios oficiales y gratis)
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    // Ningún módulo puede agregar repositorios por su cuenta: todo sale de aquí
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "Emprendulce_App"
include(":app")
