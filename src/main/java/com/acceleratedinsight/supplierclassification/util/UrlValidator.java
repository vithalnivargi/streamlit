package com.acceleratedinsight.supplierclassification.util;

import java.net.URI;
import java.net.URISyntaxException;

public class UrlValidator {

    private UrlValidator() {
        // Utility class
    }

    /**
     * Validates if a string is a properly formatted HTTP/HTTPS URL.
     * Matches Python's validators.url() behavior.
     * 
     * @param url The URL string to validate
     * @return true if valid HTTP/HTTPS URL, false otherwise
     */
    public static boolean isValidHttpUrl(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }

        // Trim whitespace
        url = url.trim();

        try {
            URI uri = new URI(url);

            // Must have a scheme (http or https)
            String scheme = uri.getScheme();
            if (scheme == null || scheme.isBlank()) {
                return false;
            }

            // Only allow HTTP and HTTPS
            if (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https")) {
                return false;
            }

            // Must have a host
            String host = uri.getHost();
            if (host == null || host.isBlank()) {
                return false;
            }

            // Host should contain at least one dot (domain.tld)
            // or be localhost or an IP address
            if (!host.contains(".") && 
                !host.equalsIgnoreCase("localhost") && 
                !isIpAddress(host)) {
                return false;
            }

            return true;

        } catch (URISyntaxException e) {
            return false;
        }
    }

    /**
     * Checks if a string is a valid IP address (IPv4 or IPv6)
     */
    private static boolean isIpAddress(String host) {
        // Simple IPv4 check
        if (host.matches("^((25[0-5]|(2[0-4]|1\\d|[1-9]|)\\d)\\.?\\b){4}$")) {
            return true;
        }

        // Simple IPv6 check (contains colons and hex chars)
        if (host.contains(":") && host.matches("^[0-9a-fA-F:]+$")) {
            return true;
        }

        return false;
    }
}