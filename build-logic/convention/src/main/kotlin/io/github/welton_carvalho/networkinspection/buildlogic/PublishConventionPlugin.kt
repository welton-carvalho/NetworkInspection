package io.github.welton_carvalho.networkinspection.buildlogic

import com.vanniktech.maven.publish.AndroidSingleVariantLibrary
import com.vanniktech.maven.publish.GradlePlugin
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.MavenPublishBaseExtension
import com.vanniktech.maven.publish.SourcesJar
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

/**
 * `networkinspector.publish`
 *
 * vanniktech maven-publish (base plugin, configured explicitly) + Dokka javadoc jar + sources jar.
 *
 * Coordinates: `GROUP` / `VERSION_NAME` (root gradle.properties), artifactId = `POM_ARTIFACT_ID`
 * (module gradle.properties) or the project name.
 *
 * Maven Central: credentials `mavenCentralUsername` / `mavenCentralPassword` (Central Portal user token).
 *
 * Signing only happens when `signingInMemoryKey` is present. Maven Central rejects unsigned releases.
 *
 * Tasks: `publishToMavenLocal`, `publishToMavenCentral`.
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

    private companion object {
        const val DEFAULT_URL = "https://example.com/network-inspector"
    }
}
