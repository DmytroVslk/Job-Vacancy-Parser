package com.dmytro.aggregator.classification;

import java.util.Locale;
import java.util.regex.Pattern;

import com.dmytro.aggregator.domain.JobPosting;
import com.dmytro.aggregator.domain.JobPosting.Seniority;

public class JobSeniorityClassifier {

    private static final SeniorityRule[] TITLE_RULES = {
            new SeniorityRule(Seniority.INTERNSHIP, "\\b(intern|internship)\\b"),
            new SeniorityRule(Seniority.LEAD, "\\b(staff|principal)\\b.*\\b(engineer|developer|architect|sre|scientist)\\b|\\b(engineer|developer|architect|sre|scientist)\\b.*\\b(staff|principal)\\b"),
            new SeniorityRule(Seniority.LEAD, "\\blead\\b"),
            new SeniorityRule(Seniority.SENIOR, "\\b(senior|sr)\\.?\\b"),
            new SeniorityRule(Seniority.MID, "\\b(mid|mid-level|mid level|intermediate)\\b"),
            new SeniorityRule(Seniority.JUNIOR, "\\b(junior|jr)\\.?\\b|\\bentry[- ]level\\b")
    };

    private static final SeniorityRule[] DESCRIPTION_RULES = {
            new SeniorityRule(Seniority.INTERNSHIP, "\\b(internship|intern role|intern position)\\b"),
            new SeniorityRule(Seniority.LEAD, "\\b(lead role|lead position)\\b"),
            new SeniorityRule(Seniority.SENIOR, "\\b(senior[- ]level|senior role|senior position)\\b"),
            new SeniorityRule(Seniority.MID, "\\b(mid[- ]level|intermediate[- ]level|mid role|mid position)\\b"),
            new SeniorityRule(Seniority.JUNIOR, "\\b(junior[- ]level|junior role|junior position|entry[- ]level)\\b")
    };

    public Seniority classify(JobPosting job) {
        Seniority titleSeniority = findMatch(job.title(), TITLE_RULES);
        if (titleSeniority != Seniority.UNKNOWN) {
            return titleSeniority;
        }
        return findMatch(job.description(), DESCRIPTION_RULES);
    }

    private Seniority findMatch(String text, SeniorityRule[] rules) {
        String normalizedText = text == null ? "" : text.toLowerCase(Locale.ROOT);
        for (SeniorityRule rule : rules) {
            if (rule.pattern.matcher(normalizedText).find()) {
                return rule.seniority;
            }
        }
        return Seniority.UNKNOWN;
    }

    private static class SeniorityRule {
        private final Seniority seniority;
        private final Pattern pattern;

        private SeniorityRule(Seniority seniority, String pattern) {
            this.seniority = seniority;
            this.pattern = Pattern.compile(pattern);
        }
    }
}
