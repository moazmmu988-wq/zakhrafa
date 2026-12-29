package com.moaz.zakhrafa;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** شكل واحد من أشكال الزخرفة اللي بيرجعها بايثون. */
public final class StyleResult {

    public final String id;
    public final String label;
    public final String cat;
    public final String text;

    public StyleResult(String id, String label, String cat, String text) {
        this.id = id;
        this.label = label;
        this.cat = cat;
        this.text = text;
    }

    public static List<StyleResult> parse(String json) {
        List<StyleResult> out = new ArrayList<>();
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.getJSONObject(i);
                out.add(new StyleResult(
                        o.optString("id"),
                        o.optString("label"),
                        o.optString("cat"),
                        o.optString("text")));
            }
        } catch (JSONException e) {
            throw new IllegalStateException("bad python output", e);
        }
        return out;
    }
}
