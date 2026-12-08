package com.marketplace.products.model;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Product {
    private int id;
    private String name;
    private String description;
    private BigDecimal price;
    private int stockQuantity;
    private boolean active = true;
    private List<Category> categories = new ArrayList<>();
    private List<ProductImage> images = new ArrayList<>();

    public Product() { }

    public Product(int id, String name, String description, BigDecimal price, int stockQuantity, boolean active) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.price = price;
        this.stockQuantity = stockQuantity;
        this.active = active;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public int getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(int stockQuantity) { this.stockQuantity = stockQuantity; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public List<Category> getCategories() { return categories; }
    public void setCategories(List<Category> categories) { this.categories = categories; }
    public List<ProductImage> getImages() { return images; }
    public void setImages(List<ProductImage> images) { this.images = images; }

    public AvailabilityStatus getAvailabilityStatus() {
        if (!active) return AvailabilityStatus.INACTIVE;
        if (stockQuantity < 0) return AvailabilityStatus.UNAVAILABLE;
        if (stockQuantity == 0) return AvailabilityStatus.OUT_OF_STOCK;
        return AvailabilityStatus.IN_STOCK;
    }

    public String getPrimaryCategoryName() {
        return categories.isEmpty() ? "Unassigned" : categories.get(0).getName();
    }

    public String getCategoryDisplay() {
        if (categories.isEmpty()) return "Unassigned";
        return String.join(", ", categories.stream().map(Category::getName).toList());
    }

    public String getPrimaryImagePath() {
        return images.stream()
                .filter(ProductImage::isPrimaryImage)
                .findFirst()
                .map(ProductImage::getImagePath)
                .orElse(images.isEmpty() ? null : images.get(0).getImagePath());
    }

    public Product copy() {
        Product p = new Product(id, name, description, price, stockQuantity, active);
        List<Category> copiedCategories = new ArrayList<>();
        for (Category category : categories) {
            copiedCategories.add(new Category(category.getId(), category.getName(), category.getProductCount()));
        }
        List<ProductImage> copiedImages = new ArrayList<>();
        for (ProductImage image : images) {
            copiedImages.add(new ProductImage(image.getId(), image.getProductId(), image.getImagePath(), image.isPrimaryImage()));
        }
        p.setCategories(copiedCategories);
        p.setImages(copiedImages);
        return p;
    }

    public boolean sameContent(Product other) {
        if (other == null) return false;
        return Objects.equals(name, other.name)
                && Objects.equals(description, other.description)
                && Objects.equals(price, other.price)
                && stockQuantity == other.stockQuantity
                && active == other.active
                && normalizedCategoryKeys().equals(other.normalizedCategoryKeys())
                && normalizedImageKeys().equals(other.normalizedImageKeys());
    }

    private List<String> normalizedCategoryKeys() {
        return categories.stream()
                .map(c -> c.getId() + ":" + c.getName())
                .sorted()
                .toList();
    }

    private List<String> normalizedImageKeys() {
        return images.stream()
                .map(i -> (i.getImagePath() == null ? "" : i.getImagePath()) + "|" + i.isPrimaryImage())
                .sorted()
                .toList();
    }
}
