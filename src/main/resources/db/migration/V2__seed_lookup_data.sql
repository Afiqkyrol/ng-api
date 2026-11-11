-- Seed lookup data. These IDs are referenced by the ROLE_* and GSTS_* values in AppConstants,
-- so they are set explicitly and must stay in sync with it.

INSERT INTO lt_role (id, role, description, status, created_at) VALUES
    (1, 'ADMIN', 'Administrator', TRUE, UTC_TIMESTAMP(6)),
    (2, 'USER', 'Registered user', TRUE, UTC_TIMESTAMP(6));

INSERT INTO lt_general_status (id, code, description, active, created_at) VALUES
    (1, 'ACTIVE', 'Active', TRUE, UTC_TIMESTAMP(6)),
    (2, 'INACTIVE', 'Inactive', TRUE, UTC_TIMESTAMP(6)),
    (3, 'CANCELED', 'Canceled', TRUE, UTC_TIMESTAMP(6)),
    (4, 'CLOSED', 'Closed', TRUE, UTC_TIMESTAMP(6)),
    (5, 'UNPAID', 'Unpaid', TRUE, UTC_TIMESTAMP(6)),
    (6, 'PENDING', 'Pending', TRUE, UTC_TIMESTAMP(6)),
    (7, 'EXPIRED', 'Expired', TRUE, UTC_TIMESTAMP(6)),
    (8, 'PAID', 'Paid', TRUE, UTC_TIMESTAMP(6)),
    (9, 'ARCHIVE', 'Archive', TRUE, UTC_TIMESTAMP(6)),
    (10, 'REJECTED', 'Rejected', TRUE, UTC_TIMESTAMP(6)),
    (11, 'APPROVED', 'Approved', TRUE, UTC_TIMESTAMP(6));
