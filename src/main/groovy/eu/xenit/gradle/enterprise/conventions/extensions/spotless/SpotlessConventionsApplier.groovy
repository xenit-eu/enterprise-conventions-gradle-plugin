package eu.xenit.gradle.enterprise.conventions.extensions.spotless

import org.gradle.api.Action
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.tasks.compile.JavaCompile

/**
 * Groovy because of classloader reasons, see
 * {@link eu.xenit.gradle.enterprise.conventions.extensions.dockerimagelabels.GradleDockerPluginImageLabelsApplier}.
 * Nothing here is compiled against Spotless, so the project keeps full control of the Spotless version.
 */
class SpotlessConventionsApplier implements Action<Project> {

    private static final String SPOTLESS_PLUGIN_ID = "com.diffplug.spotless"
    private static final List<String> JAVA_DEFAULT_STEPS = ["removeUnusedImports"]
    private static final String SPOTLESS_JAVA_TASK = "spotlessJava"

    @Override
    void execute(Project project) {
        project.pluginManager.withPlugin(SPOTLESS_PLUGIN_ID) {
            project.pluginManager.withPlugin("java") {
                project.extensions.getByName("spotless").java({ javaExtension ->
                    JAVA_DEFAULT_STEPS.each { addDefaultStep(project, javaExtension, it) }
                } as Action)
                runSpotlessJavaAfterCompilation(project)
            }
        }
    }

    // Spotless parses the sources to format them. On sources that do not compile it fails with an error that does
    // not name the offending file, so the compiler gets to report the error first. This only orders the tasks: it
    // does not make spotlessApply or spotlessCheck compile the project.
    private static void runSpotlessJavaAfterCompilation(Project project) {
        project.tasks.named(SPOTLESS_JAVA_TASK) { task ->
            task.mustRunAfter(project.tasks.withType(JavaCompile))
        }
    }

    private static void addDefaultStep(Project project, javaExtension, String method) {
        if (!javaExtension.respondsTo(method)) {
            throw new GradleException(
                    ("Spotless step '${method}' is not supported by the Spotless version of project"
                            + " '${project.path}'. Upgrade Spotless to a version that provides it.").toString())
        }
        javaExtension."$method"()
    }
}
