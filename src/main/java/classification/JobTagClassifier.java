package classification;

import java.util.ArrayList;
import java.util.List;

public class JobTagClassifier {

    public List<String> classify(boolean techRelated, String seniority, String workType) {
        List<String> tags = new ArrayList<>();

        if (techRelated) {
            tags.add("tech");
        }
        addIfPresent(tags, seniority);
        addIfPresent(tags, workType);

        return tags;
    }

    private void addIfPresent(List<String> tags, String value) {
        if (value != null && !value.isBlank() && !tags.contains(value)) {
            tags.add(value);
        }
    }
}
