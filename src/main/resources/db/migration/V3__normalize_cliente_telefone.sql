UPDATE cliente
SET telefone = regexp_replace(telefone, '[^0-9]', '', 'g');

ALTER TABLE cliente
    ALTER COLUMN telefone TYPE VARCHAR(11),
    ADD CONSTRAINT ck_cliente_telefone_formato
        CHECK (telefone ~ '^[0-9]{10,11}$');
