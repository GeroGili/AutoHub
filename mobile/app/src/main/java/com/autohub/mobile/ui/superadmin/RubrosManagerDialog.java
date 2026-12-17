package com.autohub.mobile.ui.superadmin;

import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.model.Rubro;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Super Admin dialog for managing master Rubros ("taller", "prestador", or "ambos").
 */
public class RubrosManagerDialog {
    public static void show(
            Context context,
            ApiClient api,
            int adminUserId,
            String tipoVista,
            @Nullable Runnable onChanged
    ) {
        boolean esPrestador = "prestador".equals(tipoVista);
        float d = context.getResources().getDisplayMetrics().density;

        ScrollView scroll = new ScrollView(context);
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(d, 16), dp(d, 12), dp(d, 16), dp(d, 12));

        TextView tvSubtitle = new TextView(context);
        tvSubtitle.setText(esPrestador
                ? "Catálogo administrado por Super Admin. Se selecciona antes de cargar los tipos de servicio."
                : "Catálogo maestro administrado únicamente por Super Admin. Se selecciona antes de cargar la especialidad.");
        tvSubtitle.setTextSize(12f);
        tvSubtitle.setTextColor(ContextCompat.getColor(context, R.color.ink_secondary));
        root.addView(tvSubtitle);

        TextView tvCountBadge = new TextView(context);
        tvCountBadge.setText("Cargando rubros...");
        tvCountBadge.setTextSize(11.5f);
        tvCountBadge.setTypeface(null, android.graphics.Typeface.BOLD);
        tvCountBadge.setBackgroundResource(esPrestador ? R.drawable.bg_pill_red : R.drawable.bg_pill_blue);
        tvCountBadge.setTextColor(ContextCompat.getColor(context,
                esPrestador ? R.color.sos_red_dark : R.color.brand_blue_dark));
        tvCountBadge.setPadding(dp(d, 10), dp(d, 5), dp(d, 10), dp(d, 5));
        LinearLayout.LayoutParams badgeLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        badgeLp.topMargin = dp(d, 8);
        tvCountBadge.setLayoutParams(badgeLp);
        root.addView(tvCountBadge);

        TextView tvFeedback = new TextView(context);
        tvFeedback.setTextSize(12f);
        tvFeedback.setPadding(dp(d, 10), dp(d, 8), dp(d, 10), dp(d, 8));
        tvFeedback.setVisibility(View.GONE);
        LinearLayout.LayoutParams fbLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fbLp.topMargin = dp(d, 8);
        tvFeedback.setLayoutParams(fbLp);
        root.addView(tvFeedback);

        // Form Card
        MaterialCardView formCard = new MaterialCardView(context);
        LinearLayout.LayoutParams fcLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fcLp.topMargin = dp(d, 10);
        formCard.setLayoutParams(fcLp);
        formCard.setRadius(dp(d, 12));
        formCard.setStrokeWidth(dp(d, 1));
        formCard.setStrokeColor(ContextCompat.getColor(context, R.color.border_slate));
        formCard.setCardBackgroundColor(ContextCompat.getColor(context, R.color.surface_subtle));

        LinearLayout formBody = new LinearLayout(context);
        formBody.setOrientation(LinearLayout.VERTICAL);
        formBody.setPadding(dp(d, 12), dp(d, 12), dp(d, 12), dp(d, 12));

        TextView tvFormTitle = new TextView(context);
        tvFormTitle.setText("Nuevo rubro *");
        tvFormTitle.setTextSize(12f);
        tvFormTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        tvFormTitle.setTextColor(ContextCompat.getColor(context, R.color.ink_primary));
        formBody.addView(tvFormTitle);

        EditText etNombre = new EditText(context);
        etNombre.setHint(esPrestador ? "Ej: Rescate Pesado / Flotas" : "Ej: Inyección Diesel, Detailing...");
        etNombre.setInputType(InputType.TYPE_CLASS_TEXT);
        etNombre.setTextSize(13.5f);
        formBody.addView(etNombre);

        TextView tvDescLbl = new TextView(context);
        tvDescLbl.setText("Descripción breve (opcional)");
        tvDescLbl.setTextSize(11.5f);
        tvDescLbl.setTypeface(null, android.graphics.Typeface.BOLD);
        tvDescLbl.setTextColor(ContextCompat.getColor(context, R.color.ink_secondary));
        tvDescLbl.setPadding(0, dp(d, 6), 0, 0);
        formBody.addView(tvDescLbl);

        EditText etDesc = new EditText(context);
        etDesc.setHint("Detalle de servicios cubiertos");
        etDesc.setInputType(InputType.TYPE_CLASS_TEXT);
        etDesc.setTextSize(13f);
        formBody.addView(etDesc);

