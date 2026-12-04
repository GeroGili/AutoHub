package com.autohub.mobile.ui.propietario;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.data.UiFormatters;
import com.autohub.mobile.model.Taller;
import com.autohub.mobile.model.User;
import com.autohub.mobile.model.Vehiculo;
import com.autohub.mobile.ui.common.Refreshable;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PropietarioTalleresFragment extends Fragment implements Refreshable {
    private ApiClient api;
    private User user;
    private SwipeRefreshLayout swipe;
    private WebView webMap;
    private LinearLayout container;
    private TextInputEditText etSearch;

    private List<Taller> talleres = new ArrayList<>();
    private List<Vehiculo> vehiculos = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_propietario_talleres, container, false);
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        api = new ApiClient(requireContext());
        user = api.getSession().getUser();

        swipe = view.findViewById(R.id.swipeTalleres);
        webMap = view.findViewById(R.id.webMapTalleres);
        container = view.findViewById(R.id.containerTalleresList);
        etSearch = view.findViewById(R.id.etBuscarTaller);

        WebSettings ws = webMap.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setUserAgentString("AutoHubAndroid/1.0 (https://autohub-4fpi.vercel.app)");
        webMap.setOnTouchListener((v, event) -> {
            v.getParent().requestDisallowInterceptTouchEvent(true);
            return false;
        });

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { render(); }
            @Override public void afterTextChanged(Editable s) {}
        });

        swipe.setOnRefreshListener(this::refreshData);
        refreshData();
    }

    @Override
    public void refreshData() {
        if (!isAdded() || user == null) return;
        swipe.setRefreshing(true);

        api.getTalleres("aprobado", new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                talleres = Taller.listFromJson(data);
                render();
                updateMap();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
            }
        });

        api.getVehiculos(user.id, new ApiClient.Callback<JSONArray>() {
            @Override public void onSuccess(JSONArray data) { if (isAdded()) vehiculos = Vehiculo.listFromJson(data); }
            @Override public void onError(String message) {}
        });
    }

    private List<Taller> filtered() {
        String q = etSearch.getText() != null ? etSearch.getText().toString().trim().toLowerCase(Locale.ROOT) : "";
        if (q.isEmpty()) return talleres;
        List<Taller> out = new ArrayList<>();
        for (Taller t : talleres) {
            if (t.nombre.toLowerCase(Locale.ROOT).contains(q)
                    || t.direccion.toLowerCase(Locale.ROOT).contains(q)
                    || t.especialidad.toLowerCase(Locale.ROOT).contains(q)) {
                out.add(t);
            }
        }
        return out;
    }

    private void updateMap() {
        List<Taller> list = filtered();
        StringBuilder markersJs = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            Taller t = list.get(i);
            if (i > 0) markersJs.append(",");
            markersJs.append("{lat:").append(t.latitud)
                    .append(",lng:").append(t.longitud)
                    .append(",name:'").append(escapeJs(t.nombre))
                    .append("',dir:'").append(escapeJs(t.direccion))
                    .append("'}");
        }
        markersJs.append("]");

        String mapboxToken = "pk.eyJ1IjoiZ2Vyb2dpbGliZXJ0aSIsImEiOiJjbXgweHJlbDQwMGpwMnpvcXA1YTZpZXp2In0.Zmi6nwaJTPdv5fSceXGPPw";
        String html = "<!DOCTYPE html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'/>"
                + "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>"
                + "<style>html,body,#map{margin:0;padding:0;width:100%;height:100%;background:#f1f5f9;}</style></head><body>"
                + "<div id='map'></div><script>"
                + "var map=L.map('map').setView([-34.6037,-58.3816],11);"
                + "L.tileLayer('https://api.mapbox.com/styles/v1/mapbox/streets-v12/tiles/512/{z}/{x}/{y}@2x?access_token=" + mapboxToken + "',{tileSize:512,zoomOffset:-1,maxZoom:19,attribution:'© Mapbox © OpenStreetMap'}).addTo(map);"
                + "var pts=" + markersJs + ";"
                + "var group=[];"
                + "pts.forEach(function(p){var m=L.marker([p.lat,p.lng]).addTo(map).bindPopup('<b>'+p.name+'</b><br>'+p.dir);group.push([p.lat,p.lng]);});"
                + "if(group.length>0){map.fitBounds(group,{padding:[28,28],maxZoom:13});}"
                + "</script></body></html>";

        webMap.loadDataWithBaseURL("https://autohub-4fpi.vercel.app", html, "text/html", "UTF-8", null);
    }

    private void render() {
        container.removeAllViews();
        List<Taller> list = filtered();
        if (list.isEmpty()) {
            TextView empty = new TextView(requireContext());
            empty.setText("No encontramos talleres que coincidan con tu búsqueda.");
            empty.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            empty.setPadding(8, 24, 8, 24);
            container.addView(empty);
            return;
        }

        float d = getResources().getDisplayMetrics().density;
        int pad = (int) (14 * d);
        int gap = (int) (10 * d);

        for (Taller t : list) {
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
            tvName.setTextSize(16f);
            tvName.setTypeface(null, android.graphics.Typeface.BOLD);
            tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
            tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView tvStar = new TextView(requireContext());
            tvStar.setText("★ " + String.format(Locale.US, "%.1f", t.calificacionPromedio) + " (" + t.totalCalificaciones + ")");
            tvStar.setTextSize(12f);
            tvStar.setTypeface(null, android.graphics.Typeface.BOLD);
            tvStar.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning_amber));

            top.addView(tvName);
            top.addView(tvStar);
            col.addView(top);

            TextView tvEsp = new TextView(requireContext());
            tvEsp.setText(t.especialidad);
            tvEsp.setTextSize(12f);
            tvEsp.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_blue_dark));
            tvEsp.setPadding(0, (int) (2 * d), 0, 0);
            col.addView(tvEsp);

            TextView tvInfo = new TextView(requireContext());
            tvInfo.setText(t.direccion + "\n" + t.horarioAtencion);
            tvInfo.setTextSize(12f);
            tvInfo.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            tvInfo.setPadding(0, (int) (4 * d), 0, 0);
            col.addView(tvInfo);

            LinearLayout actions = new LinearLayout(requireContext());
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.setPadding(0, (int) (10 * d), 0, 0);

            MaterialButton btnQuote = new MaterialButton(requireContext());
            btnQuote.setText("Presupuesto");
            btnQuote.setTextSize(11f);
            LinearLayout.LayoutParams qp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            qp.rightMargin = (int) (4 * d);
            btnQuote.setLayoutParams(qp);
            btnQuote.setOnClickListener(v ->
                    PropietarioDialogs.showRequestQuote(requireContext(), user, vehiculos, talleres, t.id, null));

            MaterialButton btnMaps = new MaterialButton(requireContext(), null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btnMaps.setText("Llegar");
            btnMaps.setTextSize(11f);
            LinearLayout.LayoutParams mp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            mp.rightMargin = (int) (4 * d);
            btnMaps.setLayoutParams(mp);
            btnMaps.setOnClickListener(v -> UiFormatters.openDirections(requireContext(), t.latitud, t.longitud, t.nombre));

            MaterialButton btnCall = new MaterialButton(requireContext(), null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            btnCall.setText("Llamar");
            btnCall.setTextSize(11f);
            btnCall.setOnClickListener(v -> UiFormatters.dialPhone(requireContext(), t.telefono));

            actions.addView(btnQuote);
            actions.addView(btnMaps);
            actions.addView(btnCall);
            col.addView(actions);
            card.addView(col);
            container.addView(card);
        }
    }

    private String escapeJs(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("'", "\\'").replace("\n", " ");
    }
}
