package com.smartbuildpc.backend.modules.payment.repository;

import com.smartbuildpc.backend.modules.payment.entity.PaymentTransaction;
import com.smartbuildpc.backend.modules.payment.entity.PaymentTransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    Optional<PaymentTransaction> findByTransactionRef(String transactionRef);

    @Modifying
    @Query("UPDATE PaymentTransaction pt SET pt.status = :newStatus WHERE pt.orderId = :orderId AND pt.status = :oldStatus")
    int updateStatusByOrderIdAndStatus(
            @Param("orderId") Long orderId,
            @Param("oldStatus") PaymentTransactionStatus oldStatus,
            @Param("newStatus") PaymentTransactionStatus newStatus
    );
}
