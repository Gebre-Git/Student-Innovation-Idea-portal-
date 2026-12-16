package model;

public class Category {
    private final int categoryId;
    private final String categoryName;

    public Category(String categoryName) {
        this(0, categoryName);
    }

    public Category(int categoryId, String categoryName) {
        this.categoryId = categoryId;
        this.categoryName = categoryName;
    }

    public boolean isValid() {
        return categoryId >= 0
                && categoryName != null
                && !categoryName.trim().isEmpty()
                && categoryName.length() <= 50;
    }

    public int getCategoryId() { return categoryId; }
    public String getCategoryName() { return categoryName; }
}
