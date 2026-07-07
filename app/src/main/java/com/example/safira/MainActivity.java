package com.example.safira;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    EditText inputField;
    Button checkButton;
    TextView resultText, welcomeText;
    LinearLayout resultCard;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        inputField = findViewById(R.id.inputField);
        checkButton = findViewById(R.id.checkButton);
        resultText = findViewById(R.id.resultText);
        resultCard = findViewById(R.id.resultCard);
        welcomeText = findViewById(R.id.welcomeText);

        String userName = getIntent().getStringExtra("userName");
        if (userName != null && !userName.isEmpty()) {
            welcomeText.setText("Hi, " + userName);
        }

        checkButton.setOnClickListener(v -> {
            String urlToCheck = inputField.getText().toString().trim();

            if (urlToCheck.isEmpty()) {
                showResult(getString(R.string.error_empty_input), R.color.danger_red);
                return;
            }

            showResult(getString(R.string.checking), R.color.hint_color, false);
            executor.execute(() -> scanLink(urlToCheck));
        });
    }

    private void showResult(String message, int colorRes) {
        showResult(message, colorRes, true);
    }

    private void showResult(String message, int colorRes, boolean enableButton) {
        runOnUiThread(() -> {
            resultCard.setVisibility(View.VISIBLE);
            resultText.setText(message);
            resultText.setTextColor(ContextCompat.getColor(this, colorRes));
            checkButton.setEnabled(enableButton);
        });
    }

    private void scanLink(String urlToCheck) {
        try {
            String apiKey = "AIzaSyBkkTx1Ps_P0vaoE0EG-CgYPl7eH-5GriU";
            String apiUrl = "https://safebrowsing.googleapis.com/v4/threatMatches:find?key=" + apiKey;

            JSONObject reqBody = new JSONObject();
            reqBody.put("client", new JSONObject()
                    .put("clientId", "SafiraApp")
                    .put("clientVersion", "1.0"));

            reqBody.put("threatInfo", new JSONObject()
                    .put("threatTypes", new org.json.JSONArray()
                            .put("MALWARE")
                            .put("SOCIAL_ENGINEERING")
                            .put("UNWANTED_SOFTWARE")
                            .put("POTENTIALLY_HARMFUL_APPLICATION"))
                    .put("platformTypes", new org.json.JSONArray()
                            .put("ANY_PLATFORM"))
                    .put("threatEntryTypes", new org.json.JSONArray()
                            .put("URL"))
                    .put("threatEntries", new org.json.JSONArray()
                            .put(new JSONObject().put("url", urlToCheck))));

            HttpURLConnection conn = (HttpURLConnection) new URL(apiUrl).openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(reqBody.toString().getBytes(StandardCharsets.UTF_8));
            }

            StringBuilder response = new StringBuilder();
            try (BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()))) {
                String line;
                while ((line = in.readLine()) != null) {
                    response.append(line);
                }
            }

            if (response.toString().contains("matches")) {
                showResult(getString(R.string.link_malicious), R.color.danger_red);
            } else {
                showResult(getString(R.string.link_safe), R.color.safe_green);
            }

        } catch (Exception e) {
            showResult(getString(R.string.error_message, e.getMessage()), R.color.danger_red);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdown();
    }
}