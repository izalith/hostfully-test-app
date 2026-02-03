CREATE TABLE IF NOT EXISTS property (
    id UUID DEFAULT RANDOM_UUID() PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    userId VARCHAR(255) NOT NULL,
    description VARCHAR(1000),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS booking (
    id UUID DEFAULT RANDOM_UUID() PRIMARY KEY,
    property_id UUID NOT NULL,
    guest VARCHAR(255) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_booking_property FOREIGN KEY (property_id) REFERENCES property(id)
);

CREATE TABLE IF NOT EXISTS block (
    id UUID DEFAULT RANDOM_UUID() PRIMARY KEY,
    property_id UUID NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    reason VARCHAR(500),
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_block_property FOREIGN KEY (property_id) REFERENCES property(id)
);

CREATE INDEX IF NOT EXISTS idx_booking_property_dates ON booking(property_id, start_date, end_date);
CREATE INDEX IF NOT EXISTS idx_block_property_dates ON block(property_id, start_date, end_date);