package com.marketplace.products.model;

public class ProductImage {
    private int id;
    private int productId;
    private String imagePath;
    private boolean primaryImage;

    public ProductImage() { }

    public ProductImage(int id, int productId, String imagePath, boolean primaryImage) {
        this.id = id;
        this.productId = productId;
        this.imagePath = imagePath;
        this.primaryImage = primaryImage;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }
    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }
    public boolean isPrimaryImage() { return primaryImage; }
    public void setPrimaryImage(boolean primaryImage) { this.primaryImage = primaryImage; }
}
