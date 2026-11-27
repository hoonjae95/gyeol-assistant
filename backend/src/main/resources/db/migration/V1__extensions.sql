-- 벡터 검색(pgvector)과 한국어 부분 일치 키워드 검색(pg_trgm)에 필요한 확장
CREATE EXTENSION IF NOT EXISTS vector;
CREATE EXTENSION IF NOT EXISTS pg_trgm;
