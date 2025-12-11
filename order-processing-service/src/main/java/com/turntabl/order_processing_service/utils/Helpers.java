package com.turntabl.order_processing_service.utils;

import java.util.List;

public class Helpers {
    //check for parentStatus
    public static String determineParentStatus(List<String> splitStatuses) {
        boolean allFilled = splitStatuses.stream().allMatch(status -> status.equals("FILLED"));
        if (allFilled) {
            return "FILLED";
        }
        boolean anyOpen = splitStatuses.stream().anyMatch(status -> status.equals("PARTIALLY_FILLED"));
        if (anyOpen) {
            return "PARTIALLY_FILLED";
        }
        boolean allCancelled = splitStatuses.stream().allMatch(status -> status.equals("CANCELLED"));
        if (allCancelled) {
            return "CANCELLED";
        }
        boolean allOpen = splitStatuses.stream().allMatch(status -> status.equals("OPEN"));
        if (allOpen) {
            return "OPEN";
        }
        boolean allFailed = splitStatuses.stream().allMatch(status -> status.equals("FAILED"));
        if (allFailed) {
            return "FAILED";
        }
        return "NEW";
    }

}