        TextView tvTipoLbl = new TextView(context);
        tvTipoLbl.setText("Aplica a");
        tvTipoLbl.setTextSize(11.5f);
        tvTipoLbl.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTipoLbl.setTextColor(ContextCompat.getColor(context, R.color.ink_secondary));
        tvTipoLbl.setPadding(0, dp(d, 6), 0, dp(d, 2));
        formBody.addView(tvTipoLbl);

        String[] tipoValues = {tipoVista, "ambos"};
        String[] tipoLabels = {esPrestador ? "Solo Prestadores" : "Solo Talleres", "Talleres y Prestadores"};
        Spinner spTipo = new Spinner(context);
        ArrayAdapter<String> tipoAdapter = new ArrayAdapter<>(context,
                android.R.layout.simple_spinner_item, tipoLabels);
        tipoAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spTipo.setAdapter(tipoAdapter);
        formBody.addView(spTipo);

        LinearLayout formBtns = new LinearLayout(context);
        formBtns.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams fbRowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        fbRowLp.topMargin = dp(d, 8);
        formBtns.setLayoutParams(fbRowLp);

        MaterialButton btnSave = new MaterialButton(context);
        btnSave.setText("+ Agregar rubro");
        btnSave.setAllCaps(false);
        btnSave.setCornerRadius(dp(d, 10));
        btnSave.setBackgroundColor(ContextCompat.getColor(context,
                esPrestador ? R.color.sos_red : R.color.indigo_600));
        btnSave.setTextColor(ContextCompat.getColor(context, R.color.white));
        btnSave.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        formBtns.addView(btnSave);

        MaterialButton btnCancelEdit = new MaterialButton(context);
        btnCancelEdit.setText("Cancelar");
        btnCancelEdit.setAllCaps(false);
        btnCancelEdit.setCornerRadius(dp(d, 10));
        btnCancelEdit.setBackgroundColor(ContextCompat.getColor(context, R.color.surface_card));
        btnCancelEdit.setTextColor(ContextCompat.getColor(context, R.color.ink_secondary));
        LinearLayout.LayoutParams ceLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        ceLp.leftMargin = dp(d, 6);
        btnCancelEdit.setLayoutParams(ceLp);
        btnCancelEdit.setVisibility(View.GONE);
        formBtns.addView(btnCancelEdit);

        formBody.addView(formBtns);
        formCard.addView(formBody);
        root.addView(formCard);

        LinearLayout listContainer = new LinearLayout(context);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams lcLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lcLp.topMargin = dp(d, 12);
        listContainer.setLayoutParams(lcLp);
        root.addView(listContainer);

        scroll.addView(root);

        final Integer[] editingId = {null};
        Runnable resetForm = () -> {
            editingId[0] = null;
            tvFormTitle.setText("Nuevo rubro *");
            etNombre.setText("");
            etDesc.setText("");
            spTipo.setSelection(0);
            btnSave.setText("+ Agregar rubro");
            btnCancelEdit.setVisibility(View.GONE);
        };

        btnCancelEdit.setOnClickListener(v -> {
            tvFeedback.setVisibility(View.GONE);
            resetForm.run();
        });

        Runnable[] reloadRef = new Runnable[1];

        java.util.function.BiConsumer<Boolean, String> showMsg = (isErr, msg) -> {
            tvFeedback.setText((isErr ? "⚠ " : "✓ ") + msg);
            tvFeedback.setBackgroundResource(isErr ? R.drawable.bg_pill_red : R.drawable.bg_pill_emerald);
            tvFeedback.setTextColor(ContextCompat.getColor(context,
                    isErr ? R.color.sos_red_dark : R.color.success_emerald));
            tvFeedback.setVisibility(View.VISIBLE);
            scroll.smoothScrollTo(0, 0);
        };

