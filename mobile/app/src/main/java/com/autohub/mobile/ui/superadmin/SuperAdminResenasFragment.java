package com.autohub.mobile.ui.superadmin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import com.autohub.mobile.model.Calificacion;
import com.autohub.mobile.ui.common.Refreshable;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class SuperAdminResenasFragment extends Fragment implements Refreshable {
    private ApiClient api;
    private SwipeRefreshLayout swipe;
    private LinearLayout container;
    private List<Calificacion> list = new ArrayList<>();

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
        ((TextView) view.findViewById(R.id.tvListHeaderTitle)).setText("Auditoría de reseñas");
        ((TextView) view.findViewById(R.id.tvListHeaderSubtitle)).setText("Moderación de calificaciones sobre talleres y auxilio vial.");

        swipe.setOnRefreshListener(this::refreshData);
        refreshData();
    }

    @Override
    public void refreshData() {
        if (!isAdded()) return;
        swipe.setRefreshing(true);
        api.getCalificaciones(null, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                list = Calificacion.listFromJson(data);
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
        if (list.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("No hay calificaciones registradas.");
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            empty.setPadding(8, 24, 8, 24);
            container.addView(empty);
            return;
        }

        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (14 * d);
        int gap = (int) (10 * d);

        for (Calificacion c : list) {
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
            TextView tvAutor = new TextView(requireContext());
            tvAutor.setText(c.usuarioNombre);
            tvAutor.setTextSize(14f);
            tvAutor.setTypeface(null, android.graphics.Typeface.BOLD);
            tvAutor.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
            tvAutor.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            StringBuilder stars = new StringBuilder();
            for (int i = 0; i < c.puntuacion; i++) stars.append("★");
            TextView tvStars = new TextView(requireContext());
            tvStars.setText(stars.toString());
            tvStars.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning_amber));

            top.addView(tvAutor);
            top.addView(tvStars);
            col.addView(top);

            TextView tvDest = new TextView(requireContext());
            tvDest.setText("Destino: " + c.destinoNombre + " (" + c.tipoEntidad + ") • " + c.fecha);
            tvDest.setTextSize(11f);
            tvDest.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_blue));
            col.addView(tvDest);

            TextView tvCom = new TextView(requireContext());
            tvCom.setText("\"" + c.comentario + "\"");
            tvCom.setTextSize(13f);
            tvCom.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            tvCom.setPadding(0, (int) (6 * d), 0, (int) (8 * d));
            col.addView(tvCom);

            MaterialButton btnMod = new MaterialButton(requireContext());
            btnMod.setText(c.moderado ? "✓ Aprobado (tocar para pasar a pendiente)" : "⏳ Pendiente (tocar para aprobar)");
            btnMod.setTextSize(11f);
            btnMod.setBackgroundTintList(ContextCompat.getColorStateList(requireContext(),
                    c.moderado ? R.color.success_emerald : R.color.warning_amber));
            btnMod.setOnClickListener(v -> api.moderarCalificacion(c.id, !c.moderado, new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    if (!isAdded()) return;
                    refreshData();
                }

                @Override
                public void onError(String message) {
                    if (!isAdded()) return;
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                }
            }));
            col.addView(btnMod);

            card.addView(col);
            container.addView(card);
        }
    }
}
