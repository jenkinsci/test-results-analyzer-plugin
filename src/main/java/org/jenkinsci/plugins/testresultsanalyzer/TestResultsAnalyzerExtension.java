package org.jenkinsci.plugins.testresultsanalyzer;

import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.model.Action;
import hudson.model.Describable;
import hudson.model.Descriptor;
import hudson.model.Job;
import hudson.util.FormValidation;
import java.util.Collection;
import java.util.Collections;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import jenkins.model.TransientActionFactory;
import net.sf.json.JSONObject;
import org.kohsuke.stapler.QueryParameter;
import org.kohsuke.stapler.StaplerRequest2;

@Extension
public class TestResultsAnalyzerExtension extends TransientActionFactory<Job>
        implements Describable<TestResultsAnalyzerExtension> {

    @Override
    public @NonNull Collection<? extends Action> createFor(@NonNull Job target) {
        return Collections.singleton(new TestResultsAnalyzerAction(target));
    }

    @Override
    public Class<Job> type() {
        return Job.class;
    }

    // based on DiskUsageProjectActionFactory
    @Extension
    public static final DescriptorImpl DESCRIPTOR = new DescriptorImpl();

    public Descriptor<TestResultsAnalyzerExtension> getDescriptor() {
        return DESCRIPTOR;
    }

    public static class DescriptorImpl extends Descriptor<TestResultsAnalyzerExtension> {

        private static final String PASSED_STATUS_COLOR = "#92D050";
        private static final String FAILED_STATUS_COLOR = "#F37A7A";
        private static final String SKIP_STATUS_COLOR = "#FDED72";
        private static final String NA_STATUS_COLOR = "#E8F5FF";
        private static final String PASSED_REPRESENTATION = "PASSED";
        private static final String FAILED_REPRESENTATION = "FAILED";
        private static final String SKIPPED_REPRESENTATION = "SKIPPED";
        private static final String NA_REPRESENTATION = "N/A";
        private String noOfBuilds = "10";
        private int noOfRunsToFetch = -1;
        private boolean showAllBuilds = false;
        private boolean showBuildTime = false;
        private boolean showLineGraph = true;
        private boolean showBarGraph = true;
        private boolean showPieGraph = true;
        private boolean hideConfigurationMethods = false;
        private String runTimeLowThreshold = "0.5";
        private String runTimeHighThreshold = "1.0";
        private DuplicateTestPolicy duplicateTestPolicy = DuplicateTestPolicy.DEFAULT;

        private static final String passFailString = "passfail";
        private static final String runtimeString = "runtime";
        private static final String passRateString = "passrate";
        private static final String COUNT_BY_TESTS = "tests";
        private static final String COUNT_BY_CLASSES = "classes";
        private static final String COUNT_BY_PACKAGES = "packages";
        private boolean useCustomStatusNames;
        private String passedRepresentation = "PASSED";
        private String failedRepresentation = "FAILED";
        private String skippedRepresentation = "SKIPPED";
        private String naRepresentation = "N/A";

        private boolean useCustomStatusColors;
        private String passedColor = PASSED_STATUS_COLOR;
        private String failedColor = FAILED_STATUS_COLOR;
        private String skippedColor = SKIP_STATUS_COLOR;
        private String naColor = NA_STATUS_COLOR;

        // true = Show Test Runtimes in Charts instead of Passes and Failures
        private String chartDataType = passFailString;

        /** What builds are labelled by on the analyzer page: their number, display name or date. */
        private String buildLabel = BUILD_LABEL_NAME;

        static final String BUILD_LABEL_NUMBER = "number";
        static final String BUILD_LABEL_NAME = "name";
        static final String BUILD_LABEL_DATE = "date";

        // What the pass and fail charts count: tests, classes or packages
        private String chartCountBy = COUNT_BY_TESTS;

        public DescriptorImpl() {
            // jenkins actually will edit your program's memory and set variables
            load();
        }

        @Override
        public String getDisplayName() {
            return "Test Results Analyzer";
        }

        @Override
        public boolean configure(StaplerRequest2 req, JSONObject formData) throws FormException {
            // Checked before anything is assigned, so that a rejected save changes no setting
            if (intValidation(formData.optString("noOfRunsToFetch")).kind != FormValidation.Kind.OK) {
                throw new FormException(
                        "Test Results Analyzer: \"No. of Runs To Fetch Reports\" must be a number", "noOfRunsToFetch");
            }
            duplicateTestPolicy = parseDuplicateTestPolicy(formData.optString("duplicateTestPolicy"));
            buildLabel = buildLabel(formData.optString("buildLabel"));
            chartCountBy = chartCountBy(formData.optString("chartCountBy"));
            try {
                noOfBuilds = formData.getString("noOfBuilds");
                noOfRunsToFetch = formData.getInt("noOfRunsToFetch");
                showAllBuilds = formData.getBoolean("showAllBuilds");
                showBuildTime = formData.getBoolean("showBuildTime");
                hideConfigurationMethods = formData.getBoolean("hideConfigurationMethods");
                showLineGraph = formData.getBoolean("showLineGraph");
                showBarGraph = formData.getBoolean("showBarGraph");
                showPieGraph = formData.getBoolean("showPieGraph");
                runTimeLowThreshold = formData.getString("runTimeLowThreshold");
                runTimeHighThreshold = formData.getString("runTimeHighThreshold");
                chartDataType = formData.getString("chartDataType");
                if (formData.containsKey("useCustomStatusNames")) {
                    JSONObject customData = formData.getJSONObject("useCustomStatusNames");
                    useCustomStatusNames = true;
                    passedRepresentation = customData.getString("passedRepresentation");
                    failedRepresentation = customData.getString("failedRepresentation");
                    skippedRepresentation = customData.getString("skippedRepresentation");
                    naRepresentation = customData.getString("naRepresentation");
                } else {
                    useCustomStatusNames = false;
                    passedRepresentation = PASSED_REPRESENTATION;
                    failedRepresentation = FAILED_REPRESENTATION;
                    skippedRepresentation = SKIPPED_REPRESENTATION;
                    naRepresentation = NA_REPRESENTATION;
                }
                if (formData.containsKey("useCustomStatusColors")) {
                    JSONObject customData = formData.getJSONObject("useCustomStatusColors");
                    useCustomStatusColors = true;
                    passedColor = customData.getString("passedColor");
                    failedColor = customData.getString("failedColor");
                    skippedColor = customData.getString("skippedColor");
                    naColor = customData.getString("naColor");
                } else {
                    useCustomStatusColors = false;
                    passedColor = PASSED_STATUS_COLOR;
                    failedColor = FAILED_STATUS_COLOR;
                    skippedColor = SKIP_STATUS_COLOR;
                    naColor = NA_STATUS_COLOR;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            save();
            return true;
        }

        public String getNoOfBuilds() {
            return noOfBuilds;
        }

        public int getNoOfRunsToFetch() {
            return noOfRunsToFetch;
        }

        public boolean getShowAllBuilds() {
            return showAllBuilds;
        }

        public boolean getShowLineGraph() {
            return showLineGraph;
        }

        public boolean getShowBarGraph() {
            return showBarGraph;
        }

        public boolean getShowPieGraph() {
            return showPieGraph;
        }

        public boolean getHideConfigurationMethods() {
            return hideConfigurationMethods;
        }

        public boolean getShowBuildTime() {
            return showBuildTime;
        }

        public String getRunTimeLowThreshold() {
            return runTimeLowThreshold;
        }

        public String getRunTimeHighThreshold() {
            return runTimeHighThreshold;
        }

        public String getChartDataType() {
            return chartDataType;
        }

        /** How to show a test that was executed more than once in a build. */
        public DuplicateTestPolicy getDuplicateTestPolicy() {
            return duplicateTestPolicy != null ? duplicateTestPolicy : DuplicateTestPolicy.DEFAULT;
        }

        public void setDuplicateTestPolicy(DuplicateTestPolicy duplicateTestPolicy) {
            this.duplicateTestPolicy = duplicateTestPolicy;
        }

        public DuplicateTestPolicy[] getDuplicateTestPolicies() {
            return DuplicateTestPolicy.values();
        }

        private static DuplicateTestPolicy parseDuplicateTestPolicy(String value) {
            for (DuplicateTestPolicy policy : DuplicateTestPolicy.values()) {
                if (policy.name().equals(value)) {
                    return policy;
                }
            }
            return DuplicateTestPolicy.DEFAULT;
        }

        /** One of {@code number}, {@code name} or {@code date}. */
        public String getBuildLabel() {
            return buildLabel(buildLabel);
        }

        /** Settings saved before the option existed have no value, so builds are labelled by name. */
        private static String buildLabel(String value) {
            return BUILD_LABEL_NUMBER.equals(value) || BUILD_LABEL_DATE.equals(value) ? value : BUILD_LABEL_NAME;
        }

        /** One of {@code tests}, {@code classes} or {@code packages}. */
        public String getChartCountBy() {
            return chartCountBy(chartCountBy);
        }

        /** Settings saved before the option existed have no value, so test cases are counted. */
        private static String chartCountBy(String value) {
            return COUNT_BY_CLASSES.equals(value) || COUNT_BY_PACKAGES.equals(value) ? value : COUNT_BY_TESTS;
        }

        public String getPassFailString() {
            return passFailString;
        }

        public String getRuntimeString() {
            return runtimeString;
        }

        public String getPassRateString() {
            return passRateString;
        }

        public String getPassedRepresentation() {
            return passedRepresentation;
        }

        public boolean isUseCustomStatusNames() {
            return useCustomStatusNames;
        }

        public String getFailedRepresentation() {
            return failedRepresentation;
        }

        public String getSkippedRepresentation() {
            return skippedRepresentation;
        }

        public String getNaRepresentation() {
            return naRepresentation;
        }

        public boolean isUseCustomStatusColors() {
            return useCustomStatusColors;
        }

        public String getPassedColor() {
            return passedColor;
        }

        public String getFailedColor() {
            return failedColor;
        }

        public String getSkippedColor() {
            return skippedColor;
        }

        public String getNaColor() {
            return naColor;
        }

        public FormValidation doCheckNoOfRunsToFetch(@QueryParameter String noOfRunsToFetch) {
            return intValidation(noOfRunsToFetch);
        }

        public FormValidation doCheckNoOfBuilds(@QueryParameter String noOfBuilds) {
            return intValidation(noOfBuilds);
        }

        public FormValidation doCheckPassedRepresentation(@QueryParameter String passedRepresentation) {
            return valueValidation(passedRepresentation);
        }

        public FormValidation doCheckFailedRepresentation(@QueryParameter String failedRepresentation) {
            return valueValidation(failedRepresentation);
        }

        public FormValidation doCheckSkippedRepresentation(@QueryParameter String skippedRepresentation) {
            return valueValidation(skippedRepresentation);
        }

        public FormValidation doCheckNaRepresentation(@QueryParameter String naRepresentation) {
            return valueValidation(naRepresentation);
        }

        private FormValidation intValidation(String value) {
            if (value == null || value.isBlank()) return FormValidation.error("Entered value should not be empty");

            try {
                Integer.valueOf(value);
            } catch (NumberFormatException e) {
                return FormValidation.error("Entered value is not a number. Please enter a valid number.");
            }
            return FormValidation.ok();
        }

        private FormValidation valueValidation(String value) {
            if (value == null || value.isBlank()) return FormValidation.error("Entered value should not be empty");
            Pattern regex = Pattern.compile("[<>{}*\\\"\'$&+,:;=?@#|]");
            Matcher matcher = regex.matcher(value);
            if (matcher.find()) return FormValidation.error("Entered value should not have special characters.");
            return FormValidation.ok();
        }

        public FormValidation doCheckPassedColor(@QueryParameter String passedColor) {
            return colorValidation(passedColor);
        }

        public FormValidation doCheckFailedColor(@QueryParameter String failedColor) {
            return colorValidation(failedColor);
        }

        public FormValidation doCheckSkippedColor(@QueryParameter String skippedColor) {
            return colorValidation(skippedColor);
        }

        public FormValidation doCheckNaColor(@QueryParameter String naColor) {
            return colorValidation(naColor);
        }

        private FormValidation colorValidation(String value) {
            if (value == null || value.isBlank()) return FormValidation.error("Entered value should not be empty");
            final String HEX_PATTERN = "^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$";
            Pattern regex = Pattern.compile(HEX_PATTERN);
            Matcher matcher = regex.matcher(value);
            if (!matcher.matches()) return FormValidation.error("Entered value should be a valid HEX Color");
            return FormValidation.ok();
        }
    }
}
