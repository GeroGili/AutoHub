package com.autohub.mobile.ui.superadmin;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.model.Taller;
import com.autohub.mobile.ui.common.Refreshable;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SuperAdminTalleresFragment extends Fragment implements Refreshable {
    private ApiClient api;
    private SwipeRefreshLayout swipe;
    private LinearLayout container;
    private List<Taller> talleres = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list_with_header, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        api = new ApiClient(requireContext());

        swipe = view.findViewById(R.id.swipeListRoot);
        container = view.findViewById(R.id.containerListCards);
        ((TextView) view.findViewById(R.id.tvListHeaderTitle)).setText("Gestión de talleres");
        ((TextView) view.findViewById(R.id.tvListHeaderSubtitle)).setText("Habilitación, edición y alta de talleres con administrador.");

        LinearLayout actions = view.findViewById(R.id.layoutHeaderActions);
        actions.setVisibility(View.VISIBLE);
        MaterialButton btnNew = new MaterialButton(requireContext());
        btnNew.setText("+ Nuevo taller y admin");
        btnNew.setTextSize(12f);
        btnNew.setOnClickListener(v -> showTallerDialog(null));
        actions.addView(btnNew);

        swipe.setOnRefreshListener(this::refreshData);
        refreshData();
    }

    @Override
    public void refreshData() {
        if (!isAdded()) return;
        swipe.setRefreshing(true);
        api.getTalleres(null, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                talleres = Taller.listFromJson(data);
                render();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
            }
        });
    }

    private void render() {
        container.removeAllViews();
        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (14 * d);
        int gap = (int) (10 * d);

        for (Taller t : talleres) {
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            card.setLayoutParams(lp);
            card.setRadius(14 * d);
            card.setStrokeWidth((int) d);
            card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.border_slate));
            card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_card));

            LinearLayout col = new LinearLayout(requireContext());
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(pad, pad, pad, pad);

            LinearLayout top = new LinearLayout(requireContext());
            top.setOrientation(LinearLayout.HORIZONTAL);
            TextView tvName = new TextView(requireContext());
            tvName.setText(t.nombre);
            tvName.setTextSize(15f);
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);
            tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
            tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvEst = new TextView(requireContext());
            tvEst.setText(t.estado.toUpperCase());
            tvEst.setTextSize(11f);
            tvEst.setTypeface(null, android.graphics.Typeface.BOLD);
            int cRes = "aprobado".equals(t.estado) ? R.color.success_emerald
                    : "pendiente".equals(t.estado) ? R.color.warning_amber : R.color.sos_red;
            tvEst.setTextColor(ContextCompat.getColor(requireContext(), cRes));

            top.addView(tvName);
            top.addView(tvEst);
            col.addView(top);

            String adminTxt = t.adminUsuario != null
                    ? t.adminUsuario.nombreCompleto + " (@" + t.adminUsuario.username + ")"
                    : "Sin admin asignado";
            TextView tvInfo = new TextView(requireContext());
            tvInfo.setText(t.especialidad + "\n" + t.direccion + " • CUIT: " + (t.cuit.isEmpty() ? "N/A" : t.cuit)
                    + "\nAdmin: " + adminTxt + " • ★ " + String.format(Locale.US, "%.1f", t.calificacionPromedio));
            tvInfo.setTextSize(12f);
            tvInfo.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            tvInfo.setPadding(0, (int) (4 * d), 0, 0);
            col.addView(tvInfo);

            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(0, (int) (10 * d), 0, 0);

            if (!"aprobado".equals(t.estado)) {
                MaterialButton btnAprobar = new MaterialButton(requireContext());
                btnAprobar.setText("Aprobar");
                btnAprobar.setTextSize(11f);
                btnAprobar.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(), R.color.success_emerald));
                LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                ap.rightMargin = (int) (4 * d);
                btnAprobar.setLayoutParams(ap);
                btnAprobar.setOnClickListener(v -> updateEstado(t.id, "aprobado"));
                row.addView(btnAprobar);
            }
            if (!"suspendido".equals(t.estado)) {
                MaterialButton btnSusp = new MaterialButton(requireContext(), null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle);
                btnSusp.setText("Suspender");
                btnSusp.setTextSize(11f);
                btnSusp.setTextColor(ContextCompat.getColor(requireContext(), R.color.sos_red));
                LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                sp.rightMargin = (int) (4 * d);
                btnSusp.setLayoutParams(sp);
                btnSusp.setOnClickListener(v -> updateEstado(t.id, "suspendido"));
                row.addView(btnSusp);
            }

            MaterialButton btnEdit = new MaterialButton(requireContext(), null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btnEdit.setText("Modificar");
            btnEdit.setTextSize(11f);
            btnEdit.setOnClickListener(v -> showTallerDialog(t));
            row.addView(btnEdit);

            col.addView(row);
            card.addView(col);
            container.addView(card);
        }
    }

    private void updateEstado(int id, String estado) {
        JSONObject body = new JSONObject();
        try { body.put("estado", estado); } catch (Exception ignored) {}
        api.updateTaller(id, body, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), "Taller actualizado a " + estado, Toast.LENGTH_SHORT).show();
                refreshData();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showTallerDialog(Taller editar) {
        boolean esEdicion = editar != null;
        float d = getResources().getDisplayMetrics().density;
        LinearLayout form = new LinearLayout(requireContext());
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding((int) (20 * d), (int) (8 * d), (int) (20 * d), (int) (8 * d));

        EditText etNombre = addInput(form, "Nombre del taller", esEdicion ? editar.nombre : "");
        EditText etDir = addInput(form, "Dirección", esEdicion ? editar.direccion : "");
        EditText etTel = addInput(form, "Teléfono", esEdicion ? editar.telefono : "");
        EditText etEmail = addInput(form, "Email del taller", esEdicion ? editar.email : "");
        EditText etCuit = addInput(form, "CUIT", esEdicion ? editar.cuit : "");
        EditText etEsp = addInput(form, "Especialidad", esEdicion ? editar.especialidad : "Mecánica Integral");

        Spinner spEstado = new Spinner(requireContext());
        String[] estados = {"aprobado", "pendiente", "suspendido"};
        spEstado.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, estados));
        if (esEdicion) {
            for (int i = 0; i < estados.length; i++) if (estados[i].equals(editar.estado)) spEstado.setSelection(i);
        }
        form.addView(spEstado);

        EditText etAdminNom = addInput(form, "Nombre admin del taller",
                esEdicion && editar.adminUsuario != null ? editar.adminUsuario.nombreCompleto : "");
        EditText etAdminUser = addInput(form, "Usuario admin",
                esEdicion && editar.adminUsuario != null ? editar.adminUsuario.username : "");
        EditText etAdminEmail = addInput(form, "Email admin",
                esEdicion && editar.adminUsuario != null ? editar.adminUsuario.email : "");
        EditText etAdminPass = addInput(form, esEdicion ? "Nueva clave admin (opcional)" : "Clave admin (mín. 6)",
                esEdicion ? "" : "autohub123");

        android.widget.ScrollView sv = new android.widget.ScrollView(requireContext());
        sv.addView(form);

        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(esEdicion ? "Modificar taller" : "Nuevo taller y admin")
                .setView(sv)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null)
                .create();

        dialog.setOnShowListener(dlg -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
            JSONObject adminObj = new JSONObject();
            try {
                adminObj.put("nombre_completo", etAdminNom.getText().toString().trim());
                adminObj.put("username", etAdminUser.getText().toString().trim());
                adminObj.put("email", etAdminEmail.getText().toString().trim());
                adminObj.put("telefono", etTel.getText().toString().trim());
                String pwd = etAdminPass.getText().toString();
                if (!pwd.isEmpty()) adminObj.put("password", pwd);
            } catch (Exception ignored) {}

            JSONObject body = new JSONObject();
            try {
                body.put("nombre", etNombre.getText().toString().trim());
                body.put("direccion", etDir.getText().toString().trim());
                body.put("telefono", etTel.getText().toString().trim());
                body.put("email", etEmail.getText().toString().trim());
                body.put("cuit", etCuit.getText().toString().trim());
                body.put("especialidad", etEsp.getText().toString().trim());
                body.put("estado", estados[spEstado.getSelectedItemPosition()]);
                body.put("admin_usuario", adminObj);
            } catch (Exception ignored) {}

            btn.setEnabled(false);
            ApiClient.Callback<JSONObject> cb = new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    if (!isAdded()) return;
                    dialog.dismiss();
                    Toast.makeText(requireContext(), data.optString("message", "Guardado"), Toast.LENGTH_SHORT).show();
                    refreshData();
                }

                @Override
                public void onError(String message) {
                    if (!isAdded()) return;
                    btn.setEnabled(true);
                    Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                }
            };
            if (esEdicion) api.updateTaller(editar.id, body, cb);
            else api.addTaller(body, cb);
        }));
        dialog.show();
    }

    private EditText addInput(LinearLayout parent, String hint, String initial) {
        EditText et = new EditText(requireContext());
        et.setHint(hint);
        et.setText(initial);
        et.setInputType(InputType.TYPE_CLASS_TEXT);
        parent.addView(et);
        return et;
    }
}
