package com.autohub.mobile.ui.propietario;

import android.app.DatePickerDialog;
import android.content.Context;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.data.UiFormatters;
import com.autohub.mobile.model.Taller;
import com.autohub.mobile.model.User;
import com.autohub.mobile.model.Vehiculo;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class PropietarioDialogs {
    private static final String[] TIPOS_SERVICIO = {
            "Cambio de Aceite y Filtros (Service General)",
            "Pastillas de Freno y Líquido DOT4",
            "Kit de Distribución y Bomba de Agua",
            "Alineación 3D, Balanceo y Rotación",
            "Bujías de Encendido y Cables",
            "Amortiguadores y Tren Delantero",
            "Batería y Sistema Eléctrico",
            "Embrague y Transmisión",
            "Carga de Aire Acondicionado y Filtro Antipolen",
            "Otro servicio personalizado..."
    };

    public static void showEditKm(Context ctx, Vehiculo v, Runnable onSuccess) {
        EditText etKm = new EditText(ctx);
        etKm.setInputType(InputType.TYPE_CLASS_NUMBER);
        etKm.setText(String.valueOf(v.kilometraje));
        int pad = dp(ctx, 20);
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setPadding(pad, dp(ctx, 8), pad, 0);
        wrap.addView(etKm, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        new MaterialAlertDialogBuilder(ctx)
                .setTitle("Actualizar kilometraje")
                .setMessage(v.getTitulo() + " (" + v.patente + ")")
                .setView(wrap)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", (d, w) -> {
                    String raw = etKm.getText().toString().trim();
                    int km = UiFormatters.parseInt(raw, -1);
                    if (km < 0) {
                        Toast.makeText(ctx, "Ingresá un kilometraje válido", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    JSONObject body = new JSONObject();
                    try { body.put("kilometraje", km); } catch (Exception ignored) {}
                    new ApiClient(ctx).updateVehiculo(v.id, body, new ApiClient.Callback<JSONObject>() {
                        @Override
                        public void onSuccess(JSONObject data) {
                            Toast.makeText(ctx, "Odómetro actualizado", Toast.LENGTH_SHORT).show();
                            if (onSuccess != null) onSuccess.run();
                        }

                        @Override
                        public void onError(String message) {
                            Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .show();
    }

    public static void showAddVehicle(Context ctx, User user, Runnable onSuccess) {
        LinearLayout form = createFormLayout(ctx);
        EditText etMarca = addField(ctx, form, "Marca (ej: Chevrolet)");
        EditText etModelo = addField(ctx, form, "Modelo (ej: Cruze Premier)");
        EditText etPatente = addField(ctx, form, "Patente / Dominio (ej: AF 123 ZZ)");
        EditText etAnio = addNumberField(ctx, form, "Año", "2021");
        EditText etKm = addNumberField(ctx, form, "Kilometraje", "45000");

        Spinner spComb = new Spinner(ctx);
        String[] combustibles = {"Nafta", "Diesel", "GNC", "Híbrido", "Eléctrico"};
        spComb.setAdapter(new ArrayAdapter<>(ctx, android.R.layout.simple_spinner_dropdown_item, combustibles));
        addLabel(ctx, form, "Combustible");
        form.addView(spComb);

        EditText etSeguro = addField(ctx, form, "Seguro / Póliza");
        etSeguro.setText("La Segunda - Todo Riesgo");
        EditText etColor = addField(ctx, form, "Color");
        etColor.setText("Blanco");

        AlertDialog dialog = new MaterialAlertDialogBuilder(ctx)
                .setTitle("Registrar vehículo")
                .setView(wrapScroll(ctx, form))
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar unidad", null)
                .create();

        dialog.setOnShowListener(dlg -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
            String marca = val(etMarca);
            String modelo = val(etModelo);
            String patente = val(etPatente).toUpperCase(Locale.ROOT);
            if (marca.isEmpty() || modelo.isEmpty() || patente.isEmpty()) {
                Toast.makeText(ctx, "Marca, modelo y patente son obligatorios", Toast.LENGTH_SHORT).show();
                return;
            }
            JSONObject body = new JSONObject();
            try {
                body.put("propietario_id", user.id);
                body.put("marca", marca);
                body.put("modelo", modelo);
                body.put("patente", patente);
                body.put("anio", parseInt(val(etAnio), 2021));
                body.put("kilometraje", parseInt(val(etKm), 0));
                body.put("combustible", combustibles[spComb.getSelectedItemPosition()]);
                body.put("poliza_seguro", val(etSeguro).isEmpty() ? "La Segunda - Todo Riesgo" : val(etSeguro));
                body.put("color", val(etColor).isEmpty() ? "Gris" : val(etColor));
            } catch (Exception ignored) {}

            btn.setEnabled(false);
            new ApiClient(ctx).addVehiculo(body, new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    dialog.dismiss();
                    Toast.makeText(ctx, "Vehículo registrado", Toast.LENGTH_SHORT).show();
                    if (onSuccess != null) onSuccess.run();
                }

                @Override
                public void onError(String message) {
                    btn.setEnabled(true);
                    Toast.makeText(ctx, message, Toast.LENGTH_LONG).show();
                }
            });
        }));
        dialog.show();
    }

    public static void showAddMaintenance(Context ctx, User user, Vehiculo v, List<Taller> talleres, Runnable onSuccess) {
        LinearLayout form = createFormLayout(ctx);

        addLabel(ctx, form, "Tipo de servicio");
        Spinner spTipo = new Spinner(ctx);
        spTipo.setAdapter(new ArrayAdapter<>(ctx, android.R.layout.simple_spinner_dropdown_item, TIPOS_SERVICIO));
        form.addView(spTipo);

        EditText etCustom = addField(ctx, form, "Especificá el servicio");
        etCustom.setVisibility(View.GONE);
        spTipo.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                etCustom.setVisibility(pos == TIPOS_SERVICIO.length - 1 ? View.VISIBLE : View.GONE);
            }

            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        EditText etKm = addNumberField(ctx, form, "Kilometraje actual", String.valueOf(v.kilometraje));
        EditText etProxKm = addNumberField(ctx, form, "Próximo service (km)", String.valueOf(v.kilometraje + 10000));
        etKm.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                int km = parseInt(s.toString(), -1);
                if (km >= 0) etProxKm.setText(String.valueOf(km + 10000));
            }
            @Override public void afterTextChanged(Editable s) {}
        });

        EditText etFecha = addField(ctx, form, "Fecha (YYYY-MM-DD)");
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        etFecha.setText(sdf.format(cal.getTime()));
        etFecha.setFocusable(false);
        etFecha.setOnClickListener(view -> new DatePickerDialog(ctx, (dp, y, m, d) -> {
            Calendar c = Calendar.getInstance();
            c.set(y, m, d);
            etFecha.setText(sdf.format(c.getTime()));
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show());

        EditText etCosto = addNumberField(ctx, form, "Costo total ($ ARS)", "");

        addLabel(ctx, form, "Taller mecánico");
        Spinner spTaller = new Spinner(ctx);
        List<String> tLabels = new ArrayList<>();
        if (talleres != null && !talleres.isEmpty()) {
            for (Taller t : talleres) tLabels.add(t.nombre);
        }
        tLabels.add("Otro taller (ingresar nombre)");
        spTaller.setAdapter(new ArrayAdapter<>(ctx, android.R.layout.simple_spinner_dropdown_item, tLabels));
        form.addView(spTaller);

        EditText etCustomTaller = addField(ctx, form, "Nombre del taller (si elegiste Otro)");
        boolean onlyOther = talleres == null || talleres.isEmpty();
        etCustomTaller.setVisibility(onlyOther ? View.VISIBLE : View.GONE);
        int otroPos = tLabels.size() - 1;
        spTaller.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                etCustomTaller.setVisibility(pos == otroPos ? View.VISIBLE : View.GONE);
            }

            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        EditText etDesc = addField(ctx, form, "Descripción / Memo del service");
        etDesc.setMinLines(3);
        etDesc.setGravity(Gravity.TOP | Gravity.START);
        etDesc.setHint("Detallá repuestos instalados, marca de aceite, observaciones...");

        AlertDialog dialog = new MaterialAlertDialogBuilder(ctx)
                .setTitle("Cargar service • " + v.patente)
                .setView(wrapScroll(ctx, form))
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Registrar service", null)
                .create();

        dialog.setOnShowListener(dlg -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
            int posTipo = spTipo.getSelectedItemPosition();
            String servicio = posTipo == TIPOS_SERVICIO.length - 1 ? val(etCustom) : TIPOS_SERVICIO[posTipo];
            if (servicio.isEmpty()) {
                Toast.makeText(ctx, "Ingresá el nombre del servicio", Toast.LENGTH_SHORT).show();
                return;
            }
            int selTallerIdx = spTaller.getSelectedItemPosition();
            boolean esOtroTaller = selTallerIdx == otroPos;
            Taller selectedTaller = (!esOtroTaller && talleres != null && selTallerIdx < talleres.size())
                    ? talleres.get(selTallerIdx) : null;
            String tallerNombre;
            if (esOtroTaller) {
                tallerNombre = val(etCustomTaller);
                if (tallerNombre.isEmpty()) {
                    Toast.makeText(ctx, "Ingresá el nombre del taller", Toast.LENGTH_SHORT).show();
                    return;
                }
            } else {
                tallerNombre = selectedTaller != null ? selectedTaller.nombre : "Taller Particular";
            }

            JSONObject body = new JSONObject();
            try {
                body.put("vehiculo_id", v.id);
                body.put("usuario_id", user.id);
                if (selectedTaller != null) body.put("taller_id", selectedTaller.id);
                body.put("taller_nombre", tallerNombre);
                body.put("tipo_servicio", servicio);
                body.put("descripcion", val(etDesc).isEmpty() ? "Realizado en " + tallerNombre : val(etDesc));
                body.put("fecha", val(etFecha));
                body.put("kilometraje", parseInt(val(etKm), v.kilometraje));
                body.put("proximo_kilometraje", parseInt(val(etProxKm), v.kilometraje + 10000));
                body.put("costo", parseDouble(val(etCosto), 0.0));
            } catch (Exception ignored) {}

            btn.setEnabled(false);
            new ApiClient(ctx).addMantenimiento(body, new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    dialog.dismiss();
                    Toast.makeText(ctx, "Service registrado en el historial", Toast.LENGTH_SHORT).show();
                    if (onSuccess != null) onSuccess.run();
                }

                @Override
                public void onError(String message) {
                    btn.setEnabled(true);
                    Toast.makeText(ctx, message, Toast.LENGTH_LONG).show();
                }
            });
        }));
        dialog.show();
    }

    private static LinearLayout createFormLayout(Context ctx) {
        LinearLayout form = new LinearLayout(ctx);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(ctx, 20);
        form.setPadding(pad, dp(ctx, 8), pad, dp(ctx, 8));
        return form;
    }

    private static View wrapScroll(Context ctx, View child) {
        android.widget.ScrollView sv = new android.widget.ScrollView(ctx);
        sv.addView(child);
        return sv;
    }

    private static void addLabel(Context ctx, LinearLayout parent, String text) {
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextSize(12f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setPadding(0, dp(ctx, 10), 0, dp(ctx, 2));
        parent.addView(tv);
    }

    private static EditText addField(Context ctx, LinearLayout parent, String hint) {
        addLabel(ctx, parent, hint);
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setTextSize(14f);
        parent.addView(et);
        return et;
    }

    private static EditText addNumberField(Context ctx, LinearLayout parent, String hint, String initial) {
        EditText et = addField(ctx, parent, hint);
        et.setInputType(InputType.TYPE_CLASS_NUMBER);
        et.setText(initial);
        return et;
    }

    private static String val(EditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

    private static int parseInt(String s, int def) {
        try { return Integer.parseInt(s); } catch (Exception e) { return def; }
    }

    private static double parseDouble(String s, double def) {
        try { return Double.parseDouble(s); } catch (Exception e) { return def; }
    }

    private static int dp(Context ctx, int value) {
        return (int) (value * ctx.getResources().getDisplayMetrics().density);
    }
}
