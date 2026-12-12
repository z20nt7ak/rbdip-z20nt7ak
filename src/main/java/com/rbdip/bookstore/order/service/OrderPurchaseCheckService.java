package com.rbdip.bookstore.order.service;
import com.rbdip.bookstore.order.OrderItemRepository;
import com.rbdip.bookstore.order.OrderRepository;
import com.rbdip.bookstore.review.PurchaseCheck;
import org.springframework.stereotype.Service;

@Service
public class OrderPurchaseCheckService implements PurchaseCheck {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    public OrderPurchaseCheckService(
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
    }

    @Override
    public boolean hasPurchaseData() {
        return orderRepository.count() > 0 && orderItemRepository.count() > 0;
    }
}