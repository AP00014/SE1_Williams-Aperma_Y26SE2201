package com.example.currencyconverterapp;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {

    private EditText etAmount;
    private Spinner spinnerFromCurrency;
    private Spinner spinnerToCurrency;
    private Button btnClear;
    private Button btnConvert;
    private TextView tvResult;
    
    private TextView tvEnteredAmount;
    private TextView tvTargetCurrency;
    private TextView tvExchangeRate;
    private TextView tvConvertedAmount;
    private ProgressBar progressBar;
    
    private final ExecutorService executorService = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etAmount = findViewById(R.id.etAmount);
        spinnerFromCurrency = findViewById(R.id.spinnerFromCurrency);
        spinnerToCurrency = findViewById(R.id.spinnerToCurrency);
        btnClear = findViewById(R.id.btn_clear);
        btnConvert = findViewById(R.id.btnConvert);
        tvResult = findViewById(R.id.tvResult);
        tvEnteredAmount = findViewById(R.id.tvEnteredAmount);
        tvTargetCurrency = findViewById(R.id.tvTargetCurrency);
        tvExchangeRate = findViewById(R.id.tvExchangeRate);
        tvConvertedAmount = findViewById(R.id.tvConvertedAmount);
        progressBar = findViewById(R.id.progressBar);

        spinnerFromCurrency.setSelection(0);
        spinnerToCurrency.setSelection(1);

        btnClear.setOnClickListener(v -> {
            etAmount.setText("");
            spinnerFromCurrency.setSelection(0);
            spinnerToCurrency.setSelection(1);
            tvResult.setText("Status will appear here");
            tvEnteredAmount.setText("-");
            tvTargetCurrency.setText("-");
            tvExchangeRate.setText("-");
            tvConvertedAmount.setText("-");
        });

        btnConvert.setOnClickListener(v -> {
            String amountStr = etAmount.getText().toString().trim();
            if (amountStr.isEmpty()) {
                Toast.makeText(this, "Please enter an amount", Toast.LENGTH_SHORT).show();
                return;
            }

            double amount;
            try {
                amount = Double.parseDouble(amountStr);
                if (amount <= 0) {
                    Toast.makeText(this, "Amount must be greater than zero", Toast.LENGTH_SHORT).show();
                    return;
                }
            } catch (NumberFormatException e) {
                Toast.makeText(this, "Invalid amount entered", Toast.LENGTH_SHORT).show();
                return;
            }

            String targetCurrency = spinnerToCurrency.getSelectedItem().toString();
            fetchExchangeRate(amount, targetCurrency);
        });
    }

    private void fetchExchangeRate(double amount, String targetCurrency) {
        tvResult.setText("Fetching rate...");
        btnConvert.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);

        executorService.execute(() -> {
            try {
                URL url = new URL("https://v6.exchangerate-api.com/v6/ea0277ff4e1fa7d9b6faa6f2/latest/USD");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");

                BufferedReader in = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = in.readLine()) != null) {
                    response.append(line);
                }
                in.close();

                JSONObject jsonObject = new JSONObject(response.toString());
                JSONObject rates = jsonObject.getJSONObject("conversion_rates");

                if (rates.has(targetCurrency)) {
                    double rate = rates.getDouble(targetCurrency);

                    CurrencyConversion conversion = new CurrencyConversion(amount, targetCurrency, rate);

                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        tvEnteredAmount.setText(String.format(Locale.getDefault(), "%.2f USD", amount));
                        tvTargetCurrency.setText(conversion.getTargetCurrency());
                        tvExchangeRate.setText(String.format(Locale.getDefault(), "%.4f", conversion.getRate()));
                        tvConvertedAmount.setText(String.format(Locale.getDefault(), "%.2f %s", conversion.getConvertedAmount(), targetCurrency));
                        tvResult.setText("Success");
                        Toast.makeText(MainActivity.this, "Conversion completed successfully", Toast.LENGTH_SHORT).show();
                        btnConvert.setEnabled(true);
                    });
                } else {
                    runOnUiThread(() -> {
                        progressBar.setVisibility(View.GONE);
                        tvResult.setText("Target currency not found.");
                        Toast.makeText(MainActivity.this, "Target currency not found.", Toast.LENGTH_SHORT).show();
                        btnConvert.setEnabled(true);
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    tvResult.setText("Failed to get exchange rate.");
                    Toast.makeText(MainActivity.this, "Network or API failure", Toast.LENGTH_SHORT).show();
                    btnConvert.setEnabled(true);
                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executorService.shutdown();
    }
}