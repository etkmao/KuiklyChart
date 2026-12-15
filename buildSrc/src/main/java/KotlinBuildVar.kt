import org.gradle.api.Project

object Version {

    private const val KUIKLY_VERSION = "2.30.0"
    private const val KOTLIN_VERSION = "2.1.21"
    private const val KOTLIN_OHOS_VERSION = "2.0.21-ohos"
    private const val INTERNAL_KOTLIN_OHOS_VERSION = "2.0.21-mini-009"

    /**
     * 获取 Kuikly 版本号，版本号规则：${shortVersion}-${kotlinVersion}
     * 适用于 core、core-ksp、core-annotation、core-render-android
     */
    fun getKuiklyVersion(): String {
        return "$KUIKLY_VERSION-$KOTLIN_VERSION"
    }

    fun getKuiklyVersion(project: Project? = null): String {
        return if (KuiklyMavenChannel.isInternal(project)) getInternalKuiklyVersion() else getKuiklyVersion()
    }

    /**
     * 获取 Kuikly Ohos版本号
     */
    fun getKuiklyOhosVersion(): String {
        return "$KUIKLY_VERSION-$KOTLIN_OHOS_VERSION"
    }

    fun getKuiklyOhosVersion(project: Project? = null): String {
        return if (KuiklyMavenChannel.isInternal(project)) getInternalKuiklyOhosVersion() else getKuiklyOhosVersion()
    }

    private fun getInternalKuiklyVersion(): String {
        return "$KUIKLY_VERSION-beta-$KOTLIN_VERSION"
    }

    private fun getInternalKuiklyOhosVersion(): String {
        return "$KUIKLY_VERSION-beta-$INTERNAL_KOTLIN_OHOS_VERSION"
    }
}

object KuiklyMavenChannel {
    private const val PROPERTY_NAME = "KUIKLY_MAVEN_CHANNEL"
    private const val CHANNEL_OPEN = "open"
    private const val CHANNEL_INTERNAL = "internal"

    fun current(project: Project? = null): String {
        return (project?.findProperty(PROPERTY_NAME) as? String)
            ?: System.getProperty(PROPERTY_NAME)
            ?: System.getenv(PROPERTY_NAME)
            ?: CHANNEL_OPEN
    }

    fun isInternal(project: Project? = null): Boolean {
        return current(project) == CHANNEL_INTERNAL
    }

    fun kuiklyGroup(project: Project? = null): String {
        return if (isInternal(project)) "com.tencent.kuikly" else "com.tencent.kuikly-open"
    }

    fun pluginId(project: Project? = null): String {
        return if (isInternal(project)) "kuikly" else "com.tencent.kuikly-open.kuikly"
    }

    fun releaseRepoUrl(project: Project? = null): String {
        return if (isInternal(project)) {
            "https://mirrors.tencent.com/repository/maven/kuikly"
        } else {
            "https://mirrors.tencent.com/repository/maven/kuikly-open/"
        }
    }
}

object KuiklyDeps {
    fun core(version: String, project: Project? = null): String {
        return "${KuiklyMavenChannel.kuiklyGroup(project)}:core:$version"
    }

    fun annotations(version: String, project: Project? = null): String {
        return "${KuiklyMavenChannel.kuiklyGroup(project)}:core-annotations:$version"
    }

    fun renderAndroid(version: String, project: Project? = null): String {
        return "${KuiklyMavenChannel.kuiklyGroup(project)}:core-render-android:$version"
    }

    fun ksp(version: String, project: Project? = null): String {
        return "${KuiklyMavenChannel.kuiklyGroup(project)}:core-ksp:$version"
    }
}

object BuildPlugin {
    fun kuikly(project: Project? = null): String {
        return "${KuiklyMavenChannel.kuiklyGroup(project)}:core-gradle-plugin:${Version.getKuiklyVersion(project)}"
    }
}
