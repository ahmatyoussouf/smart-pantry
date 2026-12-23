package model;

/**
 * One ingredient recognised from free text (or a simulated image).
 * Fields are editable so the user can CORRECT the result before adding it to the pantry.
 */
public class RecognitionResult {

    public enum Status { MATCHED, FUZZY, NOT_RECOGNIZED }

    private final String sourceText;
    private String name;
    private double quantity;
    private String unit;
    private String category;
    private double confidence;     // 0.0 - 1.0
    private Status status;

    public RecognitionResult(String sourceText, String name, double quantity, String unit,
                             String category, double confidence, Status status) {
        this.sourceText = sourceText;
        this.name = name;
        this.quantity = quantity;
        this.unit = unit;
        this.category = category;
        this.confidence = confidence;
        this.status = status;
    }

    public String getSourceText() { return sourceText; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public double getQuantity() { return quantity; }
    public void setQuantity(double quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be greater than zero.");
        this.quantity = quantity;
    }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public double getConfidence() { return confidence; }
    public Status getStatus() { return status; }

    /** Called when the user fixes a result by hand: it becomes a confirmed match. */
    public void markCorrectedByUser() {
        this.status = Status.MATCHED;
        this.confidence = 1.0;
    }

    public boolean isRecognized() { return status != Status.NOT_RECOGNIZED; }

    @Override
    public String toString() {
        return Ingredient.formatQuantity(quantity) + " " + unit + " " + name + " (" + category + ")";
    }
}
