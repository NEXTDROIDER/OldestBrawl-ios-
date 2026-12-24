pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS); repositories { google(); mavenCentral() } }
rootProject.name = "OldestBrawlAndroid"
include(":app", ":protocol", ":patcher")
project(":protocol").projectDir = file("protocol")
