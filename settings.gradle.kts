import org.gradle.api.artifacts.ResolutionStrategy

pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

gradle.beforeProject {
    val applySecurityOverrides: ResolutionStrategy.() -> Unit = {
        eachDependency {
            when {
                requested.group == "io.netty" &&
                    !requested.name.startsWith("netty-tcnative") &&
                    (requested.version.isNullOrEmpty() || requested.version!!.startsWith("4.1.")) -> {
                    useVersion("4.1.137.Final")
                    because("Mitigate Dependabot Netty 4.1 CVEs")
                }
                requested.group == "org.bouncycastle" && requested.name.endsWith("-jdk18on") -> {
                    useVersion("1.85")
                    because("Mitigate Dependabot Bouncy Castle CVEs")
                }
                requested.group == "com.google.guava" && requested.name == "guava" -> {
                    val target = if (requested.version?.endsWith("-android") == true) {
                        "33.7.2-android"
                    } else {
                        "33.7.2-jre"
                    }
                    useVersion(target)
                    because("Mitigate Dependabot Guava CVE")
                }
                requested.group == "org.apache.commons" && requested.name == "commons-lang3" -> {
                    useVersion("3.18.0")
                    because("Mitigate Dependabot commons-lang3 CVE")
                }
                requested.group == "org.apache.httpcomponents" && requested.name == "httpclient" -> {
                    useVersion("4.5.14")
                    because("Mitigate Dependabot httpclient CVE")
                }
                requested.group == "org.bitbucket.b_c" && requested.name == "jose4j" -> {
                    useVersion("0.9.6")
                    because("Mitigate Dependabot jose4j CVE")
                }
                requested.group == "org.jdom" && requested.name == "jdom2" -> {
                    useVersion("2.0.6.1")
                    because("Mitigate Dependabot jdom2 CVE")
                }
            }
        }
    }
    buildscript.configurations.configureEach {
        resolutionStrategy.applySecurityOverrides()
    }
    configurations.configureEach {
        resolutionStrategy.applySecurityOverrides()
    }
}

rootProject.name = "v2rayNG"
include(":app")
