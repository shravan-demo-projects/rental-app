package com.rental.dto;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BulkInviteRowsResponse {
    private Map<String, Integer> summary = new HashMap<>();
    private List<BulkInviteRowResult> results;

    public Map<String, Integer> getSummary() { return summary; }
    public void setSummary(Map<String, Integer> summary) { this.summary = summary; }

    public List<BulkInviteRowResult> getResults() { return results; }
    public void setResults(List<BulkInviteRowResult> results) { this.results = results; }
}
