-- 문서(약관·FAQ)와 인덱싱 상태
CREATE TABLE document (
    id             BIGSERIAL PRIMARY KEY,
    title          VARCHAR(200)  NOT NULL,
    doc_type       VARCHAR(20)   NOT NULL,          -- TERMS / FAQ
    file_name      VARCHAR(255)  NOT NULL,
    raw_text       TEXT          NOT NULL,          -- 업로드 시 추출한 원문 텍스트
    status         VARCHAR(20)   NOT NULL,          -- DocumentStatus
    failure_reason VARCHAR(500),
    chunk_count    INT           NOT NULL DEFAULT 0,
    version        BIGINT        NOT NULL DEFAULT 0, -- 낙관적 락
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_document_status ON document (status, updated_at);

-- 검색 단위 청크. 임베딩 차원은 gyeol.ai.embedding.dimensions와 같아야 한다(모델 교체 시 재인덱싱).
CREATE TABLE document_chunk (
    id            BIGSERIAL PRIMARY KEY,
    document_id   BIGINT        NOT NULL REFERENCES document (id) ON DELETE CASCADE,
    seq           INT           NOT NULL,
    section_label VARCHAR(200),
    content       TEXT          NOT NULL,
    embedding     vector(1024)  NOT NULL,
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    UNIQUE (document_id, seq)
);
CREATE INDEX idx_chunk_embedding ON document_chunk USING hnsw (embedding vector_cosine_ops);
CREATE INDEX idx_chunk_content_trgm ON document_chunk USING gin (content gin_trgm_ops);

-- 고객 질의 로그. 질문 원문은 저장하지 않고 마스킹본만 저장한다.
CREATE TABLE query_log (
    id               BIGSERIAL PRIMARY KEY,
    trace_id         VARCHAR(64)  NOT NULL,
    question_masked  TEXT         NOT NULL,
    answer           TEXT,
    result_code      VARCHAR(30)  NOT NULL,          -- RagResultCode
    top_score        DOUBLE PRECISION,
    model            VARCHAR(100),
    total_latency_ms BIGINT       NOT NULL,
    step_latency_ms  JSONB        NOT NULL,          -- {"retrieve": 12, "generate": 830, ...}
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_query_log_created ON query_log (created_at DESC);
CREATE INDEX idx_query_log_result ON query_log (result_code, created_at DESC);

-- 답변 근거로 쓰인 청크
CREATE TABLE query_source (
    id           BIGSERIAL PRIMARY KEY,
    query_log_id BIGINT            NOT NULL REFERENCES query_log (id) ON DELETE CASCADE,
    chunk_id     BIGINT            REFERENCES document_chunk (id) ON DELETE SET NULL,
    rank_no      INT               NOT NULL,
    score        DOUBLE PRECISION  NOT NULL,
    retrievers   VARCHAR(100)      NOT NULL          -- 이 청크를 찾은 검색기 목록 (vector,keyword)
);
CREATE INDEX idx_query_source_log ON query_source (query_log_id);

-- 고객 피드백 (질의당 1건)
CREATE TABLE feedback (
    id           BIGSERIAL PRIMARY KEY,
    query_log_id BIGINT       NOT NULL UNIQUE REFERENCES query_log (id) ON DELETE CASCADE,
    rating       VARCHAR(10)  NOT NULL,              -- UP / DOWN
    comment      VARCHAR(500),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
