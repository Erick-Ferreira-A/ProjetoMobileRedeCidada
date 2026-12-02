# Rede Cidadã: diagramas ER (base para o Miro)

Conferido com o código do branch `agent/claude-design-system` em 25/11/2026 (`DatabaseFactory.kt`).
Legenda no Miro: **cinza** = existe hoje · **azul** = novo · **vermelho** = problema a corrigir.

---

## Quadro A: Hoje (SQLite no servidor + celular)

Linhas tracejadas (`..`) = relação **sem FK declarada** no banco (vermelho no Miro).

```mermaid
erDiagram
    users {
        TEXT id PK
        TEXT name
        TEXT email UK
        TEXT cpf_masked "sempre vazio - remover"
        TEXT password_hash "BCrypt"
        TEXT neighborhood
        INTEGER trust_score "fixo 940"
        INTEGER anonymous_default "bool"
        REAL geofence_radius
        INTEGER terms_accepted_at "ms"
        INTEGER created_at "ms"
    }
    incidents {
        TEXT id PK
        TEXT reporter_id "sem FK"
        TEXT category
        TEXT custom_badge_title
        TEXT title
        TEXT description
        TEXT address
        TEXT neighborhood
        REAL latitude
        REAL longitude
        INTEGER is_anonymous "bool"
        TEXT status
        TEXT authority_assigned "texto fixo"
        TEXT ai_safety_recommendation "texto fixo"
        INTEGER verified "bool"
        INTEGER confirmations "recalculado"
        INTEGER comments_count "solto"
        INTEGER shares_count "solto"
        INTEGER hidden "bool"
        INTEGER reviewed "bool"
        INTEGER distance_meters "legado"
        TEXT time_ago "legado"
        REAL map_x_fraction "legado"
        REAL map_y_fraction "legado"
        INTEGER user_confirmed "legado"
        INTEGER created_at "ms"
    }
    incident_media {
        TEXT id PK
        TEXT incident_id FK
        TEXT uploader_id "sem FK"
        TEXT file_name
        TEXT mime_type
        INTEGER size_bytes
        INTEGER created_at "ms"
    }
    comments {
        TEXT id PK
        TEXT incident_id FK
        TEXT author_name "texto, nao id"
        TEXT content
        INTEGER is_official_authority "bool"
        TEXT time_ago "legado"
        INTEGER created_at "ms"
    }
    incident_confirmations {
        TEXT incident_id PK,FK
        TEXT user_id PK "sem FK"
        INTEGER created_at "ms"
    }
    incident_reports {
        TEXT id PK
        TEXT incident_id FK
        TEXT reporter_user_id "sem FK"
        TEXT reason
        TEXT details
        INTEGER created_at "ms"
    }
    user_blocks {
        TEXT blocker_id PK "sem FK"
        TEXT blocked_id PK "sem FK"
        INTEGER created_at "ms"
    }
    guardians {
        TEXT id PK
        TEXT user_id "sem FK"
        TEXT name
        TEXT relation
        TEXT phone
        INTEGER is_sharing_live_location "nao usado"
        TEXT distance_label "legado"
    }
    sos_alerts {
        TEXT protocol_id PK
        TEXT user_id "sem FK"
        TEXT neighborhood
        REAL latitude
        REAL longitude
        TEXT emergency_type
        TEXT trigger_source
        TEXT dispatched_unit "sempre NENHUMA"
        INTEGER estimated_arrival_minutes "sempre 0"
        TEXT status
        INTEGER guardians_alerted_count
        INTEGER created_at "ms"
    }
    refresh_tokens {
        TEXT id PK
        TEXT user_id FK
        TEXT token_hash UK "SHA-256"
        INTEGER expires_at "ms"
        INTEGER revoked "bool"
        INTEGER created_at "ms"
    }
    reels {
        TEXT id PK
        TEXT title "sem uso - remover"
    }

    users ||..o{ incidents : "publica (reporter_id)"
    incidents ||--o{ incident_media : "tem"
    users ||..o{ incident_media : "envia (uploader_id)"
    incidents ||--o{ comments : "tem"
    incidents ||--o{ incident_confirmations : "recebe"
    users ||..o{ incident_confirmations : "confirma"
    incidents ||--o{ incident_reports : "recebe"
    users ||..o{ incident_reports : "denuncia"
    users ||..o{ user_blocks : "bloqueia"
    users ||..o{ guardians : "cadastra"
    users ||..o{ sos_alerts : "aciona"
    users ||--o{ refresh_tokens : "sessoes"
```

