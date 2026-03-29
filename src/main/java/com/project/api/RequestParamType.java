package com.project.api;

/** Parameter placement in an HTTP request. */
public enum RequestParamType {
    /** URL query string: ?key=value */
    QUERY_PARAM,
    /** URL path segment: /resource/{id} */
    PATH_PARAM,
    /** HTTP header */
    HEADER,
    /** Multipart form field */
    FORM_PARAM
}
