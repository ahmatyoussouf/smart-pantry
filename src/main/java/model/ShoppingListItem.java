package model;

/** One item on the shopping list. */
public class ShoppingListItem {

    private String name;
    private double quantity;
    private String unit;
    private String category;
    private boolean purchased;
    private String note;      // which recipe(s) need it

    public ShoppingListItem(String name, double quantity, String unit, String category, String note) {
        setName(name);
        setQuantity(quantity);
        this.unit = UnitConverter.normalize(unit);
        this.category = (category == null || category.trim().isEmpty()) ? "Staple" : category;
        this.note = note == null ? "" : note;
        this.purchased = false;
    }

    /** Two items can be combined when they are the same ingredient with convertible units. */
    public boolean canCombineWith(ShoppingListItem other) {
        return other != null && purchased == other.purchased
                && NameUtil.normalize(name).equals(NameUtil.normalize(other.name))
                && UnitConverter.areCompatible(unit, other.unit);
    }

    /** Adds the other item's quantity to this one (e.g. 200 g + 0.5 kg = 700 g). */
    public void combineWith(ShoppingListItem other) {
        if (!canCombineWith(other)) throw new IllegalArgumentException("Items cannot be combined");
        quantity += UnitConverter.convert(other.quantity, other.unit, unit);
        if (!other.note.trim().isEmpty() && !note.contains(other.note)) {
            note = note.trim().isEmpty() ? other.note : note + ", " + other.note;
        }
    }

    public String getName() { return name; }
    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) throw new IllegalArgumentException("Item name cannot be empty.");
        this.name = name.trim().toLowerCase();
    }
    public double getQuantity() { return quantity; }
    public void setQuantity(double quantity) {
        if (quantity <= 0 || Double.isNaN(quantity)) throw new IllegalArgumentException("Quantity must be greater than zero.");
        this.quantity = quantity;
    }
    public String getUnit() { return unit; }
    public String getCategory() { return category; }
    public boolean isPurchased() { return purchased; }
    public void setPurchased(boolean purchased) { this.purchased = purchased; }
    public String getNote() { return note; }

    public String getDisplayQuantity() { return UnitConverter.pretty(quantity, unit); }

    @Override
    public String toString() { return getDisplayQuantity() + " " + name + (purchased ? " (bought)" : ""); }
}
