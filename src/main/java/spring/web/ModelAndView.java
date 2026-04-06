package spring.web;

import java.util.HashMap;
import java.util.Map;

public class ModelAndView {
    private String value;

    private Map<String,String> context=new HashMap<>();

    public Map<String, String> getContext() {
        return context;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }
}