        reloadRef[0] = () -> api.getRubros(false, tipoVista, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                List<Rubro> rubros = Rubro.listFromJson(data);
                int activeCount = 0;
                for (Rubro r : rubros) {
                    if (r.activo) activeCount++;
                }
                tvCountBadge.setText("Activos: " + activeCount + " / " + rubros.size());

                listContainer.removeAllViews();
                if (rubros.isEmpty()) {
                    TextView empty = new TextView(context);
                    empty.setText("Todavía no hay rubros cargados para esta categoría.");
                    empty.setTextSize(12.5f);
                    empty.setTextColor(ContextCompat.getColor(context, R.color.ink_muted));
                    empty.setPadding(dp(d, 8), dp(d, 16), dp(d, 8), dp(d, 16));
                    listContainer.addView(empty);
                    return;
                }

                for (Rubro r : rubros) {
                    MaterialCardView card = new MaterialCardView(context);
                    LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                    clp.bottomMargin = dp(d, 8);
                    card.setLayoutParams(clp);
                    card.setRadius(dp(d, 12));
                    card.setStrokeWidth(dp(d, 1));
                    card.setStrokeColor(ContextCompat.getColor(context, R.color.border_slate));
                    card.setCardBackgroundColor(ContextCompat.getColor(context,
                            r.activo ? R.color.surface_card : R.color.surface_subtle));

                    LinearLayout cBody = new LinearLayout(context);
                    cBody.setOrientation(LinearLayout.VERTICAL);
                    cBody.setPadding(dp(d, 12), dp(d, 10), dp(d, 12), dp(d, 10));

                    LinearLayout topRow = new LinearLayout(context);
                    topRow.setOrientation(LinearLayout.HORIZONTAL);
                    topRow.setGravity(Gravity.CENTER_VERTICAL);

                    TextView tvRName = new TextView(context);
                    tvRName.setText(r.nombre);
                    tvRName.setTextSize(13.5f);
                    tvRName.setTypeface(null, android.graphics.Typeface.BOLD);
                    tvRName.setTextColor(ContextCompat.getColor(context, R.color.ink_primary));
                    tvRName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                    topRow.addView(tvRName);

                    if ("ambos".equalsIgnoreCase(r.tipo)) {
                        TextView tvShared = new TextView(context);
                        tvShared.setText("Compartido");
                        tvShared.setTextSize(10f);
                        tvShared.setTypeface(null, android.graphics.Typeface.BOLD);
                        tvShared.setBackgroundResource(R.drawable.bg_pill_amber);
                        tvShared.setTextColor(ContextCompat.getColor(context, R.color.warning_amber_dark));
                        tvShared.setPadding(dp(d, 7), dp(d, 3), dp(d, 7), dp(d, 3));
                        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        slp.rightMargin = dp(d, 4);
                        tvShared.setLayoutParams(slp);
                        topRow.addView(tvShared);
                    }

                    TextView tvAct = new TextView(context);
                    tvAct.setText(r.activo ? "ACTIVO" : "INACTIVO");
                    tvAct.setTextSize(10f);
                    tvAct.setTypeface(null, android.graphics.Typeface.BOLD);
                    tvAct.setBackgroundResource(r.activo ? R.drawable.bg_pill_emerald : R.drawable.bg_pill_slate);
                    tvAct.setTextColor(ContextCompat.getColor(context,
                            r.activo ? R.color.success_emerald : R.color.ink_muted));
                    tvAct.setPadding(dp(d, 7), dp(d, 3), dp(d, 7), dp(d, 3));
                    topRow.addView(tvAct);
                    cBody.addView(topRow);

                    if (!r.descripcion.isEmpty()) {
                        TextView tvRDesc = new TextView(context);
                        tvRDesc.setText(r.descripcion);
                        tvRDesc.setTextSize(11.5f);
                        tvRDesc.setTextColor(ContextCompat.getColor(context, R.color.ink_muted));
                        tvRDesc.setPadding(0, dp(d, 3), 0, 0);
                        cBody.addView(tvRDesc);
                    }

                    String usoLbl;
                    if (esPrestador) {
                        usoLbl = r.proveedoresCount + " prestador" + (r.proveedoresCount == 1 ? "" : "es");
                    } else {
                        usoLbl = r.talleresCount + " taller" + (r.talleresCount == 1 ? "" : "es");
                    }
                    if ("ambos".equalsIgnoreCase(r.tipo)) {
                        usoLbl += " (" + r.usoCount + " total)";
                    }

                    TextView tvUso = new TextView(context);
                    tvUso.setText(usoLbl);
                    tvUso.setTextSize(11f);
                    tvUso.setTypeface(null, android.graphics.Typeface.BOLD);
                    tvUso.setTextColor(ContextCompat.getColor(context, R.color.ink_secondary));
                    tvUso.setPadding(0, dp(d, 6), 0, dp(d, 6));
                    cBody.addView(tvUso);

                    LinearLayout actRow = new LinearLayout(context);
                    actRow.setOrientation(LinearLayout.HORIZONTAL);

                    actRow.addView(actionPill(context, d, "Editar", R.color.ink_primary, R.drawable.bg_pill_slate, () -> {
                        tvFeedback.setVisibility(View.GONE);
                        editingId[0] = r.id;
                        tvFormTitle.setText("Modificar rubro *");
                        etNombre.setText(r.nombre);
                        etDesc.setText(r.descripcion);
                        spTipo.setSelection("ambos".equalsIgnoreCase(r.tipo) ? 1 : 0);
                        btnSave.setText("Guardar rubro");
                        btnCancelEdit.setVisibility(View.VISIBLE);
                        scroll.smoothScrollTo(0, 0);
                    }));

                    actRow.addView(actionPill(context, d,
                            r.activo ? "Desactivar" : "Activar",
                            r.activo ? R.color.warning_amber_dark : R.color.success_emerald,
                            r.activo ? R.drawable.bg_pill_amber : R.drawable.bg_pill_emerald,
                            () -> {
                                JSONObject b = new JSONObject();
                                try {
                                    b.put("admin_user_id", adminUserId);
                                    b.put("activo", !r.activo);
                                } catch (Exception ignored) {}
                                api.updateRubro(r.id, b, new ApiClient.Callback<JSONObject>() {
                                    @Override
                                    public void onSuccess(JSONObject res) {
                                        showMsg.accept(false, "Rubro \"" + r.nombre + "\" " + (!r.activo ? "activado" : "desactivado") + ".");
                                        reloadRef[0].run();
                                        if (onChanged != null) onChanged.run();
                                    }

                                    @Override
                                    public void onError(String message) {
                                        showMsg.accept(true, message);
                                    }
                                });
                            }));

                    boolean canDelete = r.usoCount == 0;
                    TextView btnDel = actionPill(context, d, "Eliminar",
                            canDelete ? R.color.sos_red_dark : R.color.ink_light,
                            canDelete ? R.drawable.bg_pill_red : R.drawable.bg_pill_slate,
                            () -> {
                                if (!canDelete) {
                                    showMsg.accept(true, "Tiene registros asignados; desactivalo o reasignarlos primero.");
                                    return;
                                }
                                api.deleteRubro(r.id, adminUserId, new ApiClient.Callback<JSONObject>() {
                                    @Override
                                    public void onSuccess(JSONObject res) {
                                        if (editingId[0] != null && editingId[0] == r.id) {
                                            resetForm.run();
                                        }
                                        showMsg.accept(false, "Rubro \"" + r.nombre + "\" eliminado.");
                                        reloadRef[0].run();
                                        if (onChanged != null) onChanged.run();
                                    }

                                    @Override
                                    public void onError(String message) {
                                        showMsg.accept(true, message);
                                    }
                                });
                            });
                    btnDel.setEnabled(canDelete);
                    actRow.addView(btnDel);

                    cBody.addView(actRow);
                    card.addView(cBody);
                    listContainer.addView(card);
                }
            }

