package com.example.analytics_api;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

@Service
public class CustomerService {

    @Cacheable("customerCount")
    public int getCustomerCount() {

        System.out.println("QUERYING POSTGRESQL...");

        try {

            Connection conn = DriverManager.getConnection(
                    "jdbc:postgresql://localhost:5432/analyzer_db",
                    "postgres",
                    "@Postgresql123");

            Statement stmt = conn.createStatement();

            ResultSet rs = stmt.executeQuery(
                    "SELECT COUNT(*) FROM customers");

            rs.next();

            int count = rs.getInt(1);

            conn.close();

            return count;

        } catch (Exception e) {

            throw new RuntimeException(e);
        }
    }

    @CacheEvict(value = "customerCount", allEntries = true)
    public void clearCustomerCache() {

        System.out.println("CACHE CLEARED");
    }
}