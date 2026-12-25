-- Each language is overridden on its own, and keeps the default it was written against: once the application ships
-- another one, the override is outdated. The defaults that changed before are not known, so an override made earlier
-- starts from the present one.
ALTER TABLE translation
    ADD COLUMN overridden_default_pl TEXT,
    ADD COLUMN overridden_default_en TEXT;

UPDATE translation
SET overridden_default_pl = CASE WHEN message_pl <> default_pl THEN default_pl END,
    overridden_default_en = CASE WHEN message_en <> default_en THEN default_en END
WHERE customized;

ALTER TABLE translation DROP COLUMN customized;
