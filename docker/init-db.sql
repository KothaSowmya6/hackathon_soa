-- Initialize logical databases for SwiftDispatch Microservices
CREATE DATABASE auth_db;
CREATE DATABASE shipment_db;
CREATE DATABASE tracking_db;
CREATE DATABASE notification_db;

GRANT ALL PRIVILEGES ON DATABASE auth_db TO postgres;
GRANT ALL PRIVILEGES ON DATABASE shipment_db TO postgres;
GRANT ALL PRIVILEGES ON DATABASE tracking_db TO postgres;
GRANT ALL PRIVILEGES ON DATABASE notification_db TO postgres;
