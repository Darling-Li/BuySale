ALTER TABLE customer_companies
    ADD COLUMN customer_type VARCHAR(20) NOT NULL DEFAULT 'COMPANY' AFTER id;

UPDATE customer_companies
SET customer_type = 'COMPANY';

CREATE INDEX idx_customer_companies_type ON customer_companies (customer_type, company_name);
