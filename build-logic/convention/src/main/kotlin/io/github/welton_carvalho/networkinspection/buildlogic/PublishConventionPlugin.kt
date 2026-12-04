package io.github.welton_carvalho.networkinspection.buildlogic

import com.vanniktech.maven.publish.AndroidSingleVariantLibrary
import com.vanniktech.maven.publish.GradlePlugin
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.MavenPublishBaseExtension
import com.vanniktech.maven.publish.SourcesJar
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.repositories.PasswordCredentials
import org.gradle.api.publish.PublishingExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.credentials

/**
 * `networkinspector.publish`
 *
 * vanniktech maven-publish (base plugin, configured explicitly) + Dokka javadoc jar + sources jar.
 *
 * Coordinates: `GROUP` / `VERSION_NAME` (root gradle.properties), artifactId = `POM_ARTIFACT_ID`
 * (module gradle.properties) or the project name.
 *
 * Repository `nexus`:
 * - url: `nexus.snapshotsUrl` when the version ends with `-SNAPSHOT`, otherwise `nexus.releasesUrl`
 * - credentials: `nexusUsername` / `nexusPassword` (gradle properties or `ORG_GRADLE_PROJECT_nexusUsername`...)
 * - `nexus.allowInsecure=true` allows plain http.
 *
 * Maven Central: credentials `mavenCentralUsername` / `mavenCentralPassword` (Central Portal user token).
 *
 * Signing only happens when `signingInMemoryKey` is present. Maven Central rejects unsigned releases.
 *
 * Tasks: `publishToMavenLocal`, `publishAllPublicationsToNexusRepository`,
 * `publishToMavenCentral`.
 */
public class PublishConventionPlugin : Plugin<Project> {
    override fun apply(target: Project): Unit = with(target) {
        pluginManager.apply("com.vanniktech.maven.publish.base")
        pluginManager.apply("org.jetbrains.dokka")

        val groupId = requiredBuildProperty("GROUP")
        val versionName = requiredBuildProperty("VERSION_NAME")
        val artifactId = buildProperty("POM_ARTIFACT_ID") ?: name
        group = groupId
        version = versionName

        val javadocJar = JavadocJar.Dokka("dokkaGeneratePublicationHtml")

        extensions.configure<MavenPublishBaseExtension> {
            coordinates(groupId, artifactId, versionName)
            configurePom(this@with, artifactId)
            // Upload only: the deployment is released by hand on the Central Portal.
            publishToMavenCentral()

            if (providers.gradleProperty("signingInMemoryKey").isPresent) {
                signAllPublications()
            }

            pluginManager.withPlugin("com.android.library") {
                configure(
                    AndroidSingleVariantLibrary(
                        javadocJar = javadocJar,
                        sourcesJar = SourcesJar.Sources(),
                        variant = "release",
                    ),
                )
            }
            pluginManager.withPlugin("java-gradle-plugin") {
                configure(GradlePlugin(javadocJar = javadocJar, sourcesJar = SourcesJar.Sources()))
            }
        }

        val isSnapshot = versionName.endsWith("-SNAPSHOT")
        val repositoryUrl = if (isSnapshot) {
            buildProperty("nexus.snapshotsUrl") ?: DEFAULT_SNAPSHOTS_URL
        } else {
            buildProperty("nexus.releasesUrl") ?: DEFAULT_RELEASES_URL
        }
        val allowInsecure = buildProperty("nexus.allowInsecure").toBoolean()

        extensions.configure<PublishingExtension> {
            repositories {
                maven {
                    name = "nexus"
                    url = uri(repositoryUrl)
                    isAllowInsecureProtocol = allowInsecure
                    credentials(PasswordCredentials::class)
                }
            }
        }
    }

    private fun MavenPublishBaseExtension.configurePom(project: Project, artifactId: String) {
        val url = project.buildProperty("POM_URL") ?: DEFAULT_URL
        pom {
            name.set(project.buildProperty("POM_NAME")?.let { "$it ($artifactId)" } ?: artifactId)
            description.set(project.buildProperty("POM_DESCRIPTION") ?: "")
            inceptionYear.set(project.buildProperty("POM_INCEPTION_YEAR") ?: "2026")
            this.url.set(url)
            licenses {
                license {
                    name.set(project.buildProperty("POM_LICENSE_NAME") ?: "The Apache Software License, Version 2.0")
                    this.url.set(
                        project.buildProperty("POM_LICENSE_URL") ?: "https://www.apache.org/licenses/LICENSE-2.0.txt",
                    )
                    distribution.set(project.buildProperty("POM_LICENSE_DIST") ?: "repo")
                }
            }
            developers {
                developer {
                    id.set(project.buildProperty("POM_DEVELOPER_ID") ?: "networkinspection")
                    name.set(project.buildProperty("POM_DEVELOPER_NAME") ?: "Network Inspection")
                    this.url.set(project.buildProperty("POM_DEVELOPER_URL") ?: url)
                }
            }
            scm {
                this.url.set(project.buildProperty("POM_SCM_URL") ?: url)
                connection.set(project.buildProperty("POM_SCM_CONNECTION") ?: "")
                developerConnection.set(project.buildProperty("POM_SCM_DEV_CONNECTION") ?: "")
            }
        }
    }

    private fun String?.toBoolean(): Boolean = this?.trim()?.lowercase() == "true"

    private companion object {
        const val DEFAULT_URL = "https://example.com/network-inspector"
        const val DEFAULT_RELEASES_URL = "https://nexus.example.com/repository/maven-releases/"
        const val DEFAULT_SNAPSHOTS_URL = "https://nexus.example.com/repository/maven-snapshots/"
    }
}
