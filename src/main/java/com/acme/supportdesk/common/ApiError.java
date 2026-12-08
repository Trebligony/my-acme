package com.acme.supportdesk.common;

import java.util.List;

/** The JSON body returned for every error response. */
public record ApiError(int status, String error, List<String> details) {
}
