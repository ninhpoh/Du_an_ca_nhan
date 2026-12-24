-- CORE-01: Initial schema for AI Travel Planner (from docs/diagrams/ai_travel_planner.dbml)
-- Note: "user" table is named "app_user" to avoid SQL reserved keyword conflicts.

CREATE TABLE app_user (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_app_user_email UNIQUE (email)
);

CREATE TABLE user_preference (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    travel_style VARCHAR(100),
    interests TEXT,
    preferred_transport VARCHAR(100),
    default_currency VARCHAR(10),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_user_preference_user_id UNIQUE (user_id),
    CONSTRAINT fk_user_preference_user FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE
);

CREATE TABLE destination (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL,
    country VARCHAR(100),
    region VARCHAR(100),
    description TEXT,
    image_url VARCHAR(500),
    latitude DECIMAL(10, 7),
    longitude DECIMAL(10, 7),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE place (
    id BIGINT NOT NULL AUTO_INCREMENT,
    destination_id BIGINT NOT NULL,
    name VARCHAR(200) NOT NULL,
    category VARCHAR(50),
    description TEXT,
    address VARCHAR(255),
    latitude DECIMAL(10, 7),
    longitude DECIMAL(10, 7),
    opening_hours VARCHAR(255),
    estimated_cost DECIMAL(15, 2),
    is_verified BOOLEAN NOT NULL DEFAULT FALSE,
    external_ref VARCHAR(100),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_place_destination FOREIGN KEY (destination_id) REFERENCES destination (id) ON DELETE CASCADE
);

CREATE INDEX idx_place_destination_id ON place (destination_id);

CREATE TABLE trip (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    destination_id BIGINT,
    name VARCHAR(200) NOT NULL,
    origin VARCHAR(255),
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    budget DECIMAL(15, 2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'VND',
    number_of_people INT NOT NULL,
    travel_style VARCHAR(100),
    status VARCHAR(30) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_trip_user FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE RESTRICT,
    CONSTRAINT fk_trip_destination FOREIGN KEY (destination_id) REFERENCES destination (id) ON DELETE SET NULL
);

CREATE INDEX idx_trip_user_id ON trip (user_id);
CREATE INDEX idx_trip_destination_id ON trip (destination_id);

CREATE TABLE trip_member (
    id BIGINT NOT NULL AUTO_INCREMENT,
    trip_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    role VARCHAR(30) NOT NULL,
    joined_at DATETIME(6),
    PRIMARY KEY (id),
    CONSTRAINT uq_trip_member_trip_user UNIQUE (trip_id, user_id),
    CONSTRAINT fk_trip_member_trip FOREIGN KEY (trip_id) REFERENCES trip (id) ON DELETE CASCADE,
    CONSTRAINT fk_trip_member_user FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE CASCADE
);

CREATE TABLE itinerary (
    id BIGINT NOT NULL AUTO_INCREMENT,
    trip_id BIGINT NOT NULL,
    total_estimated_cost DECIMAL(15, 2),
    current_version INT NOT NULL DEFAULT 1,
    status VARCHAR(30),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_itinerary_trip_id UNIQUE (trip_id),
    CONSTRAINT fk_itinerary_trip FOREIGN KEY (trip_id) REFERENCES trip (id) ON DELETE CASCADE
);

CREATE TABLE itinerary_day (
    id BIGINT NOT NULL AUTO_INCREMENT,
    itinerary_id BIGINT NOT NULL,
    day_number INT NOT NULL,
    date DATE,
    summary TEXT,
    PRIMARY KEY (id),
    CONSTRAINT uq_itinerary_day_number UNIQUE (itinerary_id, day_number),
    CONSTRAINT fk_itinerary_day_itinerary FOREIGN KEY (itinerary_id) REFERENCES itinerary (id) ON DELETE CASCADE
);

CREATE TABLE activity (
    id BIGINT NOT NULL AUTO_INCREMENT,
    itinerary_day_id BIGINT NOT NULL,
    place_id BIGINT,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    start_time DATETIME(6) NOT NULL,
    end_time DATETIME(6) NOT NULL,
    estimated_cost DECIMAL(15, 2),
    notes TEXT,
    status VARCHAR(30) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_activity_itinerary_day FOREIGN KEY (itinerary_day_id) REFERENCES itinerary_day (id) ON DELETE CASCADE,
    CONSTRAINT fk_activity_place FOREIGN KEY (place_id) REFERENCES place (id) ON DELETE SET NULL
);

CREATE INDEX idx_activity_itinerary_day_id ON activity (itinerary_day_id);
CREATE INDEX idx_activity_place_id ON activity (place_id);

CREATE TABLE ai_conversation (
    id BIGINT NOT NULL AUTO_INCREMENT,
    trip_id BIGINT NOT NULL,
    user_id BIGINT,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_ai_conversation_trip FOREIGN KEY (trip_id) REFERENCES trip (id) ON DELETE CASCADE,
    CONSTRAINT fk_ai_conversation_user FOREIGN KEY (user_id) REFERENCES app_user (id) ON DELETE SET NULL
);

CREATE INDEX idx_ai_conversation_trip_id ON ai_conversation (trip_id);

CREATE TABLE ai_message (
    id BIGINT NOT NULL AUTO_INCREMENT,
    conversation_id BIGINT NOT NULL,
    role VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    proposed_changes JSON,
    change_status VARCHAR(30),
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_ai_message_conversation FOREIGN KEY (conversation_id) REFERENCES ai_conversation (id) ON DELETE CASCADE
);

CREATE INDEX idx_ai_message_conversation_id ON ai_message (conversation_id);

CREATE TABLE itinerary_version (
    id BIGINT NOT NULL AUTO_INCREMENT,
    itinerary_id BIGINT NOT NULL,
    version_number INT NOT NULL,
    snapshot JSON,
    change_summary VARCHAR(500),
    created_by BIGINT,
    ai_message_id BIGINT,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_itinerary_version_number UNIQUE (itinerary_id, version_number),
    CONSTRAINT fk_itinerary_version_itinerary FOREIGN KEY (itinerary_id) REFERENCES itinerary (id) ON DELETE CASCADE,
    CONSTRAINT fk_itinerary_version_created_by FOREIGN KEY (created_by) REFERENCES app_user (id) ON DELETE SET NULL,
    CONSTRAINT fk_itinerary_version_ai_message FOREIGN KEY (ai_message_id) REFERENCES ai_message (id) ON DELETE SET NULL
);

CREATE TABLE expense (
    id BIGINT NOT NULL AUTO_INCREMENT,
    trip_id BIGINT NOT NULL,
    category VARCHAR(50) NOT NULL,
    amount DECIMAL(15, 2) NOT NULL,
    currency VARCHAR(10) NOT NULL,
    description VARCHAR(255),
    expense_date DATE,
    created_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_expense_trip FOREIGN KEY (trip_id) REFERENCES trip (id) ON DELETE CASCADE
);

CREATE INDEX idx_expense_trip_id ON expense (trip_id);
