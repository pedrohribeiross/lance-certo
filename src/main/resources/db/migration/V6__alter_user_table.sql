ALTER TABLE users
    ADD COLUMN password VARCHAR(60),
ADD COLUMN qualification_status VARCHAR(20);

UPDATE users
SET password = '$2a$10$yVF2LGxZjz5HzN8Qv6oxbesBaGqe/HxjeXG7KAEN/kBOcxfLvqX52'
WHERE password IS NULL;

UPDATE users
SET qualification_status = 'PENDING'
WHERE qualification_status IS NULL;

ALTER TABLE users
    ALTER COLUMN password SET NOT NULL,
ALTER
COLUMN qualification_status SET NOT NULL,
ADD CONSTRAINT chk_qualification_status_user CHECK (qualification_status IN ('PENDING', 'APPROVED', 'REJECTED'));