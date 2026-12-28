-- Add B2B/B2C customer type, CGST/SGST tax split, and UPI QR payload columns to invoices

ALTER TABLE invoices
    ADD COLUMN customer_type VARCHAR(10) NOT NULL DEFAULT 'B2C',
    ADD COLUMN cgst_amount NUMERIC(19, 2) NOT NULL DEFAULT 0,
    ADD COLUMN sgst_amount NUMERIC(19, 2) NOT NULL DEFAULT 0,
    ADD COLUMN upi_qr_payload TEXT;
