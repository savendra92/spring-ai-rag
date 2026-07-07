-- Initialize the RAG database schema.
-- This runs on first container start (docker-entrypoint-initdb.d).

-- Enable pgvector extension
CREATE EXTENSION IF NOT EXISTS vector;

-- Create the vector_store table (if Spring AI doesn't auto-create it)
-- Spring AI 2.0 typically creates this automatically when
-- spring.ai.vectorstore.pgvector.initialize-schema=true
CREATE TABLE IF NOT EXISTS vector_store (
                                            id UUID PRIMARY KEY,
                                            content TEXT,
                                            metadata JSONB,
                                            embedding vector(1536)
    );

-- Create HNSW index for fast similarity search
-- This is critical for production performance on large datasets
CREATE INDEX IF NOT EXISTS idx_vector_store_embedding
    ON vector_store
    USING HNSW (embedding vector_cosine_ops)
    WITH (m = 16, ef_construction = 200);

-- Document registry table
CREATE TABLE IF NOT EXISTS document_registry (
                                                 id UUID PRIMARY KEY,
                                                 filename VARCHAR(500) NOT NULL,
    content_hash VARCHAR(64) NOT NULL,
    file_type VARCHAR(10) NOT NULL,
    chunk_count INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    error_message TEXT,
    file_size BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE(content_hash)
    );

-- Indexes
CREATE INDEX IF NOT EXISTS idx_registry_status ON document_registry(status);
CREATE INDEX IF NOT EXISTS idx_registry_hash ON document_registry(content_hash);
CREATE INDEX IF NOT EXISTS idx_registry_created ON document_registry(created_at DESC);