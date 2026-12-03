package com.autohub.mobile.ui.taller;

import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.data.UiFormatters;
import com.autohub.mobile.model.InventarioItem;
import com.autohub.mobile.model.User;
import com.autohub.mobile.ui.common.Refreshable;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class AdminInventarioFragment extends Fragment implements Refreshable {
    private static final String ARG_READ_ONLY = "read_only";

    public static AdminInventarioFragment newInstance(boolean readOnly) {
        AdminInventarioFragment f = new AdminInventarioFragment();
        Bundle b = new Bundle();
        b.putBoolean(ARG_READ_ONLY, readOnly);
        f.setArguments(b);
        return f;
    }

    private ApiClient api;
    private int tallerId;
    private boolean readOnly;
    private SwipeRefreshLayout swipe;
    private LinearLayout container;
    private List<InventarioItem> items = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list_with_header, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        readOnly = getArguments() != null && getArguments().getBoolean(ARG_READ_ONLY, false);
        api = new ApiClient(requireContext());
        User u = api.getSession().getUser();
        tallerId = (u != null && u.tallerId != null) ? u.tallerId : 1;

        swipe = view.findViewById(R.id.swipeListRoot);
        container = view.findViewById(R.id.containerListCards);
        ((TextView) view.findViewById(R.id.tvListHeaderTitle)).setText("Inventario de repuestos");
        ((TextView) view.findViewById(R.id.tvListHeaderSubtitle)).setText("Control de stock actual, precios y alertas de reposición.");

        if (!readOnly) {
            LinearLayout actions = view.findViewById(R.id.layoutHeaderActions);
            actions.setVisibility(View.VISIBLE);
            MaterialButton btnAdd = new MaterialButton(requireContext());
            btnAdd.setText("+ Nuevo repuesto");
            btnAdd.setTextSize(12f);
            btnAdd.setOnClickListener(v -> showNewRepuestoDialog());
            actions.addView(btnAdd);
        }

        swipe.setOnRefreshListener(this::refreshData);
        refreshData();
    }

    @Override
    public void refreshData() {
        if (!isAdded()) return;
        swipe.setRefreshing(true);
        api.getInventario(tallerId, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                items = InventarioItem.listFromJson(data);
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
        if (items.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("No hay repuestos cargados.");
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            empty.setPadding(8, 24, 8, 24);
            container.addView(empty);
            return;
        }

        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (14 * d);
        int gap = (int) (10 * d);

        for (InventarioItem item : items) {
            boolean bajo = item.stockActual <= item.stockMinimo;
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = gap;
            card.setLayoutParams(lp);
            card.setRadius(14 * d);
            card.setStrokeWidth((int) d);
            card.setStrokeColor(ContextCompat.getColor(requireContext(),
                    bajo ? R.color.warning_border : R.color.border_slate));
            card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_card));

            LinearLayout col = new LinearLayout(requireContext());
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(pad, pad, pad, pad);

            LinearLayout top = new LinearLayout(requireContext());
            top.setOrientation(LinearLayout.HORIZONTAL);

            TextView tvName = new TextView(requireContext());
            tvName.setText(item.nombre);
            tvName.setTextSize(15f);
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);
            tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
            tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvPrice = new TextView(requireContext());
            tvPrice.setText(UiFormatters.formatCurrency(item.precioUnitario));
            tvPrice.setTextSize(14f);
            tvPrice.setTypeface(null, android.graphics.Typeface.BOLD);
            tvPrice.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_blue_dark));

            top.addView(tvName);
            top.addView(tvPrice);
            col.addView(top);

            TextView tvMeta = new TextView(requireContext());
            tvMeta.setText("Código: " + item.codigo + " • " + item.categoria + " • Ubicación: " + item.ubicacion
                    + "\nStock actual: " + item.stockActual + " un. (Mínimo: " + item.stockMinimo + ")"
                    + (bajo ? " ⚠ REPONER" : ""));
            tvMeta.setTextSize(12f);
            tvMeta.setTextColor(ContextCompat.getColor(requireContext(),
                    bajo ? R.color.warning_amber_dark : R.color.ink_secondary));
            tvMeta.setPadding(0, (int) (4 * d), 0, 0);
            col.addView(tvMeta);

            if (!readOnly) {
                LinearLayout row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setPadding(0, (int) (8 * d), 0, 0);

                MaterialButton btnMinus = new MaterialButton(requireContext(), null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle);
                btnMinus.setText("-1 Stock");
                btnMinus.setTextSize(11f);
                LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                mp.rightMargin = (int) (6 * d);
                btnMinus.setLayoutParams(mp);
                btnMinus.setOnClickListener(v -> adjustStock(item, -1));

                MaterialButton btnPlus = new MaterialButton(requireContext());
                btnPlus.setText("+1 Stock");
                btnPlus.setTextSize(11f);
                LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                pp.leftMargin = (int) (6 * d);
                btnPlus.setLayoutParams(pp);
                btnPlus.setOnClickListener(v -> adjustStock(item, +1));

                row.addView(btnMinus);
                row.addView(btnPlus);
                col.addView(row);
            }

            card.addView(col);
            container.addView(card);
        }
    }

    private void adjustStock(InventarioItem item, int delta) {
        int next = Math.max(0, item.stockActual + delta);
        JSONObject body = new JSONObject();
        try { body.put("stock_actual", next); } catch (Exception ignored) {}
        api.updateInventario(item.id, body, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (isAdded()) refreshData();
            }

            @Override
            public void onError(String message) {
                if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showNewRepuestoDialog() {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout form = new LinearLayout(requireContext());
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding((int) (20 * d), (int) (8 * d), (int) (20 * d), (int) (8 * d));

        EditText etCodigo = new EditText(requireContext());
        etCodigo.setHint("Código (ej: REP-105)");
        EditText etNombre = new EditText(requireContext());
        etNombre.setHint("Nombre del repuesto");
        EditText etCat = new EditText(requireContext());
        etCat.setHint("Categoría");
        etCat.setText("Mantenimiento");
        EditText etStock = new EditText(requireContext());
        etStock.setHint("Stock actual");
        etStock.setInputType(InputType.TYPE_CLASS_NUMBER);
        etStock.setText("10");
        EditText etMin = new EditText(requireContext());
        etMin.setHint("Stock mínimo");
        etMin.setInputType(InputType.TYPE_CLASS_NUMBER);
        etMin.setText("4");
        EditText etPrecio = new EditText(requireContext());
        etPrecio.setHint("Precio unitario ($ ARS)");
        etPrecio.setInputType(InputType.TYPE_CLASS_NUMBER);
        etPrecio.setText("25000");
        EditText etUbic = new EditText(requireContext());
        etUbic.setHint("Ubicación");
        etUbic.setText("Estante B1");

        form.addView(etCodigo);
        form.addView(etNombre);
        form.addView(etCat);
        form.addView(etStock);
        form.addView(etMin);
        form.addView(etPrecio);
        form.addView(etUbic);

        android.widget.ScrollView sv = new android.widget.ScrollView(requireContext());
        sv.addView(form);

        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Nuevo repuesto")
                .setView(sv)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null)
                .create();

        dialog.setOnShowListener(dlg -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(btn -> {
            String nom = etNombre.getText().toString().trim();
            if (nom.isEmpty()) {
                Toast.makeText(requireContext(), "Ingresá el nombre del repuesto", Toast.LENGTH_SHORT).show();
                return;
            }
            JSONObject body = new JSONObject();
            try {
                body.put("taller_id", tallerId);
                body.put("codigo", etCodigo.getText().toString().trim());
                body.put("nombre", nom);
                body.put("categoria", etCat.getText().toString().trim());
                body.put("stock_actual", UiFormatters.parseInt(etStock.getText().toString(), 0));
                body.put("stock_minimo", UiFormatters.parseInt(etMin.getText().toString(), 5));
                body.put("precio_unitario", UiFormatters.parseDouble(etPrecio.getText().toString(), 0.0));
                body.put("ubicacion", etUbic.getText().toString().trim());
            } catch (Exception ignored) {}

            btn.setEnabled(false);
            api.addInventario(body, new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    if (!isAdded()) return;
                    dialog.dismiss();
                    Toast.makeText(requireContext(), "Repuesto agregado", Toast.LENGTH_SHORT).show();
                    refreshData();
                }

                @Override
                public void onError(String message) {
                    if (!isAdded()) return;
                    btn.setEnabled(true);
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                }
            });
        }));
        dialog.show();
    }
}
