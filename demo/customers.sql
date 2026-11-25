-- Deterministic synthetic customer locations. No external dataset required.
CREATE TABLE customers (id integer PRIMARY KEY, customer_state varchar(2) NOT NULL);
INSERT INTO customers
SELECT id, CASE
    WHEN bucket < 32 THEN 'SP' WHEN bucket < 48 THEN 'RJ'
    WHEN bucket < 61 THEN 'MG' WHEN bucket < 70 THEN 'PR'
    WHEN bucket < 78 THEN 'RS' WHEN bucket < 84 THEN 'BA'
    WHEN bucket < 89 THEN 'SC' WHEN bucket < 93 THEN 'PE'
    WHEN bucket < 96 THEN 'CE' WHEN bucket < 98 THEN 'GO'
    WHEN bucket < 99 THEN 'AM' ELSE 'ES' END
FROM (SELECT id, (id * 37) % 100 AS bucket FROM generate_series(1,120000) AS id) sample;
ANALYZE customers;

-- Only the database initializer receives the administrative password.
\getenv reader_password REPORT_PASSWORD
CREATE ROLE analytics_reader LOGIN PASSWORD :'reader_password';
GRANT CONNECT ON DATABASE analytics TO analytics_reader;
GRANT USAGE ON SCHEMA public TO analytics_reader;
GRANT SELECT ON customers TO analytics_reader;
