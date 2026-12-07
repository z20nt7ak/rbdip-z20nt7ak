package com.rbdip.bookstore.order;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    @Query(value = """
            SELECT c.*
            FROM customers AS c
            JOIN split_customer_name(:fullName) AS parts
                ON c.first_name = parts.first_name
               AND c.last_name = parts.last_name
            WHERE c.address IS NOT DISTINCT FROM :address
              AND c.phone IS NOT DISTINCT FROM :phone
            """, nativeQuery = true)
    Optional<Customer> findByContact(
            @Param("fullName") String fullName, @Param("address") String address,
            @Param("phone") String phone);

    @Modifying
    @Query(value = """
        INSERT INTO customers (first_name, last_name, address, phone)
        SELECT parts.first_name, parts.last_name, :address, :phone
        FROM split_customer_name(:fullName) AS parts
        ON CONFLICT (first_name, last_name, address, phone) DO NOTHING
        """, nativeQuery = true)
    void insertIfAbsent(@Param("fullName") String fullName, @Param("address") String address,
                        @Param("phone") String phone);
}