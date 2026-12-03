-- Score de confiabilidade (Etapa 4 do plano-mestre, LEVANTAMENTO_V2 §A5).
-- O score é calculado no servidor a partir dos eventos: 500 + soma dos pontos, limitado a 0..1000.
-- O app só mostra. Nada de nota fixa ou "IA".

CREATE TABLE trust_events (
    id             TEXT PRIMARY KEY,
    -- Dono do score. Conta apagada leva os eventos junto.
    user_id        TEXT NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type           TEXT NOT NULL CHECK (type IN (
                       'CONFIRMACAO_RECEBIDA',   -- +5, outra pessoa confirmou seu relato (máx. 10 por relato)
                       'RELATO_CONFIRMADO_3',    -- +15, seu relato chegou a 3 confirmações
                       'RELATO_REMOVIDO',        -- -60, a moderação removeu seu relato denunciado
                       'DENUNCIA_PROCEDENTE',    -- +10, a moderação deu razão à sua denúncia
                       'DENUNCIA_IMPROCEDENTE'   -- -10, a moderação manteve o relato que você denunciou
                   )),
    points         INTEGER NOT NULL,
    -- Sem FK: o relato pode ser apagado (pela moderação ou pelo autor) e o evento continua valendo.
    incident_id    TEXT,
    -- Cada evento vale uma vez: confirmar, retirar e confirmar de novo não soma pontos outra vez.
    -- É um SHA-256 de tipo + dono + relato + quem gerou: não guarda quem confirmou em texto.
    event_key      TEXT NOT NULL UNIQUE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX trust_events_user_idx ON trust_events (user_id, created_at DESC);

-- Decisão da moderação sobre cada denúncia (o relato removido leva as denúncias junto; o evento fica).
ALTER TABLE incident_reports
    ADD COLUMN outcome TEXT CHECK (outcome IN ('PROCEDENTE', 'IMPROCEDENTE'));

-- Conta nova começa em 500 ("Novo"). Contas antigas com 0 (padrão do V1) ou 940 (nota fixa antiga) vão para 500.
ALTER TABLE users ALTER COLUMN trust_score SET DEFAULT 500;
UPDATE users SET trust_score = 500 WHERE trust_score IN (0, 940);
