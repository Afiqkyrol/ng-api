package com.cerouno.mythrift.core.utility;

public class PhoneHelper {
    public static String normalize(String phone) {
        if (phone == null) {
            return null;
        }

        // Remove any non-numeric characters (except potentially '+')
        String cleaned = phone.replaceAll("[^0-9+]", "");

        if (cleaned.startsWith("+60")) {
            return cleaned;
        } else if (cleaned.startsWith("60")) {
            return "+" + cleaned;
        } else if (cleaned.startsWith("0")) {
            return "+60" + cleaned.substring(1);
        } else {
            // Assume it's a number without country code, default to +60?
            // Or just return as is if it doesn't match expected patterns
            return "+60" + cleaned;
        }
    }
}
