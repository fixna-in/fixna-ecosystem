-- Platform schema: corporate-site contact enquiries (consolidated platform-api).
CREATE TABLE contacts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(120) NOT NULL,
    company VARCHAR(200) NULL,
    email VARCHAR(320) NOT NULL,
    phone VARCHAR(40) NULL,
    requirement TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_contacts_email ON contacts(email);
