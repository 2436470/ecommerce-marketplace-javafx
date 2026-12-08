package com.marketplace.products.service;

import com.marketplace.products.model.*;
import com.marketplace.products.repository.ProductRepository;

import java.io.File;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ProductService {
    private final ProductRepository repository = new ProductRepository();

    public DashboardStats getDashboardStats() {
        return repository.getDashboardStats();
    }

    public List<Product> getRecentProducts() {
        return repository.findRecentProducts(6, false);
    }

    public List<Product> getInactiveProducts() {
        ProductFilter filter = new ProductFilter();
        filter.setIncludeInactive(true);
        filter.setStatus("Inactive");
        return repository.search(filter);
    }

    public List<Product> search(ProductFilter filter) {
        return repository.search(filter);
    }

    public Product findById(int id) {
        return repository.findById(id);
    }

    public Product save(Product product, Product originalForComparison) {
        validate(product);
        if (originalForComparison != null && originalForComparison.sameContent(product)) {
            throw new IllegalArgumentException("No changes were detected.");
        }
        return repository.save(product);
    }

    public void archive(Product product) {
        repository.archive(product.getId());
    }

    public void reactivate(Product product) {
        repository.reactivate(product.getId());
    }

    public void delete(Product product) {
        if (repository.hasLinkedOrders(product.getId())) {
            throw new IllegalStateException("This product is linked to existing orders and cannot be permanently deleted. Archive it instead.");
        }
        repository.delete(product.getId());
    }

    public boolean hasLinkedOrders(Product product) {
        return repository.hasLinkedOrders(product.getId());
    }

    public java.util.Map<String, Integer> countProductsPerCategory() {
        return repository.countProductsPerPrimaryCategory();
    }

    public void validate(Product product) {
        List<String> errors = new ArrayList<>();
        if (product.getName() == null || product.getName().trim().isEmpty()) {
            errors.add("Product name is required.");
        }
        if (product.getPrice() == null) {
            errors.add("Price is required.");
        } else if (product.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            errors.add("Price must be a positive number.");
        }
        if (product.getStockQuantity() < 0) {
            errors.add("Stock quantity must be a non-negative integer.");
        }
        if (product.getCategories() == null || product.getCategories().isEmpty()) {
            errors.add("Choose at least one category.");
        }
        if (product.getImages() != null) {
            if (product.getImages().size() > 6) {
                errors.add("A maximum of 6 images is allowed per product.");
            }
            for (ProductImage image : product.getImages()) {
                if (image.getImagePath() == null) continue;
                String lower = image.getImagePath().toLowerCase();
                if (!(lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg"))) {
                    errors.add("Only JPG and PNG images are supported.");
                    break;
                }
                File file = new File(image.getImagePath());
                if (file.exists() && file.length() > 5 * 1024 * 1024) {
                    errors.add("Image files larger than 5 MB are not allowed.");
                    break;
                }
            }
        }
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("\n", errors));
        }
    }
}
