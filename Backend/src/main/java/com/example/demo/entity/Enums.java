package com.example.demo.entity;

public final class Enums {

    private Enums() {
    }

    public enum Role { ADMIN, SELLER, CUSTOMER }
    public enum SellerStatus { PENDING, APPROVED, REJECTED, SUSPENDED }
    public enum ProductStatus { DRAFT, ACTIVE, INACTIVE, REJECTED }
    public enum OrderType { CHECKOUT, SELLER_SUBORDER }
    public enum OrderStatus {
        PLACED, CONFIRMED, PROCESSING, SHIPPED, DELIVERED, CANCELLED, PARTIALLY_CANCELLED
    }
    public enum PaymentMethod { COD }
    public enum PaymentStatus { PENDING, PAID, CANCELLED }
    public enum CommissionStatus { EARNED }
    public enum SellerEarningStatus { AVAILABLE }
}
