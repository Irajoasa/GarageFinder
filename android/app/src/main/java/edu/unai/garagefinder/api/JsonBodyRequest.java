package edu.unai.garagefinder.api;

import com.android.volley.NetworkResponse;
import com.android.volley.ParseError;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.toolbox.HttpHeaderParser;

import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

/**
 * Volley request with a JSON body that can use any HTTP method (GET/POST/PUT/DELETE).
 * Returns the parsed JSONObject.
 */
public class JsonBodyRequest extends Request<JSONObject> {
    private final Response.Listener<JSONObject> listener;
    private final JSONObject body;

    public JsonBodyRequest(int method, String url, JSONObject body,
                           Response.Listener<JSONObject> listener,
                           Response.ErrorListener errorListener) {
        super(method, url, errorListener);
        this.listener = listener;
        this.body = body;
    }

    @Override
    public String getBodyContentType() {
        return "application/json; charset=utf-8";
    }

    @Override
    public byte[] getBody() {
        if (body == null) return null;
        return body.toString().getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void deliverResponse(JSONObject response) {
        listener.onResponse(response);
    }

    @Override
    protected Response<JSONObject> parseNetworkResponse(NetworkResponse response) {
        try {
            String json = new String(response.data,
                    HttpHeaderParser.parseCharset(response.headers, "utf-8"));
            JSONObject obj = json.isEmpty() ? new JSONObject() : new JSONObject(json);
            return Response.success(obj, HttpHeaderParser.parseCacheHeaders(response));
        } catch (UnsupportedEncodingException | org.json.JSONException e) {
            return Response.error(new ParseError(e));
        }
    }
}
