package com.snowwhite.tokenvault;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    private static final String API = "https://discord.com/api/v9";
    private static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    private EditText tokenInput;
    private TextView outputView;
    private Button checkBtn;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout frame = new FrameLayout(this);
        frame.setBackgroundResource(R.drawable.bg_gradient);

        SnowView snow = new SnowView(this);
        frame.addView(snow, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, 12);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_snowflake_fore);
        icon.setLayoutParams(new LinearLayout.LayoutParams(52, 52));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(14, 0, 0, 0);

        TextView title = new TextView(this);
        title.setText("SN TOKEN CHECKER");
        title.setTextColor(Color.parseColor("#0C4A6E"));
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText("Bulk Valid • Nitro • Trials");
        sub.setTextColor(Color.parseColor("#2196B8"));
        sub.setTextSize(12);

        titles.addView(title);
        titles.addView(sub);

        header.addView(icon);
        header.addView(titles);
        root.addView(header);

        tokenInput = new EditText(this);
        tokenInput.setHint("Paste tokens (one per line) — scroll inside box");
        tokenInput.setHintTextColor(Color.parseColor("#64748B"));
        tokenInput.setTextColor(Color.parseColor("#0C4A6E"));
        tokenInput.setBackgroundResource(R.drawable.card_bg);
        tokenInput.setPadding(20, 16, 20, 16);
        tokenInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        tokenInput.setGravity(Gravity.TOP | Gravity.START);
        tokenInput.setVerticalScrollBarEnabled(true);
        tokenInput.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 2f));

        checkBtn = new Button(this);
        checkBtn.setText("Check Tokens");
        checkBtn.setAllCaps(false);
        checkBtn.setTextColor(Color.WHITE);
        checkBtn.setTextSize(15);
        checkBtn.setTypeface(Typeface.DEFAULT_BOLD);
        checkBtn.setBackgroundResource(R.drawable.btn_blue);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bLp.setMargins(0, 12, 0, 12);
        checkBtn.setLayoutParams(bLp);

        outputView = new TextView(this);
        outputView.setTextColor(Color.parseColor("#0C4A6E"));
        outputView.setTextSize(13);
        outputView.setPadding(18, 16, 18, 16);
        outputView.setBackgroundResource(R.drawable.card_bg);
        outputView.setTextIsSelectable(true);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 3f));
        scroll.addView(outputView);

        root.addView(tokenInput);
        root.addView(checkBtn);
        root.addView(scroll);

        frame.addView(root, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        setContentView(frame);

        checkBtn.setOnClickListener(v -> {
            String raw = tokenInput.getText().toString();
            if (raw.trim().isEmpty()) {
                Toast.makeText(this, "Paste at least one token", Toast.LENGTH_SHORT).show();
                return;
            }
            checkBtn.setEnabled(false);
            outputView.setText("checking...\n");
            executor.execute(() -> {
                StringBuilder sb = new StringBuilder();
                for (String line : raw.split("\n")) {
                    String tok = line.trim();
                    if (tok.isEmpty()) continue;
                    sb.append(checkToken(tok)).append("\n\n");
                    String cur = sb.toString();
                    runOnUiThread(() -> outputView.setText(cur));
                }
                runOnUiThread(() -> checkBtn.setEnabled(true));
            });
        });
    }

    private String checkToken(String token) {
        StringBuilder out = new StringBuilder();
        String shortTok = token.length() > 16 ? token.substring(0, 12) + "..." : token;
        try {
            Request req = new Request.Builder()
                    .url(API + "/users/@me")
                    .header("Authorization", token)
                    .header("User-Agent", UA)
                    .build();
            try (Response resp = client.newCall(req).execute()) {
                int code = resp.code();
                String body = resp.body() != null ? resp.body().string() : "";

                if (code != 200) {
                    if (code == 401) {
                        int dc = -1;
                        try { dc = new JSONObject(body).optInt("code", -1); } catch (Exception ignored) {}
                        out.append("INVALID ").append(shortTok).append(dc == 40002 || dc == 50035 ? " (LOCKED)" : "");
                    } else if (code == 429) {
                        out.append("RATELIMIT ").append(shortTok);
                    } else {
                        out.append("ERROR ").append(code).append(" ").append(shortTok);
                    }
                    return out.toString();
                }

                JSONObject u = new JSONObject(body);
                String username = u.optString("username", "?");
                int premium = u.optInt("premium_type", 0);
                String nitro = premium == 0 ? "none"
                        : premium == 1 ? "nitro_classic"
                        : premium == 2 ? "nitro"
                        : premium == 3 ? "nitro_basic" : "unknown";

                String sub = "none";
                Request subReq = new Request.Builder()
                        .url(API + "/billing/subscriptions")
                        .header("Authorization", token)
                        .header("User-Agent", UA)
                        .build();
                try (Response sr = client.newCall(subReq).execute()) {
                    if (sr.code() == 200 && sr.body() != null) {
                        JSONArray arr = new JSONArray(sr.body().string());
                        if (arr.length() > 0) sub = arr.getJSONObject(0).optString("type", "sub");
                    }
                } catch (Exception ignored) {}

                int cards = 0;
                Request payReq = new Request.Builder()
                        .url(API + "/billing/payment-sources")
                        .header("Authorization", token)
                        .header("User-Agent", UA)
                        .build();
                try (Response pr = client.newCall(payReq).execute()) {
                    if (pr.code() == 200 && pr.body() != null) {
                        cards = new JSONArray(pr.body().string()).length();
                    }
                } catch (Exception ignored) {}

                String trial = "no";
                Request eligReq = new Request.Builder()
                        .url(API + "/billing/nitro-eligibility")
                        .header("Authorization", token)
                        .header("User-Agent", UA)
                        .build();
                try (Response er = client.newCall(eligReq).execute()) {
                    if (er.code() == 200 && er.body() != null) {
                        String eb = er.body().string();
                        if (!eb.isEmpty() && !eb.equals("null") && !eb.equals("{}")) trial = "eligible";
                    }
                } catch (Exception ignored) {}

                out.append("VALID    ").append(username)
                   .append("\n  Nitro:   ").append(nitro)
                   .append("\n  Sub:     ").append(sub)
                   .append("\n  Trial:   ").append(trial)
                   .append("\n  Cards:   ").append(cards)
                   .append("\n  Token:   ").append(shortTok);
                return out.toString();
            }
        } catch (Exception e) {
            return "ERROR " + e.getClass().getSimpleName() + " " + shortTok;
        }
    }
}
