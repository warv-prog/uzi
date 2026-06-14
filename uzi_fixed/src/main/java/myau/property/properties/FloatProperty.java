// not rat bro XD
package myau.property.properties;

import com.google.gson.JsonObject;
import myau.property.Property;

import java.util.Locale;
import java.util.function.BooleanSupplier;

public class FloatProperty extends Property<Float> {
    private final Float minimum;
    private final Float maximum;

    public FloatProperty(String name, Float value, Float minimum, Float maximum) {
        this(name, value, minimum, maximum, null);
    }

    public FloatProperty(String string, Float value, Float minimum, Float maximum, BooleanSupplier check) {
        super(string, value, floatV -> floatV >= 0 && floatV <= Float.MAX_VALUE, check);
        this.minimum = minimum;
        this.maximum = maximum;
    }

    @Override
    public String getValuePrompt() {
        return String.format(Locale.US, "%.2f-%.2f", this.minimum, this.maximum);
    }

    @Override
    public String formatValue() {
        return String.format(Locale.US, "&6%.2f", this.getValue());
    }

    @Override
    public boolean parseString(String string) {
        // Normalize locale-specific decimal separator (comma → dot)
        return this.setValue(Float.parseFloat(string.replace(',', '.')));
    }

    @Override
    public boolean read(JsonObject jsonObject) {
        return this.setValue(jsonObject.get(this.getName()).getAsNumber().floatValue());
    }

    @Override
    public void write(JsonObject jsonObject) {
        jsonObject.addProperty(this.getName(), this.getValue());
    }

    public Float getMinimum() {
        return minimum;
    }

    public Float getMaximum() {
        return maximum;
    }
}
