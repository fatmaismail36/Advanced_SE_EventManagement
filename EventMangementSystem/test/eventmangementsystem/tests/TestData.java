package eventmangementsystem.tests;

import eventmangementsystem.util.KeyValuePair;
import java.util.ArrayList;

final class TestData {
    private TestData() {}
    static ArrayList<KeyValuePair<String,String>> pairs(String... values) {
        ArrayList<KeyValuePair<String,String>> result = new ArrayList<>();
        for (int i = 0; i < values.length; i += 2) {
            result.add(new KeyValuePair<>(values[i], values[i+1]));
        }
        return result;
    }
    static String value(ArrayList<KeyValuePair<String,String>> row, String key) {
        for (KeyValuePair<String,String> pair : row) {
            if (key.equals(pair.getKey())) return pair.getValue();
        }
        return null;
    }
}
