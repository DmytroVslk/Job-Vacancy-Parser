package com.dmytro.aggregator.classification;

import java.util.ArrayList;
import java.util.List;

import com.dmytro.aggregator.domain.JobPosting.JobTag;
import com.dmytro.aggregator.domain.JobPosting.Seniority;
import com.dmytro.aggregator.domain.JobPosting.WorkType;

public class JobTagClassifier {

    public List<JobTag> classify(boolean techRelated, Seniority seniority, WorkType workType) {
        List<JobTag> tags = new ArrayList<>();

        if (techRelated) {
            tags.add(JobTag.TECH);
        }
        switch (seniority) {
            case INTERNSHIP -> tags.add(JobTag.INTERNSHIP);
            case JUNIOR -> tags.add(JobTag.JUNIOR);
            case MID -> tags.add(JobTag.MID);
            case SENIOR -> tags.add(JobTag.SENIOR);
            case LEAD -> tags.add(JobTag.LEAD);
            case UNKNOWN -> {}
        }
        switch (workType) {
            case REMOTE -> tags.add(JobTag.REMOTE);
            case HYBRID -> tags.add(JobTag.HYBRID);
            case ONSITE -> tags.add(JobTag.ONSITE);
            case UNKNOWN -> {}
        }

        return tags;
    }
}