            @Override
            public void onError(String message) {
                showMsg.accept(true, message);
            }
        });

        btnSave.setOnClickListener(v -> {
            tvFeedback.setVisibility(View.GONE);
            String nom = etNombre.getText().toString().trim();
            String desc = etDesc.getText().toString().trim();
            String tipoVal = tipoValues[Math.max(0, spTipo.getSelectedItemPosition())];

            if (nom.isEmpty()) {
                showMsg.accept(true, "Ingresá un nombre para el rubro.");
                return;
            }
            if (nom.length() > 100 || desc.length() > 255) {
                showMsg.accept(true, "El nombre (máx. 100) o descripción (máx. 255) supera el largo permitido.");
                return;
            }

            JSONObject body = new JSONObject();
            try {
                body.put("admin_user_id", adminUserId);
                body.put("nombre", nom);
                body.put("descripcion", desc);
                body.put("tipo", tipoVal);
                if (editingId[0] == null) {
                    body.put("activo", true);
                }
            } catch (Exception ignored) {}

            btnSave.setEnabled(false);
            ApiClient.Callback<JSONObject> cb = new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject res) {
                    btnSave.setEnabled(true);
                    String msg = res.optString("message", editingId[0] != null ? "Rubro actualizado." : "Rubro creado.");
                    resetForm.run();
                    showMsg.accept(false, msg);
                    reloadRef[0].run();
                    if (onChanged != null) onChanged.run();
                }

                @Override
                public void onError(String message) {
                    btnSave.setEnabled(true);
                    showMsg.accept(true, message);
                }
            };

            if (editingId[0] != null) {
                api.updateRubro(editingId[0], body, cb);
            } else {
                api.addRubro(body, cb);
            }
        });

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(esPrestador
                        ? "Clasificador de Rubros SOS"
                        : "Clasificador de Rubros de Talleres")
                .setView(scroll)
                .setPositiveButton("Cerrar", null)
                .create();

        dialog.show();
        reloadRef[0].run();
    }

    private static TextView actionPill(
            Context context, float d, String text, int colorRes, int bgRes, Runnable onClick
    ) {
        TextView btn = new TextView(context);
        btn.setText(text);
        btn.setTextSize(11.5f);
        btn.setTypeface(null, android.graphics.Typeface.BOLD);
        btn.setGravity(Gravity.CENTER);
        btn.setPadding(dp(d, 8), dp(d, 6), dp(d, 8), dp(d, 6));
        btn.setTextColor(ContextCompat.getColor(context, colorRes));
        btn.setBackgroundResource(bgRes);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.rightMargin = dp(d, 6);
        btn.setLayoutParams(lp);
        btn.setOnClickListener(v -> onClick.run());
        return btn;
    }

    private static int dp(float d, int v) {
        return Math.round(v * d);
    }
}
