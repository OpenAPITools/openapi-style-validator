package org.openapitools.openapistylevalidator.gradle;

import org.gradle.api.Project;
import org.gradle.testfixtures.ProjectBuilder;
import org.junit.jupiter.api.Test;
import org.openapitools.openapistylevalidator.ValidatorParameters;
import org.openapitools.openapistylevalidator.ValidatorParameters.NamingConvention;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * A simple unit test for the 'org.openapitools.openapistylevalidator' plugin.
 */
public class OpenAPIStyleValidatorGradlePluginTest {

    @Test
    public void pluginRegistersATask() {
        // Create a test project and apply the plugin
        Project project = ProjectBuilder.builder().build();
        project.getPlugins().apply("org.openapitools.openapistylevalidator");

        // Verify the result
        assertNotNull(project.getTasks().findByName("openAPIStyleValidator"));
    }

    @Test
    public void parameterNamingConventionAppliesUnlessOverridden() {
        Project project = ProjectBuilder.builder().build();
        OpenAPIStyleValidatorTask task = project.getTasks().create("validate", OpenAPIStyleValidatorTask.class);
        task.setQueryParamNamingConvention(NamingConvention.CamelCase);
        task.setParameterNamingConvention(NamingConvention.HyphenCase);

        ValidatorParameters parameters = task.createValidatorParameters();
        assertEquals(NamingConvention.HyphenCase, parameters.getPathParamNamingConvention());
        assertEquals(NamingConvention.CamelCase, parameters.getQueryParamNamingConvention());
        assertEquals(NamingConvention.HyphenCase, parameters.getCookieParamNamingConvention());
    }
}
