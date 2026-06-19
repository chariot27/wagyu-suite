package com.wagyu.core.storage;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * MongoDB-backed storage manager for Wagyu Suite.
 * Strings are stored with numeric reference IDs for efficient
 * Burp-style indexing of request/response data.
 */
@Component
public class DatabaseManager {
    private static final Logger logger = LoggerFactory.getLogger(DatabaseManager.class);
    private static final String MONGO_URI = "mongodb://admin:adminpassword@localhost:27017";
    private static final String DB_NAME = "wagyu";

    private MongoClient mongoClient;
    private MongoDatabase database;
    private final ObjectMapper objectMapper;

    // String table — maps numeric IDs to raw string data (headers, bodies, URIs)
    private MongoCollection<Document> stringTable;
    private MongoCollection<Document> transactions;
    private MongoCollection<Document> repeaterRequests;
    private MongoCollection<Document> intruderAttacks;
    private MongoCollection<Document> intruderResults;
    private MongoCollection<Document> projects;

    private long nextStringId = 1;

    public DatabaseManager() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    @PostConstruct
    public void initialize() {
        try {
            mongoClient = MongoClients.create(MONGO_URI);
            database = mongoClient.getDatabase(DB_NAME);

            // Collections
            stringTable = database.getCollection("string_table");
            transactions = database.getCollection("proxy_transactions");
            repeaterRequests = database.getCollection("repeater_requests");
            intruderAttacks = database.getCollection("intruder_attacks");
            intruderResults = database.getCollection("intruder_results");
            projects = database.getCollection("projects");

            // Initialize string ID counter from existing data
            Document maxDoc = stringTable.find()
                    .sort(new Document("_id", -1))
                    .first();
            if (maxDoc != null) {
                nextStringId = maxDoc.getLong("_id") + 1;
            }

            // Create indexes for fast lookup
            stringTable.createIndex(new Document("hash", 1));
            transactions.createIndex(new Document("timestamp", -1));
            transactions.createIndex(new Document("request_method_ref", 1));
            transactions.createIndex(new Document("request_host_ref", 1));

            logger.info("MongoDB connection established (database: {})", DB_NAME);
        } catch (Exception e) {
            logger.error("Failed to connect to MongoDB: {}", e.getMessage());
            logger.info("Tip: ensure MongoDB is running on localhost:27017");
        }
    }

    /**
     * Stores a string in the string table and returns its numeric reference ID.
     * If the string already exists (by hash), returns the existing ID.
     * This is similar to how Burp Suite stores request/response data efficiently.
     */
    public synchronized long storeString(String value) {
        if (value == null) return -1;

        int hash = value.hashCode();

        // Check if string already exists by hash
        Document existing = stringTable.find(new Document("hash", hash)).first();
        if (existing != null && value.equals(existing.getString("value"))) {
            return existing.getLong("_id");
        }

        // Store new string
        long id = nextStringId++;
        Document doc = new Document("_id", id)
                .append("hash", hash)
                .append("value", value);
        stringTable.insertOne(doc);
        return id;
    }

    /**
     * Retrieves a string by its numeric reference ID.
     */
    public String getString(long id) {
        if (id < 0) return null;
        Document doc = stringTable.find(new Document("_id", id)).first();
        return doc != null ? doc.getString("value") : null;
    }

    /**
     * Stores a proxy transaction with string references instead of inline data.
     */
    public void storeTransaction(String txId, String method, String uri, String headers,
                                  byte[] requestBody, int responseStatus, String responseHeaders,
                                  byte[] responseBody, long responseTimeMs, boolean intercepted,
                                  boolean modified) {
        if (transactions == null) return;

        long methodRef = storeString(method);
        long uriRef = storeString(uri);
        long headersRef = storeString(headers);
        long respHeadersRef = storeString(responseHeaders);

        Document doc = new Document("_id", txId)
                .append("request_method_ref", methodRef)
                .append("request_uri_ref", uriRef)
                .append("request_headers_ref", headersRef)
                .append("request_body", requestBody)
                .append("response_status", responseStatus)
                .append("response_headers_ref", respHeadersRef)
                .append("response_body", responseBody)
                .append("response_time_ms", responseTimeMs)
                .append("intercepted", intercepted)
                .append("modified", modified)
                .append("timestamp", System.currentTimeMillis());

        transactions.insertOne(doc);
    }

    public MongoCollection<Document> getTransactions() { return transactions; }
    public MongoCollection<Document> getRepeaterRequests() { return repeaterRequests; }
    public MongoCollection<Document> getIntruderAttacks() { return intruderAttacks; }
    public MongoCollection<Document> getIntruderResults() { return intruderResults; }
    public MongoCollection<Document> getProjects() { return projects; }
    public MongoCollection<Document> getStringTable() { return stringTable; }
    public MongoDatabase getDatabase() { return database; }

    public boolean isConnected() {
        return mongoClient != null && database != null;
    }

    @PreDestroy
    public void close() {
        if (mongoClient != null) {
            mongoClient.close();
            logger.info("MongoDB connection closed");
        }
    }
}
