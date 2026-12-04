package eu.xenit.gradle.enterprise.conventions.integration.spotless;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import eu.xenit.gradle.enterprise.conventions.integration.AbstractIntegrationTest;
import java.io.IOException;
import org.gradle.testkit.runner.BuildResult;
import org.gradle.testkit.runner.TaskOutcome;
import org.gradle.util.GradleVersion;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class SpotlessConventionsIntegrationTest extends AbstractIntegrationTest {

    private static final String DEFAULTS = "removeUnusedImports";

    @ParameterizedTest(name = "Gradle v{0}")
    @MethodSource("gradleVersions")
    void appliesDefaultsWhenTheProjectHasNoSpotlessConfiguration(String gradleVersion) throws IOException {
        assumeSupportedBySpotless(gradleVersion);
        this.gradleVersion = gradleVersion;
        verifySteps("spotless/noSpotlessConfig", DEFAULTS);
    }

    @ParameterizedTest(name = "Gradle v{0}")
    @MethodSource("gradleVersions")
    void appliesDefaultsBeforeTheProjectsOwnConfiguration(String gradleVersion) throws IOException {
        assumeSupportedBySpotless(gradleVersion);
        this.gradleVersion = gradleVersion;
        verifySteps("spotless/javaConfig", DEFAULTS + ",importOrder");
    }

    @ParameterizedTest(name = "Gradle v{0}")
    @MethodSource("gradleVersions")
    void letsTheProjectClearTheDefaultsAndDeclareItsOwnSteps(String gradleVersion) throws IOException {
        assumeSupportedBySpotless(gradleVersion);
        this.gradleVersion = gradleVersion;
        verifySteps("spotless/clearsSteps", "importOrder");
    }

    @ParameterizedTest(name = "Gradle v{0}")
    @MethodSource("gradleVersions")
    void failsWhenTheProjectRedeclaresADefaultStep(String gradleVersion) throws IOException {
        assumeSupportedBySpotless(gradleVersion);
        this.gradleVersion = gradleVersion;
        BuildResult buildResult = createGradleRunner(integrationTests.resolve("spotless/clashingStep"))
                .withArguments("realizeSpotlessJava")
                .buildAndFail();

        assertTrue(buildResult.getOutput().contains("Multiple steps with name 'removeUnusedImports'"));
    }

    @ParameterizedTest(name = "Gradle v{0}")
    @MethodSource("gradleVersions")
    void appliesDefaultsWhenTheProjectConfiguresOnlyANonJavaFormat(String gradleVersion) throws IOException {
        assumeSupportedBySpotless(gradleVersion);
        this.gradleVersion = gradleVersion;
        verifySteps("spotless/nonJavaConfigOnly", DEFAULTS);
    }

    @ParameterizedTest(name = "Gradle v{0}")
    @MethodSource("gradleVersions")
    void skipsProjectsWithoutTheJavaPlugin(String gradleVersion) throws IOException {
        assumeSupportedBySpotless(gradleVersion);
        this.gradleVersion = gradleVersion;
        createGradleRunner(integrationTests.resolve("spotless/noJavaPlugin"))
                .withArguments("verifyNoJavaFormat")
                .build();
    }

    @ParameterizedTest(name = "Gradle v{0}")
    @MethodSource("gradleVersions")
    void spotlessApplyReportsCompilationErrors(String gradleVersion) throws IOException {
        assumeSupportedBySpotless(gradleVersion);
        this.gradleVersion = gradleVersion;
        verifyCompilationErrorIsReported("spotlessApply");
    }

    @ParameterizedTest(name = "Gradle v{0}")
    @MethodSource("gradleVersions")
    void spotlessCheckReportsCompilationErrors(String gradleVersion) throws IOException {
        assumeSupportedBySpotless(gradleVersion);
        this.gradleVersion = gradleVersion;
        verifyCompilationErrorIsReported("spotlessCheck");
    }

    private void verifyCompilationErrorIsReported(String task) throws IOException {
        BuildResult buildResult = createGradleRunner(integrationTests.resolve("spotless/compileError"))
                .withArguments(task)
                .buildAndFail();

        assertEquals(TaskOutcome.FAILED, buildResult.task(":compileJava").getOutcome());
        assertNull(buildResult.task(":spotlessJava"), "spotlessJava must not run when compilation fails");
        assertTrue(buildResult.getOutput().contains("Broken.java"));
    }

    private BuildResult verifySteps(String project, String expectedSteps) throws IOException {
        return createGradleRunner(integrationTests.resolve(project))
                .withArguments("verifySpotlessSteps", "-PexpectedSteps=" + expectedSteps)
                .build();
    }

    // The test projects use Spotless 8.10, which requires Gradle >= 8.1.
    private static void assumeSupportedBySpotless(String gradleVersion) {
        assumeTrue(GradleVersion.version(gradleVersion).compareTo(GradleVersion.version("8.1")) >= 0,
                "Spotless 8 requires Gradle >= 8.1");
    }
}
