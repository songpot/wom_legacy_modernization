-- Base Info module: Reference Type / Reference Code.
-- REFERENCE_TYPE is not part of the approved dump, so its POC rows are synthetic
-- and seeded from the approved UI mock (documented in mock data dictionary).
CREATE TABLE basedata.reference_type (
    type_id        BIGINT       NOT NULL,
    type_label     VARCHAR(255) NOT NULL,
    abbreviation   VARCHAR(255) NOT NULL,
    description    VARCHAR(510) NOT NULL,
    last_modified  TIMESTAMP(0) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version        INTEGER      NOT NULL DEFAULT 0,
    CONSTRAINT pk_reference_type PRIMARY KEY (type_id)
);

CREATE UNIQUE INDEX ux_reference_type_label ON basedata.reference_type (type_label);

CREATE TABLE basedata.reference_code (
    reference_type_id        BIGINT       NOT NULL,
    reference_code           BIGINT       NOT NULL,
    last_modified            TIMESTAMP(0) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    code_label               VARCHAR(255) NOT NULL,
    abbreviation             VARCHAR(255) NOT NULL,
    description              VARCHAR(510) NOT NULL,
    valid_ind_code           BIGINT       NOT NULL DEFAULT 1,
    child_reference_type_id  BIGINT,
    child_attribute_type_id  BIGINT,
    version                  INTEGER      NOT NULL DEFAULT 0,
    CONSTRAINT pk_reference_code PRIMARY KEY (reference_type_id, reference_code)
);

CREATE INDEX ix_reference_code_label ON basedata.reference_code (reference_type_id, code_label);
CREATE INDEX ix_reference_code_valid ON basedata.reference_code (reference_type_id, valid_ind_code);

COMMENT ON COLUMN basedata.reference_code.valid_ind_code IS '1 = enabled, 0 = disabled; POC soft-delete sets 0 (see import-procedure/security decisions)';

INSERT INTO basedata.reference_type (type_id, type_label, abbreviation, description, last_modified) VALUES
    (24,    'MENU_SHOW',                  'MENU_SHOW',                  'MENU_SHOW', '2015-01-12 15:07:32'),
    (41,    'BULK_LOAD_TYPE',             'BULK_LOAD_TYPE',             'BULK_LOAD_TYPE', '2018-05-07 11:36:53'),
    (44,    'BULK_LOAD_STATUS',           'BULK_LOAD_STATUS',           'BULK_LOAD_STATUS', '2018-05-07 11:36:53'),
    (65,    'EVENT_CLASS',                'EVENT CLASS',                'A general classification of the event that is used for reporting purposes.', '1997-07-29 11:40:03'),
    (66,    'PARTY_TYPE',                 'PARTY TYPE',                 'Type of party', '1997-07-29 11:40:03'),
    (67,    'PAYMENT_TYPE',               'PAYMENT TYPE',               'Payment channel type', '2019-02-03 09:11:20'),
    (68,    'REPLY_CLASS',                'REPLY CLASS',                'Reply classification', '2019-02-03 09:11:20'),
    (69,    'SERVICE_TYPE',               'SERVICE TYPE',               'Service type reference', '2020-09-11 16:45:02'),
    (70,    'SYSTEM_TYPE',                'SYSTEM TYPE',                'Downstream system reference', '2020-09-11 16:45:02'),
    (2000,  'CREDIT_LIMTT_TYPE',          'CREDIT_LIMTT_TYPE',          'CREDIT_LIMTT_TYPE', '2020-07-06 12:06:35'),
    (2002,  'CREDIT_UNIT',                'CREDIT_UNIT',                'CREDIT_UNIT', '2018-05-14 09:18:04'),
    (20034, 'NORMALISED_EVENT_TYPE_ID',   'NORMALISED_EVENT_TYPE_ID',   'The type of the NORMALISED_EVENT_TYPE_ID charging purposes', '2013-11-01 10:26:56'),
    (60038, 'GSM_NE_TYPE',                'GSM NE TYPE',                'The type of the GSM event for charging purposes', '2013-11-01 10:26:56');

-- EVENT_CLASS codes (-2 Queue, -1 Process, 0 Success, 1 Error) are seeded AFTER
-- the SIT import (load_poc.py --seed-event-classes) so the reconciliation compares
-- the imported REFERENCE_CODE rows without synthetic rows mixed in.
