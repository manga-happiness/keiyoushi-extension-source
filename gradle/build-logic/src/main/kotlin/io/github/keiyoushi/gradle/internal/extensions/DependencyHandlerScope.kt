// SPDX-License-Identifier: Apache-2.0
// Adapted from Keiyoushi extensions-source, gradle/build-logic/src/main/kotlin/io/github/keiyoushi/gradle/internal/extensions/DependencyHandlerScope.kt, f8f1cfa97451f0920ede37d9c9e092fc859abe65; Keiyoushi/Tachiyomi contributors.
// Changes: none, copied as is.
package io.github.keiyoushi.gradle.internal.extensions

import org.gradle.api.Project
import org.gradle.api.artifacts.ExternalModuleDependencyBundle
import org.gradle.api.artifacts.MinimalExternalModuleDependency
import org.gradle.api.artifacts.ProjectDependency
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.DependencyHandlerScope

internal fun DependencyHandlerScope.api(dependencyNotation: Provider<MinimalExternalModuleDependency>) {
    add("api", dependencyNotation)
}

@JvmName("compileOnlyBundle")
internal fun DependencyHandlerScope.compileOnly(dependencyNotation: Provider<ExternalModuleDependencyBundle>) {
    add("compileOnly", dependencyNotation)
}

internal fun DependencyHandlerScope.compileOnly(dependencyNotation: Provider<MinimalExternalModuleDependency>) {
    add("compileOnly", dependencyNotation)
}

@JvmName("implementationBundle")
internal fun DependencyHandlerScope.implementation(dependencyNotation: Provider<ExternalModuleDependencyBundle>) {
    add("implementation", dependencyNotation)
}

internal fun DependencyHandlerScope.implementation(dependencyNotation: Provider<MinimalExternalModuleDependency>) {
    add("implementation", dependencyNotation)
}

internal fun DependencyHandlerScope.implementation(dependencyNotation: Project) {
    add("implementation", dependencyNotation)
}

internal fun DependencyHandlerScope.implementation(dependencyNotation: ProjectDependency) {
    add("implementation", dependencyNotation)
}

internal fun DependencyHandlerScope.compileOnly(dependencyNotation: ProjectDependency) {
    add("compileOnly", dependencyNotation)
}

internal fun DependencyHandlerScope.ksp(dependencyNotation: ProjectDependency) {
    add("ksp", dependencyNotation)
}

internal fun DependencyHandlerScope.lintChecks(dependencyNotation: ProjectDependency) {
    add("lintChecks", dependencyNotation)
}

@JvmName("testImplementationBundle")
internal fun DependencyHandlerScope.testImplementation(dependencyNotation: Provider<ExternalModuleDependencyBundle>) {
    add("testImplementation", dependencyNotation)
}

internal fun DependencyHandlerScope.testImplementation(dependencyNotation: Provider<MinimalExternalModuleDependency>) {
    add("testImplementation", dependencyNotation)
}

internal fun DependencyHandlerScope.testImplementation(dependencyNotation: ProjectDependency) {
    add("testImplementation", dependencyNotation)
}
