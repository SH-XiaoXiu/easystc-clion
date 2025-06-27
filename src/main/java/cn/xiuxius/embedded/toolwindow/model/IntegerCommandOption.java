package cn.xiuxius.embedded.toolwindow.model;

import lombok.experimental.Accessors;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

@Accessors(chain = true)
public class IntegerCommandOption extends AbstractCommandOption<Integer> {

    private Function<String, Boolean> validator;

    public IntegerCommandOption(String cmdFlag, int defaultValue) {
        super(cmdFlag, String.valueOf(defaultValue), false);
    }
    @Override
    public AbstractCommandOption<Integer> options(Supplier<List<Integer>> provider) {
        super.setOptions(provider.get().stream().map(String::valueOf).toList());
        return this;
    }

    public IntegerCommandOption validator(Function<String, Boolean> validator) {
        this.validator = validator;
        return this;
    }

    @Override
    public boolean isValid() {
        if (validator != null) {
            return validator.apply(getCmdValue());
        }
        return super.getOptions().contains(getCmdValue());
    }

    @Override
    public boolean isValidValue(String value) {
        if (validator != null) {
            return validator.apply(value);
        }
        return getOptions().contains(value);
    }

}