**Só no celular** (caixa separada, sem ligação com o servidor):
- `LocalProfileStore`: displayName, birthDate, phone, cep, street, number, complement, district, city, avatar.jpg
- `SessionManager`: accessToken, refreshToken, userId, name, email, neighborhood, guestMode
- Room `incidents` (v3): campos de incidents + media, createdAtEpochMs, fromServer

**Fora do banco:** fotos e vídeos em `/data/uploads`; trilhos (ARTESP via relay), ônibus (SPTrans) e clima (Open-Meteo) consultados na hora.

---

## Quadro B: Evolução (tabelas novas em azul)

```mermaid
erDiagram
    users ||--|| profiles : "1-1"
    neighborhoods ||--o{ profiles : "mora em"
    neighborhoods ||--o{ incidents : "acontece em"
    neighborhoods ||--o{ communities : "fica em"

    users ||--o{ pages : "administra"
    pages ||--o{ page_posts : "publica"
    users ||--o{ follows : "segue"
    pages ||--o{ follows : "seguida"

    users ||--o{ connections : "pede"
    users ||--o{ connections : "recebe"
    users |o--o{ guardians : "guardiao com conta"
    guardians ||--o{ sos_deliveries : "recebe"
    sos_alerts ||--o{ sos_deliveries : "entrega"

    communities ||--o{ community_members : "tem"
    users ||--o{ community_members : "participa"
    communities |o--o{ incidents : "relato da comunidade"

    comments ||--o{ comments : "resposta (parent_id)"
    comments ||--o{ mentions : "tem"
    users ||--o{ mentions : "mencionado"

    users ||--o{ ratings : "avalia"
    users ||--o{ trust_events : "pontua"
    users ||--o{ notifications : "recebe"
    users ||--o{ push_tokens : "aparelhos"

    profiles {
        UUID user_id PK,FK
        TEXT display_name
        TEXT bio
        TEXT avatar_url
        DATE birth_date
        TEXT phone
        UUID neighborhood_id FK
    }
    neighborhoods {
        UUID id PK
        TEXT name
        TEXT city
        GEOGRAPHY geom "poligono, opcional"
    }
    pages {
        UUID id PK
        TEXT name
        TEXT type "ORGAO IMPRENSA ONG ESCOLA"
        BOOLEAN verified "so se confirmado"
        TEXT avatar_url
        UUID owner_user_id FK
    }
    page_posts {
        UUID id PK
        UUID page_id FK
        TEXT title
        TEXT body
        TEXT link_url
        TIMESTAMPTZ published_at
    }
    follows {
        UUID follower_id FK
        UUID page_id FK "ou"
        UUID followed_user_id FK "ou"
        TIMESTAMPTZ created_at
    }
    connections {
        UUID id PK
        UUID requester_id FK
        UUID addressee_id FK
        TEXT type "AMIGO FAMILIA INFORMANTE"
        TEXT status "PENDENTE ACEITO RECUSADO"
        TIMESTAMPTZ created_at
    }
    guardians {
        UUID guardian_user_id FK "novo, opcional"
    }
    sos_deliveries {
        UUID id PK
        TEXT sos_id FK
        UUID guardian_id FK
        TEXT channel "PUSH WHATSAPP"
        TEXT status
        TIMESTAMPTZ sent_at
    }
    communities {
        UUID id PK
        TEXT name
        TEXT type
        UUID neighborhood_id FK
        TEXT privacy
    }
    community_members {
        UUID community_id PK,FK
        UUID user_id PK,FK
        TEXT role "MEMBRO MODERADOR"
        TIMESTAMPTZ joined_at
    }
    comments {
        UUID parent_id FK "novo"
        UUID author_id FK "substitui author_name"
        BOOLEAN is_anonymous "novo"
    }
    mentions {
        UUID comment_id PK,FK
        UUID mentioned_user_id PK,FK
    }
    ratings {
        TEXT target_type
        UUID target_id
        UUID user_id FK
        TEXT value "CONFIRMO FALSO DESATUALIZADO"
    }
    trust_events {
        UUID id PK
        UUID user_id FK
        TEXT reason
        INTEGER delta
        UUID source_id
        TIMESTAMPTZ created_at
    }
    notifications {
        UUID id PK
        UUID user_id FK
        TEXT type
        JSONB payload
        TIMESTAMPTZ read_at
    }
    push_tokens {
        UUID user_id FK
        TEXT fcm_token UK
        TEXT device
    }
```

Também novo: `incident_media` ganha `storage_key` e `url` (arquivos no Cloudflare R2).

