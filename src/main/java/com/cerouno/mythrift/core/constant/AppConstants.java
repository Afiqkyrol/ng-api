package com.cerouno.mythrift.core.constant;

public interface AppConstants {

    // Common Messages
    public static final String ERROR_MSG = "An error occurred!";
    public static final String SUCCESS_MSG = "Operation was successful!";
    public static final String INVALID_TOKEN_MSG = "Invalid token provided!";

    // Date format patterns
    public static final String DATE_FORMAT = "yyyy-MM-dd";

    // Lookup tables
    public static final String LT_GENERAL_STATUS_TABLE = "LT001";

    // Roles
    public static final Long ROLE_ADMIN = 1L;
    public static final Long ROLE_USER = 2L;

    // Status
    public static final Long GSTS_ACTIVE = 1L;
    public static final Long GSTS_INACTIVE = 2L;
    public static final Long GSTS_CANCELED = 3L;
    public static final Long GSTS_CLOSED = 4L;
    public static final Long GSTS_UNPAID = 5L;
    public static final Long GSTS_PENDING = 6L;
    public static final Long GSTS_EXPIRED = 7L;
    public static final Long GSTS_PAID = 8L;
    public static final Long GSTS_ARCHIVE = 9L;
    public static final Long GSTS_REJECTED = 10L;
    public static final Long GSTS_APPROVED = 11L;

}
