SELECT loccode, COUNT(DISTINCT locname) AS different_names
FROM (
    SELECT loccode, locname FROM applicants
    UNION
    SELECT loccode, locname FROM applications
) AS used
GROUP BY loccode
HAVING COUNT(DISTINCT locname) > 1;

CREATE TABLE localities (
    loccode VARCHAR(12)  NOT NULL,
    locname VARCHAR(100) NOT NULL,
    PRIMARY KEY (loccode),
    CONSTRAINT ck_locality_text CHECK (TRIM(loccode) <> '' AND TRIM(locname) <> '')
) ENGINE = InnoDB;

INSERT INTO localities (loccode, locname)
SELECT loccode, MIN(locname)
FROM (
    SELECT loccode, locname FROM applicants
    UNION
    SELECT loccode, locname FROM applications
) AS used
GROUP BY loccode;

SELECT * FROM localities ORDER BY loccode;

ALTER TABLE applicants
    ADD CONSTRAINT fk_applicant_locality
    FOREIGN KEY (loccode) REFERENCES localities (loccode)
    ON DELETE RESTRICT ON UPDATE RESTRICT;
 
ALTER TABLE applicants DROP COLUMN locname;

-- ALTER TABLE applicationslocalities
--     ADD CONSTRAINT fk_application_locality
--     FOREIGN KEY (loccode) REFERENCES localities (loccode)
--     ON DELETE RESTRICT ON UPDATE RESTRICT;
--
-- ALTER TABLE applications DROP COLUMN locname;