package edu.unai.garagefinder.api;

import android.content.Context;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.Volley;

/** Volley singleton. */
public class ApiClient {
    private static ApiClient instance;
    private final RequestQueue queue;

    private ApiClient(Context ctx) {
        queue = Volley.newRequestQueue(ctx.getApplicationContext());
    }

    public static synchronized ApiClient getInstance(Context ctx) {
        if (instance == null) instance = new ApiClient(ctx);
        return instance;
    }

    public <T> void add(Request<T> req) {
        queue.add(req);
    }
}
