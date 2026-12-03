package com.autohub.mobile.ui.common;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.data.SessionManager;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONObject;

import java.util.Locale;

public class ServerConfigDialog {
    public static void show(Context context, Runnable onSaved) {
        SessionManager session = new SessionManager(context);
        ApiClient api = new ApiClient(context);

        View view = LayoutInflater.from(context).inflate(R.layout.dialog_server_config, null);
        TextInputEditText etUrl = view.findViewById(R.id.etServerUrl);
        TextView tvHealth = view.findViewById(R.id.tvHealthStatus);
        Button btnEmul = view.findViewById(R.id.btnPresetEmulator);
        Button btnEmul8000 = view.findViewById(R.id.btnPresetEmulator8000);
        Button btnLocal = view.findViewById(R.id.btnPresetLocal);
        Button btnAuto = view.findViewById(R.id.btnAutoDiscover);
        Button btnTest = view.findViewById(R.id.btnTestConnection);
        Button btnSave = view.findViewById(R.id.btnSaveServer);

        etUrl.setText(session.getBaseUrl());

        btnEmul.setOnClickListener(v -> etUrl.setText(SessionManager.DEFAULT_CLOUD_URL));
        btnEmul8000.setOnClickListener(v -> etUrl.setText(SessionManager.DEFAULT_EMULATOR_URL));
        btnLocal.setOnClickListener(v -> etUrl.setText(SessionManager.DEFAULT_EMULATOR_8000_URL));

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(view)
                .create();

        btnAuto.setOnClickListener(v -> {
            tvHealth.setVisibility(View.VISIBLE);
            tvHealth.setTextColor(ContextCompat.getColor(context, R.color.ink_secondary));
            tvHealth.setText("Buscando backend en :5000 y :8000...");
            api.checkHealthAndDiscover(new ApiClient.Callback<ApiClient.HealthInfo>() {
                @Override
                public void onSuccess(ApiClient.HealthInfo info) {
                    etUrl.setText(info.baseUrl);
                    tvHealth.setTextColor(ContextCompat.getColor(context, R.color.success_emerald));
                    String dbLabel = info.isPostgres ? "Supabase (PostgreSQL)" : "SQLite local (" + info.engine + ")";
                    tvHealth.setText("✓ Conectado en " + info.baseUrl + "\nBase de datos: " + dbLabel);
                }

                @Override
                public void onError(String message) {
                    tvHealth.setTextColor(ContextCompat.getColor(context, R.color.sos_red));
                    tvHealth.setText("✕ " + message);
                }
            });
        });

        btnTest.setOnClickListener(v -> {
            String raw = etUrl.getText() != null ? etUrl.getText().toString().trim() : "";
            if (raw.isEmpty()) return;
            session.setBaseUrl(raw);
            etUrl.setText(session.getBaseUrl());
            tvHealth.setVisibility(View.VISIBLE);
            tvHealth.setTextColor(ContextCompat.getColor(context, R.color.ink_secondary));
            tvHealth.setText("Probando conexión con " + session.getBaseUrl() + "...");

            api.healthCheck(new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    String engine = data.optString("engine", "db");
                    boolean isPg = engine.toLowerCase(Locale.ROOT).contains("postgres");
                    String dbLabel = isPg ? "Supabase (PostgreSQL)" : "SQLite local (" + engine + ")";
                    etUrl.setText(session.getBaseUrl());
                    tvHealth.setTextColor(ContextCompat.getColor(context, R.color.success_emerald));
                    tvHealth.setText("✓ Conectado correctamente\nBase de datos activa: " + dbLabel);
                }

                @Override
                public void onError(String message) {
                    tvHealth.setTextColor(ContextCompat.getColor(context, R.color.sos_red));
                    tvHealth.setText("✕ " + message);
                }
            });
        });

        btnSave.setOnClickListener(v -> {
            String raw = etUrl.getText() != null ? etUrl.getText().toString().trim() : "";
            if (raw.isEmpty()) {
                Toast.makeText(context, "Ingresá una URL válida", Toast.LENGTH_SHORT).show();
                return;
            }
            session.setBaseUrl(raw);
            Toast.makeText(context, "Servidor guardado: " + session.getBaseUrl(), Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            if (onSaved != null) onSaved.run();
        });

        dialog.show();
    }
}
