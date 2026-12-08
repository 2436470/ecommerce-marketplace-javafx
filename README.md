# E-Commerce Marketplace: Products Component

A **JavaFX desktop application backed by an SQLite database** for managing an online marketplace's product catalogue. Sellers can add, edit, search, archive and delete products, with categories, images, stock levels and a live dashboard.

I built this **Products component** as my part of a university group project at **Brunel University London**, where each team member built one component of a full marketplace system.

---

## Features

- **Dashboard:** live counts of active, inactive and out-of-stock products, recently updated items, and products per category
- **Full CRUD:** create, view, update and delete products through JavaFX forms
- **Catalogue search & filters:** search by name or description, and filter by category, price range and stock status
- **Categories:** many-to-many links between products and categories, with category management
- **Product images:** up to 6 JPG/PNG images per product (max 5 MB each), with a primary image and previews
- **Archive & reactivate:** take a product off sale without losing its data, and bring it back later
- **Safe deletion:** checks whether a product is linked to existing orders before it can be deleted
- **Validation:** clear error messages for missing names, invalid prices, negative stock, missing categories and unsupported images
- **Sample data:** the database is created and seeded with example products and images on first launch

## Tech stack

| Area | Tools |
|------|-------|
| Language | Java 17 |
| User interface | JavaFX 21 (FXML + CSS), BootstrapFX |
| Database | SQLite through JDBC (`sqlite-jdbc`) |
| Build | Maven |

## Architecture

The code is split into layers so that each class has one job:

```
src/main/java/com/marketplace/products/
  controller/   # JavaFX screens: dashboard, catalogue, product form, details, categories
  service/      # business rules and validation (ProductService, CategoryService)
  repository/   # all SQL lives here; it uses PreparedStatements throughout
  model/        # Product, Category, ProductImage, ProductFilter, DashboardStats
  db/           # database connection and schema setup and seeding
  config/       # where the database and images are stored
  ui/ util/     # navigation between screens, dialogs, image and currency helpers
src/main/resources/com/marketplace/products/
  view/         # FXML layouts for each screen
  css/          # app styling
  assets/       # login artwork and sample product images
```

**Database tables:** `products`, `categories`, `product_categories` (many-to-many), `product_images`, `product_order_links`

All queries use **parameterised `PreparedStatement`s** to prevent SQL injection.

---

## Getting started

**Requirements:** JDK 17 or later and Maven. Eclipse or IntelliJ work too.

**From the terminal:**

```bash
mvn javafx:run
```

**From Eclipse:**
1. File → Import → **Existing Maven Project** and select this folder
2. Wait for Maven to download the dependencies
3. Run `com.marketplace.products.Launcher`

**From IntelliJ:** open the folder as a Maven project and run `Launcher`.

**Signing in:** the login screen is a demo. Any non-empty email and password will open the workspace.

The SQLite database is created automatically on first launch at:
- Windows: `%USERPROFILE%\.marketplace-products\products.db`
- macOS/Linux: `~/.marketplace-products/products.db`

Delete that folder to reset the app to its sample data.

## Notes

- This repository contains **the Products component only**. The other parts of the group's marketplace (such as orders and users) were built by teammates and aren't included here.
- The login screen is a placeholder and does not check real accounts.
