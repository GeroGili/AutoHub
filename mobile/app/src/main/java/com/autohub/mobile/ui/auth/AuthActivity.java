package com.autohub.mobile.ui.auth;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.graphics.Rect;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.widget.NestedScrollView;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.GetCredentialUnsupportedException;
import androidx.credentials.exceptions.NoCredentialException;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.data.SessionManager;
import com.autohub.mobile.model.User;
import com.autohub.mobile.ui.common.CambioPasswordDialog;
import com.autohub.mobile.ui.main.MainActivity;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONObject;

import java.security.MessageDigest;
import java.util.Locale;

public class AuthActivity extends AppCompatActivity {
    private static class QuickPreset {
        final String label;
        final String email;
        final String nombre;
        final String desc;

        QuickPreset(String label, String email, String nombre, String desc) {
            this.label = label;
            this.email = email;
            this.nombre = nombre;
            this.desc = desc;
        }
    }

    private static final QuickPreset[] QUICK_USERS = {
            new QuickPreset("Propietario", "juan.perez@email.com", "Juan Carlos Pérez", "Vehículos, historial, mantenimientos y SOS"),
            new QuickPreset("Admin de taller", "martin@tallersanmartin.com.ar", "Martín Rodríguez", "Crear y editar órdenes de trabajo del taller"),
            new QuickPreset("Mecánico", "lucas.mecanica@tallersanmartin.com.ar", "Lucas Gómez", "Editar estado y diagnóstico de órdenes de trabajo"),
            new QuickPreset("Auxilio vial", "operaciones@gruasrapidas24.com", "Carlos Méndez", "Recepción y despacho de emergencias SOS 24 hs"),
            new QuickPreset("Super Admin", "admin@autohub.com.ar", "Lic. Fernando Torres", "Alta de talleres, prestadores SOS y estadísticas")
    };

    private ApiClient api;
    private SessionManager session;
    private TextView tvError;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        api = new ApiClient(this);
        session = api.getSession();

        if (session.getUser() != null) {
            openMain();
            return;
        }

        setContentView(R.layout.activity_auth);

        View authRoot = findViewById(R.id.authRootScroll);
        ViewCompat.setOnApplyWindowInsetsListener(authRoot, (v, windowInsets) -> {
            Insets sysBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            int bottomPad = windowInsets.isVisible(WindowInsetsCompat.Type.ime())
                    ? Math.max(sysBars.bottom, ime.bottom) : sysBars.bottom;
            v.setPadding(sysBars.left, sysBars.top, sysBars.right, bottomPad);
            if (windowInsets.isVisible(WindowInsetsCompat.Type.ime())) {
                View focused = getCurrentFocus();
                if (focused != null) {
                    focused.postDelayed(() -> {
                        Rect r = new Rect(0, 0, focused.getWidth(), focused.getHeight() + 80);
                        focused.requestRectangleOnScreen(r, false);
                    }, 80);
                }
            }
            return WindowInsetsCompat.CONSUMED;
        });

        tvError = findViewById(R.id.tvAuthError);
        TabLayout tabLayout = findViewById(R.id.tabAuthMode);
        LinearLayout layoutLogin = findViewById(R.id.layoutLoginForm);
        LinearLayout layoutReg = findViewById(R.id.layoutRegisterForm);

        TextInputEditText etLoginEmail = findViewById(R.id.etLoginEmail);
        TextInputEditText etLoginPass = findViewById(R.id.etLoginPassword);
        TextView tvCambiarPwd = findViewById(R.id.tvCambiarPasswordLink);
        Button btnLogin = findViewById(R.id.btnLoginSubmit);

        TextInputEditText etRegNombre = findViewById(R.id.etRegNombre);
        TextInputEditText etRegEmail = findViewById(R.id.etRegEmail);
        TextInputEditText etRegTel = findViewById(R.id.etRegTelefono);
        TextInputEditText etRegPass = findViewById(R.id.etRegPassword);
        Button btnRegister = findViewById(R.id.btnRegisterSubmit);
        Button btnGoogle = findViewById(R.id.btnGoogleAuth);

