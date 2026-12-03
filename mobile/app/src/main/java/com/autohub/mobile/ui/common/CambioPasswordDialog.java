package com.autohub.mobile.ui.common;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONObject;

public class CambioPasswordDialog {
    public static void show(Context context, String initialEmail, Runnable onSuccess) {
        ApiClient api = new ApiClient(context);
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_cambio_password, null);

        TextView tvError = view.findViewById(R.id.tvPwdError);
        TextInputEditText etEmail = view.findViewById(R.id.etPwdEmail);
        TextInputEditText etActual = view.findViewById(R.id.etPwdActual);
        TextInputEditText etNueva = view.findViewById(R.id.etPwdNueva);
        TextInputEditText etRepetir = view.findViewById(R.id.etPwdRepetir);
        ProgressBar pbStrength = view.findViewById(R.id.pbPwdStrength);
        TextView tvStrength = view.findViewById(R.id.tvPwdStrength);
        TextView tvRules = view.findViewById(R.id.tvPwdRules);
        Button btnCancel = view.findViewById(R.id.btnPwdCancel);
        Button btnSave = view.findViewById(R.id.btnPwdSave);

        if (initialEmail != null && !initialEmail.isEmpty()) {
            etEmail.setText(initialEmail);
        }

        Runnable refreshRules = () -> {
            String act = text(etActual);
            String nue = text(etNueva);
            String rep = text(etRepetir);

            boolean lenOk = nue.length() >= 8;
            boolean diffOk = !nue.isEmpty() && !nue.equals(act);
            boolean matchOk = !rep.isEmpty() && nue.equals(rep);

            int pts = 0;
            if (lenOk) pts++;
            if (nue.length() >= 12) pts++;
            if (nue.matches(".*[A-Z].*") && nue.matches(".*[a-z].*")) pts++;
            if (nue.matches(".*\\d.*")) pts++;
            if (nue.matches(".*[^A-Za-z0-9].*")) pts++;

            if (nue.isEmpty()) {
                pbStrength.setProgress(0);
                tvStrength.setText("");
            } else if (pts <= 2) {
                pbStrength.setProgress(33);
                tvStrength.setText("Seguridad: Débil");
                tvStrength.setTextColor(ContextCompat.getColor(context, R.color.sos_red));
            } else if (pts <= 3) {
                pbStrength.setProgress(66);
                tvStrength.setText("Seguridad: Media");
                tvStrength.setTextColor(ContextCompat.getColor(context, R.color.warning_amber));
            } else {
                pbStrength.setProgress(100);
                tvStrength.setText("Seguridad: Fuerte");
                tvStrength.setTextColor(ContextCompat.getColor(context, R.color.success_emerald));
            }

            tvRules.setText((lenOk ? "✓" : "○") + " Al menos 8 caracteres\n"
                    + (diffOk ? "✓" : "○") + " Distinta de la contraseña actual\n"
                    + (matchOk ? "✓" : "○") + " Las contraseñas nuevas coinciden");
        };

        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { refreshRules.run(); }
            @Override public void afterTextChanged(Editable s) {}
        };
        etActual.addTextChangedListener(watcher);
        etNueva.addTextChangedListener(watcher);
        etRepetir.addTextChangedListener(watcher);
        refreshRules.run();

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(view)
                .create();

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnSave.setOnClickListener(v -> {
            String email = text(etEmail).trim();
            String act = text(etActual);
            String nue = text(etNueva);
            String rep = text(etRepetir);

            if (email.isEmpty() || act.isEmpty() || nue.length() < 8 || nue.equals(act) || !nue.equals(rep)) {
                tvError.setVisibility(View.VISIBLE);
                tvError.setText("Verificá los campos y que la nueva clave cumpla los 3 requisitos.");
                return;
            }
            tvError.setVisibility(View.GONE);
            btnSave.setEnabled(false);

            api.cambiarPassword(email, act, nue, new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    btnSave.setEnabled(true);
                    Toast.makeText(context, data.optString("message", "Contraseña actualizada"), Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                    if (onSuccess != null) onSuccess.run();
                }

                @Override
                public void onError(String message) {
                    btnSave.setEnabled(true);
                    tvError.setVisibility(View.VISIBLE);
                    tvError.setText(message);
                }
            });
        });

        dialog.show();
    }

    private static String text(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString() : "";
    }
}
