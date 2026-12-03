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

public class ServerConfigDialog {
    public static void show(Context context, Runnable onSaved) {
        SessionManager session = new SessionManager(context);
        ApiClient api = new ApiClient(context);

        View view = LayoutInflater.from(context).inflate(R.layout.dialog_server_config, null);
        TextInputEditText etUrl = view.findViewById(R.id.etServerUrl);
        TextView tvHealth = view.findViewById(R.id.tvHealthStatus);
        Button btnEmul = view.findViewById(R.id.btnPresetEmulator);
        Button btnLocal = view.findViewById(R.id.btnPresetLocal);
        Button btnTest = view.findViewById(R.id.btnTestConnection);
        Button btnSave = view.findViewById(R.id.btnSaveServer);

        etUrl.setText(session.getBaseUrl());

        btnEmul.setOnClickListener(v -> etUrl.setText(SessionManager.DEFAULT_EMULATOR_URL));
        btnLocal.setOnClickListener(v -> etUrl.setText(SessionManager.DEFAULT_LOCALHOST_URL));

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(view)
                .create();

        btnTest.setOnClickListener(v -> {
            String url = etUrl.getText() != null ? etUrl.getText().toString().trim() : "";
            if (url.isEmpty()) return;
            session.setBaseUrl(url);
            tvHealth.setVisibility(View.VISIBLE);
            tvHealth.setTextColor(ContextCompat.getColor(context, R.color.ink_secondary));
            tvHealth.setText("Probando conexión...");

            api.healthCheck(new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    String engine = data.optString("engine", "db");
                    tvHealth.setTextColor(ContextCompat.getColor(context, R.color.success_emerald));
                    tvHealth.setText("✓ Conectado correctamente (motor: " + engine + ")");
                }

                @Override
                public void onError(String message) {
                    tvHealth.setTextColor(ContextCompat.getColor(context, R.color.sos_red));
                    tvHealth.setText("✕ " + message);
                }
            });
        });

        btnSave.setOnClickListener(v -> {
            String url = etUrl.getText() != null ? etUrl.getText().toString().trim() : "";
            if (url.isEmpty()) {
                Toast.makeText(context, "Ingresá una URL válida", Toast.LENGTH_SHORT).show();
                return;
            }
            session.setBaseUrl(url);
            Toast.makeText(context, "Servidor guardado: " + session.getBaseUrl(), Toast.LENGTH_SHORT).show();
            dialog.dismiss();
            if (onSaved != null) onSaved.run();
        });

        dialog.show();
    }
}
