-- Event Info POC schema.  Column names are the lower-case legacy names; the
-- Oracle side keeps the original upper-case CAT_RTC_OM.NORMALISED_EVENT table.
-- No FK on PARENT_NORMALISED_EVENT_ID: 141,644 of 1,060,083 parent references in
-- the approved SIT dump point outside the export window (see reconciliation).
CREATE TABLE event.normalised_event (
    normalised_event_id          BIGINT        NOT NULL,
    last_modified                TIMESTAMP(0),
    normalised_event_type_id     BIGINT,
    parent_normalised_event_id   BIGINT,
    normalised_event_file_id     BIGINT,
    file_record_nr               NUMERIC(13, 2),
    external_file_record_nr      VARCHAR(40),
    original_file_id             BIGINT,
    original_file_record_nr      BIGINT,
    reprocessed_count            BIGINT,
    a_party_id                   VARCHAR(128),
    a_party_network_id           VARCHAR(128),
    a_party_name                 VARCHAR(128),
    a_party_ton_code             BIGINT,
    a_party_cell_id              VARCHAR(40),
    a_party_carrier_code         BIGINT,
    a_party_location_code        BIGINT,
    a_party_route                VARCHAR(160),
    b_party_id                   VARCHAR(128),
    b_party_network_id           VARCHAR(128),
    b_party_name                 VARCHAR(128),
    b_party_ton_code             BIGINT,
    b_party_cell_id              VARCHAR(40),
    b_party_carrier_code         BIGINT,
    b_party_location_code        BIGINT,
    b_party_route                VARCHAR(160),
    c_party_id                   VARCHAR(128),
    c_party_network_id           VARCHAR(128),
    c_party_name                 VARCHAR(128),
    c_party_internal_id          BIGINT,
    c_party_ton_code             BIGINT,
    c_party_cell_id              VARCHAR(40),
    c_party_carrier_code         BIGINT,
    c_party_location_code        BIGINT,
    c_party_route                VARCHAR(160),
    full_path                    VARCHAR(80),
    cascade_carrier_code         BIGINT,
    switch_start_date            TIMESTAMP(0),
    charge_start_date            TIMESTAMP(0),
    period_start_date            TIMESTAMP(0),
    period_end_date              TIMESTAMP(0),
    event_source                 VARCHAR(80),
    event_class_code             BIGINT,
    bill_run_id                  BIGINT,
    root_customer_node_id        BIGINT,
    event_type_code              BIGINT,
    event_sub_type_code          BIGINT,
    duration                     NUMERIC(11, 2),
    volume                       NUMERIC(18, 0),
    pulses                       BIGINT,
    charge                       NUMERIC(18, 2),
    currency_id                  BIGINT,
    rate_band                    VARCHAR(80),
    general_1                    VARCHAR(510),
    general_2                    VARCHAR(510),
    general_3                    VARCHAR(510),
    general_4                    VARCHAR(510),
    general_5                    VARCHAR(510),
    general_6                    VARCHAR(510),
    general_7                    VARCHAR(510),
    general_8                    VARCHAR(510),
    general_9                    VARCHAR(510),
    general_10                   VARCHAR(510),
    general_11                   VARCHAR(510),
    general_12                   VARCHAR(510),
    general_13                   VARCHAR(510),
    general_14                   VARCHAR(510),
    general_15                   VARCHAR(510),
    general_16                   VARCHAR(510),
    general_17                   VARCHAR(510),
    general_18                   VARCHAR(510),
    general_19                   VARCHAR(1000),
    general_20                   BYTEA,
    dummy                        VARCHAR(2),
    error_message_id             BIGINT        NOT NULL,
    error_message                VARCHAR(510)  NOT NULL,
    CONSTRAINT pk_normalised_event PRIMARY KEY (normalised_event_id)
);

-- Indexes follow the UI search fields (see 09-wom-ui-mockup screen inventory).
CREATE INDEX ix_ne_charge_start_date ON event.normalised_event (charge_start_date);
CREATE INDEX ix_ne_external_file_record_nr ON event.normalised_event (external_file_record_nr);
CREATE INDEX ix_ne_a_party_id ON event.normalised_event (a_party_id);
CREATE INDEX ix_ne_parent_id ON event.normalised_event (parent_normalised_event_id);
CREATE INDEX ix_ne_event_type_code ON event.normalised_event (event_type_code);
CREATE INDEX ix_ne_class_start ON event.normalised_event (event_class_code, charge_start_date);
CREATE INDEX ix_ne_event_source ON event.normalised_event (event_source);

COMMENT ON TABLE event.normalised_event IS 'Read-only copy of approved SIT NORMALISED_EVENT rows';
COMMENT ON COLUMN event.normalised_event.charge_start_date IS 'UI label "Event Start Date" (evidence: legacy/php/cat_rtc_om/check_change_sim_ws.php)';
