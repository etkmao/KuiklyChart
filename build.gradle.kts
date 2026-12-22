plugins {
    //trick: for the same plugin versions in all sub-modules
    id("com.android.application").version("7.4.2").apply(false)
    id("com.android.library").version("7.4.2").apply(false)
    kotlin("android").version("2.1.21").apply(false)
    kotlin("multiplatform").version("2.1.21").apply(false)
    id("com.google.devtools.ksp").version("2.1.21-2.0.1").apply(false)

}

buildscript {
    repositories {
        maven { url = uri("https://mirrors.tencent.com/repository/maven/kuikly") }
        maven { url = uri("https://mirrors.tencent.com/repository/maven/kuikly-open/") }
        maven { url = uri("https://mirrors.tencent.com/nexus/repository/maven-tencent/") }
        google()
        gradlePluginPortal()
        mavenCentral()
        mavenLocal()
    }
    dependencies {
        classpath(BuildPlugin.kuikly(project))
    }
}

allprojects {
    repositories {
        maven { url = uri("https://mirrors.tencent.com/repository/maven/kuikly") }
        maven { url = uri("https://mirrors.tencent.com/repository/maven/kuikly-open/") }
        maven { url = uri("https://mirrors.tencent.com/nexus/repository/maven-tencent/") }
        google()
        mavenCentral()
        mavenLocal()
    }
}
