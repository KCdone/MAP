-- Lab 9: ruleaza in plus fata de schema lab8 (aceeasi baza socialnetwork), in pgAdmin (Query Tool).

-- Coloana de parola (hash SHA-256 in hexa); NULL pentru un user inseamna ca nu se poate loga.
ALTER TABLE users ADD COLUMN password VARCHAR;

-- Parola "parola" (hashuita) pentru toti userii existenti, ca sa se poata testa login-ul fara sa
-- se seteze manual o parola pentru fiecare.
UPDATE users SET password = 'a80b568a237f50391d2f1f97beaf99564e33d2e1c8a2e5cac21ceda701570312'
WHERE password IS NULL;

CREATE TABLE messages (
    id       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    from_id  BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    text     VARCHAR NOT NULL,
    date     TIMESTAMP NOT NULL,
    reply_to BIGINT REFERENCES messages (id) ON DELETE SET NULL
);

CREATE TABLE message_recipients (
    message_id BIGINT NOT NULL REFERENCES messages (id) ON DELETE CASCADE,
    to_id      BIGINT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    PRIMARY KEY (message_id, to_id)
);
