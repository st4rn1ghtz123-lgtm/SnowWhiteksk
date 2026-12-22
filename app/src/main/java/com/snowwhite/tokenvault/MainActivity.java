package com.snowwhite.tokenvault;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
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

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    private static final String API = "https://discord.com/api/v9";
    private static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";
    private static final Pattern TOKEN_PATTERN = Pattern.compile("(?:mfa\\.[A-Za-z0-9_-]{84}|[MN][A-Za-z0-9_-]{23,28}\\.[A-Za-z0-9_-]{6}\\.[A-Za-z0-9_-]{27,40})");

    private EditText tokenInput;
    private TextView countView;
    private TextView summaryView;
    private TextView outputView;
    private Button checkBtn;
    private final ExecutorService executor = Executors.newFixedThreadPool(6);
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
        root.setPadding(28, 28, 28, 24);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(0, 0, 0, 10);

        ImageView icon = new ImageView(this);
        icon.setImageResource(R.drawable.ic_snowflake_fore_png);
        icon.setLayoutParams(new LinearLayout.LayoutParams(48, 48));

        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(14, 0, 0, 0);

        TextView title = new TextView(this);
        title.setText("SN TOKEN CHECKER");
        title.setTextColor(Color.parseColor("#0C4A6E"));
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);

        TextView sub = new TextView(this);
        sub.setText("Auto-detect • Bulk • Nitro • Trials");
        sub.setTextColor(Color.parseColor("#2196B8"));
        sub.setTextSize(12);

        titles.addView(title);
        titles.addView(sub);

        header.addView(icon);
        header.addView(titles);
        root.addView(header);

        countView = new TextView(this);
        countView.setText("Tokens detected: 0");
        countView.setTextColor(Color.parseColor("#0C4A6E"));
        countView.setTextSize(13);
        countView.setTypeface(Typeface.DEFAULT_BOLD);
        countView.setPadding(4, 0, 0, 8);
        root.addView(countView);

        tokenInput = new EditText(this);
        tokenInput.setHint("Paste anything — tokens auto-detected");
        tokenInput.setHintTextColor(Color.parseColor("#64748B"));
        tokenInput.setTextColor(Color.parseColor("#0C4A6E"));
        tokenInput.setBackgroundResource(R.drawable.card_bg);
        tokenInput.setPadding(20, 14, 20, 14);
        tokenInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        tokenInput.setGravity(Gravity.TOP | Gravity.START);
        tokenInput.setVerticalScrollBarEnabled(true);
        tokenInput.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.5f));

        tokenInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                List<String> list = extractTokens(s.toString());
                countView.setText("Tokens detected: " + list.size());
            }
        });

        checkBtn = new Button(this);
        checkBtn.setText("Check All Tokens");
        checkBtn.setAllCaps(false);
        checkBtn.setTextColor(Color.WHITE);
        checkBtn.setTextSize(15);
        checkBtn.setTypeface(Typeface.DEFAULT_BOLD);
        checkBtn.setBackgroundResource(R.drawable.btn_blue);
        LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bLp.setMargins(0, 10, 0, 10);
        checkBtn.setLayoutParams(bLp);

        summaryView = new TextView(this);
        summaryView.setText("valid: 0  •  invalid: 0  •  nitro: 0  •  trial: 0");
        summaryView.setTextColor(Color.parseColor("#0C4A6E"));
        summaryView.setTextSize(12);
        summaryView.setTypeface(Typeface.DEFAULT_BOLD);
        summaryView.setPadding(4, 0, 4, 8);
        root.addView(summaryView);

        outputView = new TextView(this);
        outputView.setTextColor(Color.parseColor("#0C4A6E"));
        outputView.setTextSize(13);
        outputView.setPadding(18, 14, 18, 14);
        outputView.setBackgroundResource(R.drawable.card_bg);
        outputView.setTextIsSelectable(true);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 2.5f));
        scroll.addView(outputView);

        root.addView(tokenInput);
        root.addView(checkBtn);
        root.addView(summaryView);
        root.addView(scroll);

        frame.addView(root, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        setContentView(frame);

        checkBtn.setOnClickListener(v -> {
            List<String> tokens = extractTokens(tokenInput.getText().toString());
            if (tokens.isEmpty()) {
                Toast.makeText(this, "No valid token format found", Toast.LENGTH_SHORT).show();
                return;
            }
            checkBtn.setEnabled(false);
            checkBtn.setText("Checking " + tokens.size() + " tokens...");
            outputView.setText("");
            summaryView.setText("valid: 0  •  invalid: 0  •  nitro: 0  •  trial: 0");

            final int total = tokens.size();
            final int[] done = {0};
            final int[] validCnt = {0};
            final int[] invalidCnt = {0};
            final int[] nitroCnt = {0};
            final int[] trialCnt = {0};
            final StringBuilder results = new StringBuilder();

            for (int i = 0; i < total; i++) {
                final int idx = i + 1;
                final String tok = tokens.get(i);
                executor.execute(() -> {
                    TokenResult res = checkToken(tok);
                    synchronized (results) {
                        results.append("#").append(idx).append(" ")
                               .append(res.valid ? "VALID    " : "INVALID  ")
                               .append(res.username)
                               .append("\n  Nitro: ").append(res.nitro)
                               .append("\n  Sub:   ").append(res.sub)
                               .append("\n  Trial: ").append(res.trial)
                               .append("\n  Cards: ").append(res.cards)
                               .append("\n  Token: ").append(res.shortTok)
                               .append("\n\n");

                        done[0]++;
                        if (res.valid) {
                            validCnt[0]++;
                            if (!res.nitro.equals("none")) nitroCnt[0]++;
                            if (res.trial.equals("eligible")) trialCnt[0]++;
                        } else {
                            invalidCnt[0]++;
                        }

                        final String outStr = results.toString();
                        final int d = done[0], vc = validCnt[0], inv = invalidCnt[0], n = nitroCnt[0], t = trialCnt[0];
                        runOnUiThread(() -> {
                            outputView.setText(outStr);
                            summaryView.setText("done: " + d + "/" + total + "  •  valid: " + vc
                                    + "  •  invalid: " + inv + "  •  nitro: " + n + "  •  trial: " + t);
                            if (d >= total) {
                                checkBtn.setEnabled(true);
                                checkBtn.setText("Check All Tokens");
                            }
                        });
                    }
                });
            }
        });
    }

    private List<String> extractTokens(String raw) {
        List<String> out = new ArrayList<>();
        Matcher m = TOKEN_PATTERN.matcher(raw);
        while (m.find()) {
            String t = m.group();
            if (!out.contains(t)) out.add(t);
        }
        return out;
    }

    static class TokenResult {
        boolean valid;
        String username = "?";
        String nitro = "none";
        String sub = "none";
        String trial = "no";
        int cards = 0;
        String shortTok;
    }

    private TokenResult checkToken(String token) {
        TokenResult res = new TokenResult();
        res.shortTok = token.length() > 16 ? token.substring(0, 12) + "..." : token;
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
                        res.valid = false;
                        res.username = dc == 40002 || dc == 50035 ? "LOCKED" : "dead";
                    } else if (code == 429) {
                        res.valid = false;
                        res.username = "RATELIMIT";
                    } else {
                        res.valid = false;
                        res.username = "ERR " + code;
                    }
                    return res;
                }

                res.valid = true;
                JSONObject u = new JSONObject(body);
                res.username = u.optString("username", "?");
                int premium = u.optInt("premium_type", 0);
                res.nitro = premium == 0 ? "none"
                        : premium == 1 ? "nitro_classic"
                        : premium == 2 ? "nitro"
                        : premium == 3 ? "nitro_basic" : "unknown";

                Request subReq = new Request.Builder()
                        .url(API + "/billing/subscriptions")
                        .header("Authorization", token)
                        .header("User-Agent", UA)
                        .build();
                try (Response sr = client.newCall(subReq).execute()) {
                    if (sr.code() == 200 && sr.body() != null) {
                        JSONArray arr = new JSONArray(sr.body().string());
                        if (arr.length() > 0) res.sub = arr.getJSONObject(0).optString("type", "sub");
                    }
                } catch (Exception ignored) {}

                Request payReq = new Request.Builder()
                        .url(API + "/billing/payment-sources")
                        .header("Authorization", token)
                        .header("User-Agent", UA)
                        .build();
                try (Response pr = client.newCall(payReq).execute()) {
                    if (pr.code() == 200 && pr.body() != null) {
                        res.cards = new JSONArray(pr.body().string()).length();
                    }
                } catch (Exception ignored) {}

                Request eligReq = new Request.Builder()
                        .url(API + "/billing/nitro-eligibility")
                        .header("Authorization", token)
                        .header("User-Agent", UA)
                        .build();
                try (Response er = client.newCall(eligReq).execute()) {
                    if (er.code() == 200 && er.body() != null) {
                        String eb = er.body().string();
                        if (!eb.isEmpty() && !eb.equals("null") && !eb.equals("{}")) res.trial = "eligible";
                    }
                } catch (Exception ignored) {}

                return res;
            }
        } catch (Exception e) {
            res.valid = false;
            res.username = "ERR";
            return res;
        }
    }
}
