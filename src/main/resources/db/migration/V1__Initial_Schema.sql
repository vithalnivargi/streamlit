-- V1__Initial_Schema.sql

-- Create suppliers table
CREATE TABLE suppliers (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(500) NOT NULL,
    original_name VARCHAR(500),
    supplier_master VARCHAR(500),
    batch_id VARCHAR(100),
    processing_status VARCHAR(50) DEFAULT 'PENDING',
    source_file VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    version BIGINT DEFAULT 0
);

CREATE INDEX idx_supplier_name ON suppliers(name);
CREATE INDEX idx_supplier_master ON suppliers(supplier_master);
CREATE INDEX idx_batch_id ON suppliers(batch_id);

-- Create enrichment_data table
CREATE TABLE enrichment_data (
    id BIGSERIAL PRIMARY KEY,
    supplier_id BIGINT NOT NULL,
    website_url VARCHAR(1000),
    search_titles TEXT,
    search_snippets TEXT,
    search_urls TEXT,
    company_type VARCHAR(500),
    brief_description TEXT,
    offerings TEXT,
    google_search_query VARCHAR(500),
    response_time_ms BIGINT,
    enrichment_source VARCHAR(50) DEFAULT 'GOOGLE_SEARCH',
    confidence_score DOUBLE PRECISION,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (supplier_id) REFERENCES suppliers(id) ON DELETE CASCADE
);

CREATE INDEX idx_enrichment_supplier ON enrichment_data(supplier_id);

-- Create classifications table
CREATE TABLE classifications (
    id BIGSERIAL PRIMARY KEY,
    supplier_id BIGINT NOT NULL,
    category VARCHAR(200),
    subcategory VARCHAR(200),
    class1 VARCHAR(200),
    class2 VARCHAR(200),
    supplier_classification VARCHAR(500),
    brief_description TEXT,
    full_ai_response TEXT,
    confidence_score DOUBLE PRECISION,
    model_used VARCHAR(50),
    tokens_used INTEGER,
    processing_time_ms BIGINT,
    is_primary BOOLEAN DEFAULT TRUE,
    classification_source VARCHAR(50) DEFAULT 'AI',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (supplier_id) REFERENCES suppliers(id) ON DELETE CASCADE
);

CREATE INDEX idx_classification_supplier ON classifications(supplier_id);
CREATE INDEX idx_classification_category ON classifications(category);
CREATE INDEX idx_classification_subcategory ON classifications(subcategory);

-- Create reference_suppliers table
CREATE TABLE reference_suppliers (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(500) NOT NULL UNIQUE,
    supplier_master VARCHAR(500),
    category VARCHAR(200),
    subcategory VARCHAR(200),
    level1 VARCHAR(200),
    level2 VARCHAR(200),
    offerings TEXT,
    description TEXT,
    website_url VARCHAR(1000),
    is_verified BOOLEAN DEFAULT FALSE,
    profile_data TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_ref_supplier_name ON reference_suppliers(name);
CREATE INDEX idx_ref_supplier_master ON reference_suppliers(supplier_master);
CREATE INDEX idx_ref_category ON reference_suppliers(category);

-- Create match_results table
CREATE TABLE match_results (
    id BIGSERIAL PRIMARY KEY,
    supplier_id BIGINT NOT NULL,
    reference_supplier_id BIGINT,
    match_confidence DOUBLE PRECISION,
    match_type VARCHAR(50),
    similarity_score DOUBLE PRECISION,
    fuzzy_ratio INTEGER,
    tfidf_score DOUBLE PRECISION,
    is_exact_match BOOLEAN DEFAULT FALSE,
    matching_algorithm VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (supplier_id) REFERENCES suppliers(id) ON DELETE CASCADE,
    FOREIGN KEY (reference_supplier_id) REFERENCES reference_suppliers(id) ON DELETE SET NULL
);

CREATE INDEX idx_match_supplier ON match_results(supplier_id);
CREATE INDEX idx_match_confidence ON match_results(match_confidence);
CREATE INDEX idx_reference_supplier ON match_results(reference_supplier_id);

-- Create taxonomy table
CREATE TABLE taxonomy (
    id BIGSERIAL PRIMARY KEY,
    category VARCHAR(200) NOT NULL,
    subcategory VARCHAR(200) NOT NULL,
    description TEXT,
    keywords TEXT,
    is_active BOOLEAN DEFAULT TRUE,
    parent_id BIGINT,
    sort_order INTEGER DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(category, subcategory)
);

CREATE INDEX idx_taxonomy_category ON taxonomy(category);

-- Create processing_batches table
CREATE TABLE processing_batches (
    id BIGSERIAL PRIMARY KEY,
    batch_id VARCHAR(100) NOT NULL UNIQUE,
    file_name VARCHAR(500),
    total_records INTEGER,
    processed_records INTEGER DEFAULT 0,
    successful_records INTEGER DEFAULT 0,
    failed_records INTEGER DEFAULT 0,
    status VARCHAR(50) DEFAULT 'PENDING',
    processing_mode VARCHAR(50),
    step1_completed BOOLEAN DEFAULT FALSE,
    step2_completed BOOLEAN DEFAULT FALSE,
    step3_completed BOOLEAN DEFAULT FALSE,
    step4_completed BOOLEAN DEFAULT FALSE,
    total_tokens_gpt4 BIGINT DEFAULT 0,
    total_tokens_gpt35 BIGINT DEFAULT 0,
    estimated_cost DOUBLE PRECISION DEFAULT 0.0,
    error_message TEXT,
    started_at TIMESTAMP,
    completed_at TIMESTAMP,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_batch_status ON processing_batches(status);

-- Create blocked_domains table
CREATE TABLE blocked_domains (
    id BIGSERIAL PRIMARY KEY,
    domain VARCHAR(255) NOT NULL UNIQUE,
    reason VARCHAR(500),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create api_usage_logs table for tracking API usage
CREATE TABLE api_usage_logs (
    id BIGSERIAL PRIMARY KEY,
    batch_id VARCHAR(100),
    api_type VARCHAR(50),
    model VARCHAR(50),
    tokens_used INTEGER,
    cost DOUBLE PRECISION,
    request_time_ms BIGINT,
    success BOOLEAN,
    error_message TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_api_usage_batch ON api_usage_logs(batch_id);
CREATE INDEX idx_api_usage_type ON api_usage_logs(api_type);

-- Function to update updated_at timestamp
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

-- Create triggers for updated_at columns
CREATE TRIGGER update_suppliers_updated_at BEFORE UPDATE ON suppliers
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_reference_suppliers_updated_at BEFORE UPDATE ON reference_suppliers
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_processing_batches_updated_at BEFORE UPDATE ON processing_batches
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