---

## Quadro C: Postgres (modelo alvo do núcleo + fluxo da migração)

Correções da seção 4 do briefing já aplicadas: FKs em tudo, campos legados fora, booleanos e datas com tipo próprio, `reels` e `cpf_masked` removidos.

```mermaid
erDiagram
    users ||--o{ incidents : "reporter_id (SET NULL)"
    users ||--o{ incident_media : "uploader_id (SET NULL)"
    incidents ||--o{ incident_media : "CASCADE"
    incidents ||--o{ comments : "CASCADE"
    users ||--o{ comments : "author_id (SET NULL)"
    incidents ||--o{ incident_confirmations : "CASCADE"
    users ||--o{ incident_confirmations : "CASCADE"
    incidents ||--o{ incident_reports : "CASCADE"
    users ||--o{ incident_reports : "CASCADE"
    users ||--o{ user_blocks : "CASCADE"
    users ||--o{ guardians : "CASCADE"
    users ||--o{ sos_alerts : "CASCADE"
    users ||--o{ refresh_tokens : "CASCADE"
    categories ||--o{ incidents : "category"

    users {
        UUID id PK "gen_random_uuid()"
        TEXT name
        CITEXT email UK
        TEXT password_hash
        BOOLEAN anonymous_default
        REAL geofence_radius_km
        TIMESTAMPTZ terms_accepted_at
        TIMESTAMPTZ created_at
    }
    categories {
        TEXT code PK "ROUBO_FURTO ..."
        TEXT label
        TEXT safety_recommendation "sai de incidents"
    }
    incidents {
        UUID id PK
        UUID reporter_id FK
        TEXT category FK
        TEXT title
        TEXT description
        TEXT address
        TEXT neighborhood
        GEOGRAPHY location "Point 4326 + GIST"
        BOOLEAN is_anonymous
        TEXT status "CHECK"
        BOOLEAN verified
        BOOLEAN hidden
        BOOLEAN reviewed
        TIMESTAMPTZ created_at "indice"
    }
    incident_media {
        UUID id PK
        UUID incident_id FK
        UUID uploader_id FK
        TEXT storage_key "R2"
        TEXT mime_type
        BIGINT size_bytes
        TIMESTAMPTZ created_at
    }
    comments {
        UUID id PK
        UUID incident_id FK
        UUID author_id FK
        BOOLEAN is_anonymous
        TEXT content
        TIMESTAMPTZ created_at
    }
    incident_confirmations {
        UUID incident_id PK,FK
        UUID user_id PK,FK
        TIMESTAMPTZ created_at
    }
    incident_reports {
        UUID id PK
        UUID incident_id FK "UNIQUE com reporter"
        UUID reporter_user_id FK
        TEXT reason "CHECK"
        TEXT details
        TIMESTAMPTZ created_at
    }
    user_blocks {
        UUID blocker_id PK,FK
        UUID blocked_id PK,FK
        TIMESTAMPTZ created_at
    }
    guardians {
        UUID id PK
        UUID user_id FK
        TEXT name
        TEXT relation
        TEXT phone
    }
    sos_alerts {
        TEXT protocol_id PK
        UUID user_id FK
        TEXT neighborhood
        GEOGRAPHY location "opcional"
        TEXT emergency_type
        TEXT trigger_source
        TEXT status
        INTEGER guardians_alerted_count
        TIMESTAMPTZ created_at
    }
    refresh_tokens {
        UUID id PK
        UUID user_id FK
        TEXT token_hash UK
        TIMESTAMPTZ expires_at
        BOOLEAN revoked
        TIMESTAMPTZ created_at
    }
```

Contadores (`confirmations`, `comments_count`, `shares_count`) viram `COUNT` numa view `incident_stats`.

**Excluir conta (Play Store):** `CASCADE` apaga o que é pessoal; `SET NULL` deixa relatos, mídias e comentários públicos anônimos, como a política de privacidade promete.

### Fluxo da migração

```mermaid
flowchart LR
    A[SQLite /data/rede_cidada.db] --> B[Flyway V1: esquema Postgres]
    B --> C[Script de cópia: TEXT para UUID, ms para TIMESTAMPTZ, lat/lon para GEOGRAPHY]
    D[/data/uploads/] --> E[Cloudflare R2]
    C --> F[Servidor com DATABASE_URL + HikariCP]
    E --> F
    F --> G{Health e login OK?}
    G -- sim --> H[pg_dump diário para o R2]
    G -- não --> I[Volta para o SQLite guardado por 1-2 semanas]
```
