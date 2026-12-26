package org.jenkinsci.plugins.testresultsanalyzer;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;

import org.htmlunit.html.HtmlForm;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class GlobalConfigurationTest {

    @AfterEach
    void resetPolicy() {
        TestResultsAnalyzerExtension.DESCRIPTOR.setDuplicateTestPolicy(DuplicateTestPolicy.DEFAULT);
    }

    @Test
    void duplicateTestPolicyIsSaved(JenkinsRule j) throws Exception {
        TestResultsAnalyzerExtension.DescriptorImpl descriptor = TestResultsAnalyzerExtension.DESCRIPTOR;
        assertThat(descriptor.getDuplicateTestPolicy(), is(DuplicateTestPolicy.FAILED_IF_ANY_FAILED));

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlForm form = wc.goTo("configure").getFormByName("config");
            form.getSelectByName("duplicateTestPolicy")
                    .setSelectedAttribute(DuplicateTestPolicy.PASSED_IF_ANY_PASSED.name(), true);
            j.submit(form);
        }
        assertThat(descriptor.getDuplicateTestPolicy(), is(DuplicateTestPolicy.PASSED_IF_ANY_PASSED));

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlForm form = wc.goTo("configure").getFormByName("config");
            assertThat(
                    form.getSelectByName("duplicateTestPolicy")
                            .getSelectedOptions()
                            .get(0)
                            .getValueAttribute(),
                    is(DuplicateTestPolicy.PASSED_IF_ANY_PASSED.name()));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc"})
    void invalidNoOfRunsToFetchIsRejected(String value, JenkinsRule j) throws Exception {
        TestResultsAnalyzerExtension.DescriptorImpl descriptor = TestResultsAnalyzerExtension.DESCRIPTOR;
        int noOfRunsToFetch = descriptor.getNoOfRunsToFetch();

        try (JenkinsRule.WebClient wc = j.createWebClient().withThrowExceptionOnFailingStatusCode(false)) {
            HtmlForm form = wc.goTo("configure").getFormByName("config");
            form.getInputByName("noOfRunsToFetch").setValue(value);
            form.getInputByName("showAllBuilds").setChecked(true);
            form.getInputByName("runTimeLowThreshold").setValue("0.9");
            form.getSelectByName("duplicateTestPolicy")
                    .setSelectedAttribute(DuplicateTestPolicy.PASSED_IF_ANY_PASSED.name(), true);
            HtmlPage page = j.submit(form);

            assertThat(page.getWebResponse().getStatusCode(), is(400));
            assertThat(page.asNormalizedText(), containsString("No. of Runs To Fetch Reports"));
        }

        // Nothing is applied, not even the settings that are read first
        assertThat(descriptor.getNoOfRunsToFetch(), is(noOfRunsToFetch));
        assertThat(descriptor.getShowAllBuilds(), is(false));
        assertThat(descriptor.getRunTimeLowThreshold(), is("0.5"));
        assertThat(descriptor.getDuplicateTestPolicy(), is(DuplicateTestPolicy.FAILED_IF_ANY_FAILED));
    }
}
