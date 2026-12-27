package com.example.demo.service;

import com.example.demo.exception.ApiException;
import com.example.demo.entity.AppUser;
import com.example.demo.dto.OrderDtos.CartCurrencyTotal;
import com.example.demo.dto.OrderDtos.CartItemResponse;
import com.example.demo.dto.OrderDtos.CartResponse;
import com.example.demo.entity.Cart;
import com.example.demo.entity.CartItem;
import com.example.demo.repo.CartItemRepository;
import com.example.demo.repo.CartRepository;
import com.example.demo.entity.Product;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final UserService userService;
    private final ProductService productService;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            UserService userService,
            ProductService productService) {

        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.userService = userService;
        this.productService = productService;

    }

    @Transactional
    public CartResponse getCart(String customerEmail) {
        return toResponse(getOrCreateLockedCart(customerEmail));
    }

    @Transactional
    public CartResponse addItem(String customerEmail, Long productId, int quantity) {
        if (quantity <= 0) {
            throw ApiException.insufficientStock();
        }
        Cart cart = getOrCreateLockedCart(customerEmail);
        Product product = productService.requirePurchasableProduct(productId);

        CartItem item = cartItemRepository.findByCart_IdAndProduct_Id(cart.getId(), productId)
                .orElse(null);
        long newQuantity = quantity;
        if (item != null) {
            newQuantity += item.getQuantity();
        }
        if (newQuantity > product.getStockQuantity()) {
            throw ApiException.insufficientStock();
        }

        if (item == null) {
            item = new CartItem();
            item.setCart(cart);
            item.setProduct(product);
        }
        item.setQuantity((int) newQuantity);
        cartItemRepository.save(item);
        return toResponse(cart);
    }

    @Transactional
    public CartResponse updateItemQuantity(String customerEmail, Long itemId, int quantity) {
        if (quantity <= 0) {
            throw ApiException.insufficientStock();
        }
        Cart cart = getOrCreateLockedCart(customerEmail);
        CartItem item = cartItemRepository.findByIdAndCart_Customer_Email(itemId, customerEmail)
                .filter(cartItem -> cartItem.getCart().getId().equals(cart.getId()))
                .orElseThrow(() -> ApiException.notFound("Cart item"));
        Product product = productService.requirePurchasableProduct(item.getProduct().getId());

        if (quantity > product.getStockQuantity()) {
            throw ApiException.insufficientStock();
        }
        item.setQuantity(quantity);
        cartItemRepository.save(item);
        return toResponse(cart);
    }

    @Transactional
    public void removeItem(String customerEmail, Long itemId) {
        Cart cart = getOrCreateLockedCart(customerEmail);
        CartItem item = cartItemRepository.findByIdAndCart_Customer_Email(itemId, customerEmail)
                .filter(cartItem -> cartItem.getCart().getId().equals(cart.getId()))
                .orElseThrow(() -> ApiException.notFound("Cart item"));
        cartItemRepository.delete(item);
    }

    @Transactional
    public Cart lockCartForCheckout(String customerEmail) {
        return cartRepository.findByCustomerEmailForUpdate(customerEmail)
                .orElseThrow(() -> ApiException.conflict("Cart is empty"));
    }

    @Transactional(readOnly = true)
    public List<CartItem> getCartItems(Long cartId) {
        return cartItemRepository.findAllByCart_IdOrderByCreatedAtAscIdAsc(cartId);
    }

    @Transactional
    public void clearCartItems(List<CartItem> cartItems) {
        cartItemRepository.deleteAll(cartItems);
    }

    private Cart getOrCreateLockedCart(String customerEmail) {
        return cartRepository.findByCustomerEmailForUpdate(customerEmail)
                .orElseGet(() -> {
                    AppUser customer = userService.requireByEmail(customerEmail, "Customer");
                    Cart cart = new Cart();
                    cart.setCustomer(customer);
                    return cartRepository.saveAndFlush(cart);
                });
    }

    private CartResponse toResponse(Cart cart) {
        List<CartItem> cartItems = cartItemRepository.findAllByCart_IdOrderByCreatedAtAscIdAsc(cart.getId());
        List<CartItemResponse> items = new ArrayList<>();
        Map<String, BigDecimal> subtotals = new TreeMap<>();
        boolean allItemsAvailable = true;

        for (CartItem item : cartItems) {
            Product product = item.getProduct();
            int availableQuantity = product.getStockQuantity();

            boolean available = productService.isPurchasable(product) && availableQuantity >= item.getQuantity();
            BigDecimal lineSubtotal = product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            subtotals.merge(product.getCurrency(), lineSubtotal, BigDecimal::add);
            items.add(new CartItemResponse(
                    item.getId(),
                    product.getId(),
                    product.getName(),
                    product.getSku(),
                    product.getSeller().getId(),
                    product.getSeller().getBusinessName(),
                    item.getQuantity(),
                    product.getPrice(),
                    product.getCurrency(),
                    lineSubtotal,
                    availableQuantity,
                    available));
            allItemsAvailable &= available;
        }

        List<CartCurrencyTotal> totals = subtotals.entrySet().stream()
                .map(entry -> new CartCurrencyTotal(entry.getKey(), entry.getValue(), entry.getValue()))
                .toList();
        return new CartResponse(cart.getId(), items, totals, allItemsAvailable);
    }
}
