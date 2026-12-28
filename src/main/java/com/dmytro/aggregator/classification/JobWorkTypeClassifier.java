package com.dmytro.aggregator.classification;

import java.util.Locale;
import java.util.regex.Pattern;

import com.dmytro.aggregator.domain.JobPosting;
import com.dmytro.aggregator.domain.JobPosting.WorkType;

public class JobWorkTypeClassifier {

    private static final WorkTypeRule[] TITLE_RULES = {
            new WorkTypeRule(WorkType.HYBRID, "\\bhybrid\\b"),
            new WorkTypeRule(WorkType.REMOTE, "\\b(remote|work from home|wfh)\\b"),
            new WorkTypeRule(WorkType.ONSITE, "\\b(on[- ]?site|in[- ]office)\\b")
    };

    private static final WorkTypeRule[] DESCRIPTION_RULES = {
            new WorkTypeRule(WorkType.HYBRID, "\\b(hybrid|hybrid work|hybrid schedule|hybrid role)\\b"),
            new WorkTypeRule(WorkType.REMOTE, "\\b(fully remote|remote work|remote role|remote position|work from home|wfh)\\b"),
            new WorkTypeRule(WorkType.ONSITE, "\\b(on[- ]?site role|on[- ]?site position|in[- ]office role|work on[- ]?site)\\b")
    };

    public WorkType classify(JobPosting job) {
        if (job.workType() != WorkType.UNKNOWN) {
            return job.workType();
        }
        WorkType titleWorkType = findMatch(job.title(), TITLE_RULES);
        if (titleWorkType != WorkType.UNKNOWN) {
            return titleWorkType;
        }
        return findMatch(job.description(), DESCRIPTION_RULES);
    }

    private WorkType findMatch(String text, WorkTypeRule[] rules) {
        String normalizedText = text == null ? "" : text.toLowerCase(Locale.ROOT);
        for (WorkTypeRule rule : rules) {
            if (rule.pattern.matcher(normalizedText).find()) {
                return rule.workType;
            }
        }
        return WorkType.UNKNOWN;
    }

    private static class WorkTypeRule {
        private final WorkType workType;
        private final Pattern pattern;

        private WorkTypeRule(WorkType workType, String pattern) {
            this.workType = workType;
            this.pattern = Pattern.compile(pattern);
        }
    }
}