        api.checkHealthAndDiscover(new ApiClient.Callback<ApiClient.HealthInfo>() {
            @Override public void onSuccess(ApiClient.HealthInfo info) {}
            @Override public void onError(String message) {}
        });

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                hideError();
                if (tab.getPosition() == 0) {
                    layoutLogin.setVisibility(View.VISIBLE);
                    layoutReg.setVisibility(View.GONE);
                } else {
                    layoutLogin.setVisibility(View.GONE);
                    layoutReg.setVisibility(View.VISIBLE);
                }
            }

            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        tvCambiarPwd.setOnClickListener(v -> {
            String email = etLoginEmail.getText() != null ? etLoginEmail.getText().toString().trim() : "";
            CambioPasswordDialog.show(this, email, null);
        });

        btnLogin.setOnClickListener(v -> {
            hideError();
            String email = text(etLoginEmail);
            String pass = text(etLoginPass);
            if (email.isEmpty() || pass.isEmpty()) {
                showError("Ingresá tu email y contraseña.");
                return;
            }
            btnLogin.setEnabled(false);
            api.login(email, pass, new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    btnLogin.setEnabled(true);
                    handleAuthSuccess(data);
                }

                @Override
                public void onError(String message) {
                    btnLogin.setEnabled(true);
                    showError(message);
                }
            });
        });

        btnRegister.setOnClickListener(v -> {
            hideError();
            String nombre = text(etRegNombre);
            String email = text(etRegEmail);
            String tel = text(etRegTel);
            String pass = text(etRegPass);

            if (nombre.isEmpty() || email.isEmpty() || pass.isEmpty()) {
                showError("Completá nombre, email y contraseña.");
                return;
            }
            String baseUser = deriveUsername(email, nombre);
            submitRegister(btnRegister, nombre, baseUser, email, tel, pass, "propietario", false);
        });

        btnGoogle.setOnClickListener(v -> startGoogleSignIn(btnGoogle));

        buildQuickUsers();
    }

    private void startGoogleSignIn(Button btnGoogle) {
        hideError();
        String webClientId = getString(R.string.google_web_client_id).trim();
        if (webClientId.isEmpty()) {
            showError("Falta configurar el Client ID de Google en la aplicación móvil.");
            return;
        }

        btnGoogle.setEnabled(false);
        btnGoogle.setText("Conectando con Google...");

        CredentialManager credentialManager = CredentialManager.create(this);
        GetSignInWithGoogleOption googleOption = new GetSignInWithGoogleOption.Builder(webClientId)
                .build();
        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build();

        requestGoogleCredential(credentialManager, request, webClientId, btnGoogle, false);
    }

    private void requestGoogleCredential(
            CredentialManager credentialManager,
            GetCredentialRequest request,
            String webClientId,
            Button btnGoogle,
            boolean isFallback
    ) {
        credentialManager.getCredentialAsync(
                this,
                request,
                null,
                ContextCompat.getMainExecutor(this),
                new CredentialManagerCallback<>() {
                    @Override
                    public void onResult(@NonNull GetCredentialResponse result) {
                        handleGoogleCredentialResult(result, btnGoogle);
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        if (!isFallback && (e instanceof NoCredentialException
                                || e instanceof GetCredentialUnsupportedException)) {
                            GetGoogleIdOption fallbackOption = new GetGoogleIdOption.Builder()
                                    .setFilterByAuthorizedAccounts(false)
                                    .setServerClientId(webClientId)
                                    .setAutoSelectEnabled(false)
                                    .build();
                            GetCredentialRequest fallbackReq = new GetCredentialRequest.Builder()
                                    .addCredentialOption(fallbackOption)
                                    .build();
                            requestGoogleCredential(credentialManager, fallbackReq, webClientId, btnGoogle, true);
                            return;
                        }

                        resetGoogleButton(btnGoogle);
                        String rawMsg = e.getMessage() != null ? e.getMessage() : "";

                        if (e instanceof GetCredentialCancellationException
                                && "activity is cancelled by the user.".equalsIgnoreCase(rawMsg.trim())) {
                            String hint = "Se canceló el acceso con Google. Si elegiste un perfil y volvió atrás sin entrar, verificá en Google Cloud Console que el cliente OAuth Android esté creado con el SHA-1 de esta app.";
                            showError(hint);
                            Toast.makeText(AuthActivity.this, "Acceso con Google cancelado o bloqueado por configuración OAuth.", Toast.LENGTH_LONG).show();
                            return;
                        }

                        showGoogleDiagnosticError(e.getClass().getSimpleName(), rawMsg);
                    }
                }
        );
    }

    private void handleGoogleCredentialResult(GetCredentialResponse result, Button btnGoogle) {
        Credential credential = result.getCredential();
        GoogleIdTokenCredential googleCred = null;

        try {
            if (credential instanceof GoogleIdTokenCredential) {
                googleCred = (GoogleIdTokenCredential) credential;
            } else if (credential instanceof CustomCredential
                    && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
                googleCred = GoogleIdTokenCredential.createFrom(credential.getData());
            }
        } catch (Exception e) {
            resetGoogleButton(btnGoogle);
            showGoogleDiagnosticError("ParseToken", e.getMessage() != null ? e.getMessage() : "No se pudo leer el token de Google.");
            return;
        }

        if (googleCred == null) {
            resetGoogleButton(btnGoogle);
            showError("Tipo de credencial de Google no compatible (" + credential.getType() + ").");
            return;
        }

        String idToken = googleCred.getIdToken();
        if (idToken == null || idToken.trim().isEmpty()) {
            resetGoogleButton(btnGoogle);
            showError("Google no devolvió un ID token válido.");
            return;
        }

        btnGoogle.setText("Verificando con AutoHub...");
        api.loginWithGoogle(idToken, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                resetGoogleButton(btnGoogle);
                handleAuthSuccess(data);
            }

            @Override
            public void onError(String message) {
                resetGoogleButton(btnGoogle);
                String err = (message != null && !message.trim().isEmpty())
                        ? message
                        : "El servidor no pudo completar el inicio de sesión con Google.";
                showError(err);
                Toast.makeText(AuthActivity.this, err, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showGoogleDiagnosticError(String errorType, String rawMsg) {
        String lower = rawMsg.toLowerCase(Locale.ROOT);
        boolean likelyOauthConfig = rawMsg.contains("28444")
                || rawMsg.contains("10:")
                || rawMsg.contains("16:")
                || lower.contains("developer console")
                || lower.contains("caller not allowed")
                || lower.contains("cannot find a matching")
                || lower.contains("reauth")
                || lower.contains("configuration");

        String sha1 = getApkSigningSha1();
        String bannerMsg = likelyOauthConfig
                ? "Google rechazó el token para esta app (" + rawMsg + "). Verificá el cliente OAuth Android (SHA-1: " + sha1 + ") en Google Cloud Console."
                : "No se pudo iniciar sesión con Google" + (rawMsg.isEmpty() ? "." : ": " + rawMsg);
        showError(bannerMsg);

        StringBuilder dialogBody = new StringBuilder();
        if (likelyOauthConfig) {
            dialogBody.append("Google mostró las cuentas pero rechazó emitir el token para esta app.\n\n")
                    .append("En Google Cloud Console → Credenciales (en el mismo proyecto del Web Client ID), creá o actualizá el cliente OAuth de tipo Android con:\n")
                    .append("• Paquete: ").append(getPackageName()).append("\n")
                    .append("• SHA-1 de esta app: ").append(sha1).append("\n\n")
                    .append("Detalle técnico: ").append(errorType).append(" — ").append(rawMsg);
        } else {
            dialogBody.append("No se pudo completar el inicio con Google.\n\n")
                    .append("Detalle: ").append(errorType);
            if (!rawMsg.isEmpty()) {
                dialogBody.append(" — ").append(rawMsg);
            }
            dialogBody.append("\n\nPaquete: ").append(getPackageName())
                    .append("\nSHA-1: ").append(sha1);
        }

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle("Error en acceso con Google")
                .setMessage(dialogBody.toString())
                .setPositiveButton("Cerrar", null);

        if (!sha1.isEmpty() && !"No disponible".equals(sha1)) {
            builder.setNeutralButton("Copiar SHA-1", (d, w) -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("SHA-1 AutoHub", sha1));
                    Toast.makeText(this, "SHA-1 copiado al portapapeles", Toast.LENGTH_SHORT).show();
                }
            });
        }
        builder.show();
    }

    @SuppressWarnings("deprecation")
    private String getApkSigningSha1() {
        try {
            PackageManager pm = getPackageManager();
            Signature[] sigs = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageInfo info = pm.getPackageInfo(getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
                if (info.signingInfo != null) {
                    sigs = info.signingInfo.hasMultipleSigners()
                            ? info.signingInfo.getApkContentsSigners()
                            : info.signingInfo.getSigningCertificateHistory();
                }
            } else {
                PackageInfo info = pm.getPackageInfo(getPackageName(), PackageManager.GET_SIGNATURES);
                sigs = info.signatures;
            }
            if (sigs == null || sigs.length == 0) return "No disponible";
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] digest = md.digest(sigs[0].toByteArray());
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < digest.length; i++) {
                if (i > 0) sb.append(':');
                sb.append(String.format(Locale.ROOT, "%02X", digest[i]));
            }
            return sb.toString();
        } catch (Exception e) {
            return "No disponible";
        }
    }

    private void resetGoogleButton(Button btnGoogle) {
        btnGoogle.setEnabled(true);
        btnGoogle.setText("Continuar con Google");
    }

    private void submitRegister(Button btnRegister, String nombre, String username, String email, String tel, String pass, String rol, boolean retried) {
        JSONObject body = new JSONObject();
        try {
            body.put("nombre_completo", nombre);
            body.put("username", username);
            body.put("email", email);
            body.put("telefono", tel);
            body.put("password", pass);
            body.put("rol", rol);
        } catch (Exception ignored) {}

        btnRegister.setEnabled(false);
        api.register(body, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                btnRegister.setEnabled(true);
                handleAuthSuccess(data);
            }

            @Override
            public void onError(String message) {
                if (!retried && message != null && message.toLowerCase().contains("usuario")) {
                    String fallback = username + "_" + (100 + (int) (Math.random() * 900));
                    submitRegister(btnRegister, nombre, fallback, email, tel, pass, rol, true);
                    return;
                }
                btnRegister.setEnabled(true);
                showError(message);
            }
        });
    }

    private String deriveUsername(String email, String nombre) {
        String source = email.contains("@") ? email.substring(0, email.indexOf('@')) : nombre;
        String clean = source.toLowerCase().replaceAll("[^a-z0-9_]", "_").replaceAll("_+", "_");
        clean = clean.replaceAll("^_+|_+$", "");
        if (clean.length() < 3) {
            clean = "user_" + (1000 + (int) (Math.random() * 9000));
        }
        return clean.length() > 30 ? clean.substring(0, 30) : clean;
    }

    private void buildQuickUsers() {
        LinearLayout container = findViewById(R.id.containerQuickUsers);
        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (14 * d);
        int gap = (int) (8 * d);

        for (QuickPreset preset : QUICK_USERS) {
            MaterialCardView card = new MaterialCardView(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            card.setLayoutParams(lp);
            card.setRadius(14 * d);
            card.setStrokeColor(ContextCompat.getColor(this, R.color.border_slate));
            card.setStrokeWidth((int) d);
            card.setCardBackgroundColor(ContextCompat.getColor(this, R.color.surface_card));

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(pad, pad, pad, pad);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);

            LinearLayout textCol = new LinearLayout(this);
            textCol.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams colLp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            textCol.setLayoutParams(colLp);

            TextView badge = new TextView(this);
            badge.setText(preset.label);
            badge.setTextSize(11f);
            badge.setTypeface(null, android.graphics.Typeface.BOLD);
            badge.setTextColor(ContextCompat.getColor(this, R.color.brand_blue_dark));

            TextView name = new TextView(this);
            name.setText(preset.nombre);
            name.setTextSize(14f);
            name.setTypeface(null, android.graphics.Typeface.BOLD);
            name.setTextColor(ContextCompat.getColor(this, R.color.ink_primary));

            TextView desc = new TextView(this);
            desc.setText(preset.desc);
            desc.setTextSize(12f);
            desc.setTextColor(ContextCompat.getColor(this, R.color.ink_muted));

            textCol.addView(badge);
            textCol.addView(name);
            textCol.addView(desc);

            TextView arrow = new TextView(this);
            arrow.setText("Entrar →");
            arrow.setTextSize(12f);
            arrow.setTypeface(null, android.graphics.Typeface.BOLD);
            arrow.setTextColor(ContextCompat.getColor(this, R.color.brand_blue));

            row.addView(textCol);
            row.addView(arrow);
            card.addView(row);

            card.setOnClickListener(v -> {
                hideError();
                card.setEnabled(false);
                api.login(preset.email, "autohub123", new ApiClient.Callback<JSONObject>() {
                    @Override
                    public void onSuccess(JSONObject data) {
                        card.setEnabled(true);
                        handleAuthSuccess(data);
                    }

                    @Override
                    public void onError(String message) {
                        card.setEnabled(true);
                        showError(message);
                    }
                });
            });

            container.addView(card);
        }
    }

    private void handleAuthSuccess(JSONObject data) {
        User user = User.fromJson(data.optJSONObject("user"));
        String token = data.optString("token", "");
        if (user == null || user.id <= 0) {
            showError("No se pudo recuperar el usuario de la respuesta.");
            return;
        }
        String role = user.normalizedRole();
        if (!"propietario".equals(role)
                && !"admin_taller".equals(role)
                && !"mecanico".equals(role)
                && !"asistencia".equals(role)
                && !"super_admin".equals(role)) {
            showError("Este perfil no está habilitado en la app móvil.");
            return;
        }
        session.saveSession(user, token);
        openMain();
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void showError(String msg) {
        tvError.setVisibility(View.VISIBLE);
        tvError.setText(msg);
        NestedScrollView scroll = findViewById(R.id.authRootScroll);
        if (scroll != null) {
            scroll.post(() -> {
                Rect rect = new Rect(0, 0, tvError.getWidth(), tvError.getHeight() + 40);
                tvError.requestRectangleOnScreen(rect, false);
            });
        }
    }

    private void hideError() {
        tvError.setVisibility(View.GONE);
    }

    private String text(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
