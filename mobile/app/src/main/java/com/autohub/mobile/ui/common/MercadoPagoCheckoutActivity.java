package com.autohub.mobile.ui.common;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.autohub.mobile.R;

/**
 * In-app Checkout Pro host for Mercado Pago with automatic return URL interception
 * and external app fallback (mercadopago:// / intent:// / browser).
 */
public class MercadoPagoCheckoutActivity extends AppCompatActivity {
    public static final String EXTRA_CHECKOUT_URL = "extra_checkout_url";
    public static final String EXTRA_PAGO_ID = "extra_pago_id";
    public static final String EXTRA_ORDER_ID = "extra_order_id";
    public static final String EXTRA_PLAN_NOMBRE = "extra_plan_nombre";
    public static final String EXTRA_MP_STATUS = "extra_mp_status";

    private WebView webView;
    private ProgressBar progressBar;
    private int pagoId;
    private String orderId;
    private String checkoutUrl;
    private boolean finishedWithReturn = false;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mp_checkout);

        View root = findViewById(R.id.mpRootLayout);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets sysBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(sysBars.left, sysBars.top, sysBars.right, sysBars.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        checkoutUrl = getIntent().getStringExtra(EXTRA_CHECKOUT_URL);
        pagoId = getIntent().getIntExtra(EXTRA_PAGO_ID, 0);
        orderId = getIntent().getStringExtra(EXTRA_ORDER_ID);
        String planNombre = getIntent().getStringExtra(EXTRA_PLAN_NOMBRE);

        if (checkoutUrl == null || checkoutUrl.trim().isEmpty()) {
            finish();
            return;
        }

        TextView tvSub = findViewById(R.id.tvMpPlanSubtitle);
        if (planNombre != null && !planNombre.isEmpty()) {
            tvSub.setText("Plan " + planNombre + " • Checkout Pro");
        }

        progressBar = findViewById(R.id.pbMpLoad);
        webView = findViewById(R.id.webMpCheckout);

        findViewById(R.id.btnMpClose).setOnClickListener(v -> finishWithStatus(null));
        findViewById(R.id.btnMpExternal).setOnClickListener(v -> openExternalBrowser(checkoutUrl));

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack();
                } else {
                    finishWithStatus(null);
                }
            }
        });

        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setJavaScriptCanOpenWindowsAutomatically(true);
        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(webView, true);

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progressBar.setProgress(newProgress);
                progressBar.setVisibility(newProgress >= 100 ? View.GONE : View.VISIBLE);
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleUri(request.getUrl());
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                if (url != null) {
                    Uri uri = Uri.parse(url);
                    if (isAutoHubReturnUri(uri)) {
                        handleAutoHubReturn(uri);
                    }
                }
            }
        });

        webView.loadUrl(checkoutUrl);
    }

    private boolean handleUri(Uri uri) {
        if (uri == null) return false;
        if (isAutoHubReturnUri(uri)) {
            handleAutoHubReturn(uri);
            return true;
        }
        String scheme = uri.getScheme() != null ? uri.getScheme().toLowerCase() : "";
        if ("http".equals(scheme) || "https".equals(scheme)) {
            return false;
        }
        if ("intent".equals(scheme)) {
            try {
                Intent intent = Intent.parseUri(uri.toString(), Intent.URI_INTENT_SCHEME);
                if (intent.resolveActivity(getPackageManager()) != null) {
                    startActivity(intent);
                    return true;
                }
                String fallbackUrl = intent.getStringExtra("browser_fallback_url");
                if (fallbackUrl != null && !fallbackUrl.isEmpty()) {
                    webView.loadUrl(fallbackUrl);
                    return true;
                }
            } catch (Exception ignored) {}
            return true;
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception ignored) {}
        return true;
    }

    private boolean isAutoHubReturnUri(Uri uri) {
        if (uri == null) return false;
        String mpStatus = uri.getQueryParameter("mp_status");
        String host = uri.getHost() != null ? uri.getHost().toLowerCase() : "";
        return mpStatus != null && !mpStatus.isEmpty() && host.contains("autohub");
    }

    private void handleAutoHubReturn(Uri uri) {
        if (finishedWithReturn) return;
        finishedWithReturn = true;
        String mpStatus = uri.getQueryParameter("mp_status");
        String pagoStr = uri.getQueryParameter("pago_id");
        if (pagoStr != null) {
            try {
                int parsed = Integer.parseInt(pagoStr);
                if (parsed > 0) pagoId = parsed;
            } catch (NumberFormatException ignored) {}
        }
        finishWithStatus(mpStatus);
    }

    private void finishWithStatus(String mpStatus) {
        Intent data = new Intent();
        data.putExtra(EXTRA_PAGO_ID, pagoId);
        if (orderId != null) data.putExtra(EXTRA_ORDER_ID, orderId);
        if (mpStatus != null) data.putExtra(EXTRA_MP_STATUS, mpStatus);
        setResult(RESULT_OK, data);
        finish();
    }

    private void openExternalBrowser(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            Toast.makeText(this, "No se pudo abrir el navegador externo", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }
}
