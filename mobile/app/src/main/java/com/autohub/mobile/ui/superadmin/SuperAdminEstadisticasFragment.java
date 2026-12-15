package com.autohub.mobile.ui.superadmin;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import com.autohub.mobile.model.DashboardStats;
import com.autohub.mobile.model.User;
import com.autohub.mobile.ui.common.Refreshable;
import com.google.android.material.card.MaterialCardView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class SuperAdminEstadisticasFragment extends Fragment implements Refreshable {
    private ApiClient api;
    private User user;

    private SwipeRefreshLayout swipe;
    private TextView tvError;
    private TextView tvMonthLabel;
    private LinearLayout container;

    private int filterYear;
    private int filterMonth; // 1..12

    private DashboardStats stats;
    private JSONObject suscripcionesUso;
    private boolean pendingStats;
    private boolean pendingUso;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list_with_header, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        api = new ApiClient(requireContext());
        user = api.getSession().getUser();

        Calendar cal = Calendar.getInstance();
        filterYear = cal.get(Calendar.YEAR);
        filterMonth = cal.get(Calendar.MONTH) + 1;

        swipe = view.findViewById(R.id.swipeListRoot);
        TextView tvTitle = view.findViewById(R.id.tvListHeaderTitle);
        TextView tvSubtitle = view.findViewById(R.id.tvListHeaderSubtitle);
        tvError = view.findViewById(R.id.tvListError);
        container = view.findViewById(R.id.containerListCards);
        LinearLayout actions = view.findViewById(R.id.layoutHeaderActions);

        tvTitle.setText("Estadísticas de la Red");
        tvSubtitle.setText("KPIs operativos, consumo mensual, suscripciones y facturación estimada.");

        actions.setVisibility(View.VISIBLE);
        actions.setGravity(Gravity.CENTER_VERTICAL);

        TextView btnPrev = monthArrowBtn("< Anterior");
        tvMonthLabel = new TextView(requireContext());
        tvMonthLabel.setText(currentMesStr());
        tvMonthLabel.setTextSize(14f);
        tvMonthLabel.setTypeface(null, android.graphics.Typeface.BOLD);
        tvMonthLabel.setGravity(Gravity.CENTER);
        tvMonthLabel.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        tvMonthLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView btnNext = monthArrowBtn("Siguiente >");

        btnPrev.setOnClickListener(v -> shiftMonth(-1));
        btnNext.setOnClickListener(v -> shiftMonth(1));

        actions.addView(btnPrev);
        actions.addView(tvMonthLabel);
        actions.addView(btnNext);

        swipe.setOnRefreshListener(this::loadAll);
        loadAll();
    }

    private TextView monthArrowBtn(String text) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextSize(12f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_blue_dark));
        tv.setBackgroundResource(R.drawable.bg_pill_blue);
        tv.setPadding(dp(12), dp(7), dp(12), dp(7));
        return tv;
    }

    private void shiftMonth(int delta) {
        int totalMonths = filterYear * 12 + (filterMonth - 1) + delta;
        filterYear = totalMonths / 12;
        filterMonth = (totalMonths % 12) + 1;
        tvMonthLabel.setText(currentMesStr());
        loadAll();
    }

    private String currentMesStr() {
        return String.format(Locale.US, "%04d-%02d", filterYear, filterMonth);
    }

    @Override
    public void refreshData() {
        loadAll();
    }

    private void loadAll() {
        if (!isAdded()) return;
        swipe.setRefreshing(true);
        tvError.setVisibility(View.GONE);
        pendingStats = true;
        pendingUso = user != null && user.id > 0;

        api.getStats(new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (!isAdded()) return;
                stats = DashboardStats.fromJson(data);
                pendingStats = false;
                finishLoad();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                pendingStats = false;
                showErr(message);
                finishLoad();
            }
        });

        if (pendingUso) {
            api.getSuperAdminUsoSuscripciones(user.id, currentMesStr(), new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    if (!isAdded()) return;
                    suscripcionesUso = data;
                    pendingUso = false;
                    finishLoad();
                }

                @Override
                public void onError(String message) {
                    if (!isAdded()) return;
                    pendingUso = false;
                    showErr(message);
                    finishLoad();
                }
            });
        }
    }

    private void showErr(String msg) {
        if (msg == null || msg.isEmpty()) return;
        tvError.setText(msg);
        tvError.setVisibility(View.VISIBLE);
    }

    private void finishLoad() {
        if (pendingStats || pendingUso || !isAdded()) return;
        swipe.setRefreshing(false);
        render();
    }

    private void render() {
        if (!isAdded()) return;
        container.removeAllViews();

        if (stats != null) {
            container.addView(sectionTitle("KPIs Operativos Globales"));

            LinearLayout row1 = twoColRow(
                    kpiCard("Vehículos Activos", String.valueOf(stats.totalVehiculos),
                            "Trazabilidad online", R.color.success_emerald),
                    kpiCard("Red de Talleres", String.valueOf(stats.totalTalleres),
                            stats.talleresPendientes + " pendiente(s) aprob.", R.color.warning_amber_dark));
            container.addView(row1);

            LinearLayout row2 = twoColRow(
                    kpiCard("Órdenes de Trabajo", String.valueOf(stats.totalOrdenes),
                            stats.ordenesActivas + " en reparación", R.color.brand_blue_dark),
                    kpiCard("Auxilios SOS Totales", String.valueOf(stats.totalAsistencias),
                            stats.asistenciasActivas + " emergencia(s) activa(s)", R.color.sos_red_dark));
            container.addView(row2);

            MaterialCardView extraCard = styledCard();
            LinearLayout extraBody = new LinearLayout(requireContext());
            extraBody.setOrientation(LinearLayout.HORIZONTAL);
            extraBody.setPadding(dp(14), dp(12), dp(14), dp(12));
            extraBody.addView(miniStat("Usuarios totales", String.valueOf(stats.totalUsuarios)));
            extraBody.addView(miniStat("Repuestos red", String.valueOf(stats.totalRepuestos)));
            extraBody.addView(miniStat("Stock bajo", String.valueOf(stats.repuestosBajoStock)));
            extraCard.addView(extraBody);
            container.addView(extraCard);
        }

        if (suscripcionesUso != null) {
            JSONObject resumen = suscripcionesUso.optJSONObject("resumen");
            String mes = UiFormatters.safeStr(suscripcionesUso, "mes", currentMesStr());
            if (resumen != null) {
                renderSuscripcionesSection(resumen, mes);
            }
        }
    }

    private void renderSuscripcionesSection(JSONObject resumen, String mes) {
        int totalUsers = resumen.optInt("total_usuarios", 0);
        int totalEventos = resumen.optInt("total_eventos_mes", 0);
        int alLimite = resumen.optInt("al_limite", 0);
        int cercaLimite = resumen.optInt("cerca_limite", 0);
        int excSos = resumen.optInt("con_excedente_sos", 0);
        double mrrTotal = resumen.optDouble("mrr_total", 0.0);

        container.addView(sectionTitle("Suscripciones y Consumo (" + mes + ")"));

        // Highlights MRR + Eventos
        MaterialCardView mrrCard = styledCard();
        LinearLayout mrrBody = new LinearLayout(requireContext());
        mrrBody.setOrientation(LinearLayout.VERTICAL);
        mrrBody.setPadding(dp(14), dp(14), dp(14), dp(14));

        LinearLayout mrrTop = new LinearLayout(requireContext());
        mrrTop.setOrientation(LinearLayout.HORIZONTAL);
        mrrTop.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout mrrLeft = new LinearLayout(requireContext());
        mrrLeft.setOrientation(LinearLayout.VERTICAL);
        mrrLeft.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView tvMrrLbl = new TextView(requireContext());
        tvMrrLbl.setText("FACTURACIÓN MENSUAL EST. (MRR)");
        tvMrrLbl.setTextSize(10.5f);
        tvMrrLbl.setTypeface(null, android.graphics.Typeface.BOLD);
        tvMrrLbl.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
        TextView tvMrrVal = new TextView(requireContext());
        tvMrrVal.setText(UiFormatters.formatCurrency(mrrTotal) + " ARS");
        tvMrrVal.setTextSize(22f);
        tvMrrVal.setTypeface(null, android.graphics.Typeface.BOLD);
        tvMrrVal.setTextColor(ContextCompat.getColor(requireContext(), R.color.success_emerald));
        mrrLeft.addView(tvMrrLbl);
        mrrLeft.addView(tvMrrVal);
        mrrTop.addView(mrrLeft);

        TextView tvTotUsers = new TextView(requireContext());
        tvTotUsers.setText(totalUsers + " cuentas");
        tvTotUsers.setTextSize(12f);
        tvTotUsers.setTypeface(null, android.graphics.Typeface.BOLD);
        tvTotUsers.setBackgroundResource(R.drawable.bg_pill_blue);
        tvTotUsers.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_blue_dark));
        tvTotUsers.setPadding(dp(10), dp(6), dp(10), dp(6));
        mrrTop.addView(tvTotUsers);
        mrrBody.addView(mrrTop);

        TextView tvUsoLine = new TextView(requireContext());
        tvUsoLine.setText("Eventos del mes: " + totalEventos
                + "  •  Al límite / cerca: " + alLimite + " / " + cercaLimite
                + "  •  Excedentes SOS: " + excSos);
        tvUsoLine.setTextSize(11.5f);
        tvUsoLine.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
        tvUsoLine.setPadding(0, dp(8), 0, 0);
        mrrBody.addView(tvUsoLine);
        mrrCard.addView(mrrBody);
        container.addView(mrrCard);

        // 4 Radial Gauges (matching SuscripcionesTablero.jsx)
        JSONObject porPlan = resumen.optJSONObject("por_plan");
        int countFree = porPlan != null ? porPlan.optInt("propietario_free", 0) : 0;
        int countPropPagos = porPlan != null
                ? porPlan.optInt("propietario_basico", 0)
                + porPlan.optInt("propietario_premium", 0)
                + porPlan.optInt("propietario_full", 0)
                : 0;
        int countPrest = porPlan != null
                ? porPlan.optInt("prestador_basico", 0) + porPlan.optInt("prestador_full", 0)
                : 0;
        int countTop = porPlan != null
                ? porPlan.optInt("propietario_full", 0)
                + porPlan.optInt("prestador_full", 0)
                + porPlan.optInt("enterprise", 0)
                : 0;

        container.addView(twoColRow(
                gaugeCard("Propietarios Free", countFree, totalUsers, Color.parseColor("#0D9488")),
                gaugeCard("Propietarios Pagos", countPropPagos, totalUsers, Color.parseColor("#0891B2"))));
        container.addView(twoColRow(
                gaugeCard("Prestadores B2B", countPrest, totalUsers, Color.parseColor("#0284C7")),
                gaugeCard("Planes Full / Ent.", countTop, totalUsers, Color.parseColor("#0F766E"))));

        // Monthly series charts
        JSONArray serieArr = resumen.optJSONArray("serie_mensual");
        List<MonthPoint> serie = parseSerie(serieArr);
        if (!serie.isEmpty()) {
            // Chart 1: Stacked Activity
            MaterialCardView c1 = styledCard();
            LinearLayout b1 = new LinearLayout(requireContext());
            b1.setOrientation(LinearLayout.VERTICAL);
            b1.setPadding(dp(14), dp(14), dp(14), dp(14));
            b1.addView(chartHeader("Actividad y Eventos Mensuales", "Últimos 6 meses • Corte: " + mes));
            StackedActivityChartView chart1 = new StackedActivityChartView(requireContext(), serie);
            chart1.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(165)));
            b1.addView(chart1);
            b1.addView(legendRow(new String[][]{
                    {"#0C2D57", "Presupuestos"},
                    {"#0284C7", "Auxilios SOS"},
                    {"#06B6D4", "Nuevas cuentas"}
            }));
            c1.addView(b1);
            container.addView(c1);

            // Chart 2: Growth Line
            double avg = 0;
            for (MonthPoint p : serie) avg += (p.altas + p.pagos);
            avg = avg / serie.size();

            MaterialCardView c2 = styledCard();
            LinearLayout b2 = new LinearLayout(requireContext());
            b2.setOrientation(LinearLayout.VERTICAL);
            b2.setPadding(dp(14), dp(14), dp(14), dp(14));
            b2.addView(chartHeader("Altas de Usuarios y Pagos Aprobados",
                    String.format(Locale.US, "Crecimiento mensual • Promedio: %.1f/mes", avg)));
            GrowthLineChartView chart2 = new GrowthLineChartView(requireContext(), serie, avg);
            chart2.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(155)));
            b2.addView(chart2);
            b2.addView(legendRow(new String[][]{
                    {"#84A92C", "Altas + Upgrades"},
                    {"#475569", String.format(Locale.US, "Promedio (%.1f/mes)", avg)}
            }));
            c2.addView(b2);
            container.addView(c2);
        }

        // Breakdown by subscription class
        JSONArray clases = resumen.optJSONArray("por_clase");
        if (clases != null && clases.length() > 0) {
            MaterialCardView classCard = styledCard();
            LinearLayout cb = new LinearLayout(requireContext());
            cb.setOrientation(LinearLayout.VERTICAL);
            cb.setPadding(dp(14), dp(14), dp(14), dp(14));
            cb.addView(chartHeader("Suscripciones por Clase", "Distribución por categoría (" + mes + ")"));

            for (int i = 0; i < clases.length(); i++) {
                JSONObject c = clases.optJSONObject(i);
                if (c == null) continue;
                String etiqueta = UiFormatters.safeStr(c, "etiqueta", "");
                String publico = UiFormatters.safeStr(c, "publico", "propietario");
                int cantidad = c.optInt("cantidad", 0);
                int pct = c.optInt("porcentaje", 0);
                double mrrEst = c.optDouble("mrr_estimado", 0);

                LinearLayout row = new LinearLayout(requireContext());
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(8), dp(8), dp(8), dp(8));
                if (i % 2 == 0) {
                    row.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_subtle));
                }

                View bar = new View(requireContext());
                LinearLayout.LayoutParams barLp = new LinearLayout.LayoutParams(dp(4), dp(22));
                barLp.rightMargin = dp(8);
                bar.setLayoutParams(barLp);
                if ("prestador".equals(publico)) bar.setBackgroundColor(Color.parseColor("#0284C7"));
                else if ("enterprise".equals(publico)) bar.setBackgroundColor(Color.parseColor("#0F2C59"));
                else bar.setBackgroundColor(Color.parseColor("#06B6D4"));
                row.addView(bar);

                LinearLayout leftCol = new LinearLayout(requireContext());
                leftCol.setOrientation(LinearLayout.VERTICAL);
                leftCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                TextView tvName = new TextView(requireContext());
                tvName.setText(etiqueta);
                tvName.setTextSize(12.5f);
                tvName.setTypeface(null, android.graphics.Typeface.BOLD);
                tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
                leftCol.addView(tvName);
                if (mrrEst > 0) {
                    TextView tvSub = new TextView(requireContext());
                    tvSub.setText("Est. " + UiFormatters.formatCurrency(mrrEst) + "/mes");
                    tvSub.setTextSize(10.5f);
                    tvSub.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
                    leftCol.addView(tvSub);
                }
                row.addView(leftCol);

                TextView tvPct = new TextView(requireContext());
                tvPct.setText(pct + "%");
                tvPct.setTextSize(11.5f);
                tvPct.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
                tvPct.setPadding(dp(8), 0, dp(10), 0);
                row.addView(tvPct);

                TextView tvQty = new TextView(requireContext());
                tvQty.setText(cantidad + (cantidad == 1 ? " cuenta" : " cuentas"));
                tvQty.setTextSize(12.5f);
                tvQty.setTypeface(null, android.graphics.Typeface.BOLD);
                tvQty.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
                row.addView(tvQty);

                cb.addView(row);
            }

            classCard.addView(cb);
            container.addView(classCard);
        }
    }

    private View sectionTitle(String text) {
        TextView tv = new TextView(requireContext());
        tv.setText(text);
        tv.setTextSize(14f);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        tv.setPadding(0, dp(8), 0, dp(8));
        return tv;
    }

    private LinearLayout twoColRow(View left, View right) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = dp(8);
        left.setLayoutParams(lp1);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        right.setLayoutParams(lp2);
        row.addView(left);
        row.addView(right);
        LinearLayout.LayoutParams rowLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rowLp.bottomMargin = dp(8);
        row.setLayoutParams(rowLp);
        return row;
    }

    private MaterialCardView styledCard() {
        MaterialCardView card = new MaterialCardView(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        card.setLayoutParams(lp);
        card.setRadius(dp(14));
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.border_slate));
        card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_card));
        return card;
    }

    private View kpiCard(String label, String value, String sub, int accentColorRes) {
        MaterialCardView card = new MaterialCardView(requireContext());
        card.setRadius(dp(14));
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.border_slate));
        card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_card));

        LinearLayout body = new LinearLayout(requireContext());
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(12), dp(12), dp(12), dp(12));

        TextView tvLbl = new TextView(requireContext());
        tvLbl.setText(label.toUpperCase(Locale.ROOT));
        tvLbl.setTextSize(10f);
        tvLbl.setTypeface(null, android.graphics.Typeface.BOLD);
        tvLbl.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));

        TextView tvVal = new TextView(requireContext());
        tvVal.setText(value);
        tvVal.setTextSize(24f);
        tvVal.setTypeface(null, android.graphics.Typeface.BOLD);
        tvVal.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        tvVal.setPadding(0, dp(4), 0, dp(2));

        TextView tvSub = new TextView(requireContext());
        tvSub.setText(sub);
        tvSub.setTextSize(11f);
        tvSub.setTypeface(null, android.graphics.Typeface.BOLD);
        tvSub.setTextColor(ContextCompat.getColor(requireContext(), accentColorRes));

        body.addView(tvLbl);
        body.addView(tvVal);
        body.addView(tvSub);
        card.addView(body);
        return card;
    }

    private View miniStat(String label, String value) {
        LinearLayout col = new LinearLayout(requireContext());
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView tvVal = new TextView(requireContext());
        tvVal.setText(value);
        tvVal.setTextSize(16f);
        tvVal.setTypeface(null, android.graphics.Typeface.BOLD);
        tvVal.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));

        TextView tvLbl = new TextView(requireContext());
        tvLbl.setText(label);
        tvLbl.setTextSize(11f);
        tvLbl.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));

        col.addView(tvVal);
        col.addView(tvLbl);
        return col;
    }

    private View gaugeCard(String label, int count, int total, int accentColor) {
        int pct = total > 0 ? Math.round((count * 100f) / total) : 0;
        MaterialCardView card = new MaterialCardView(requireContext());
        card.setRadius(dp(14));
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.border_slate));
        card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_card));

        LinearLayout body = new LinearLayout(requireContext());
        body.setOrientation(LinearLayout.VERTICAL);
        body.setGravity(Gravity.CENTER_HORIZONTAL);
        body.setPadding(dp(10), dp(12), dp(10), dp(12));

        TextView tvLbl = new TextView(requireContext());
        tvLbl.setText(label.toUpperCase(Locale.ROOT));
        tvLbl.setTextSize(10f);
        tvLbl.setTypeface(null, android.graphics.Typeface.BOLD);
        tvLbl.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        tvLbl.setGravity(Gravity.CENTER);
        body.addView(tvLbl);

        GaugeArcView arc = new GaugeArcView(requireContext(), pct, accentColor);
        arc.setLayoutParams(new LinearLayout.LayoutParams(dp(96), dp(82)));
        body.addView(arc);

        TextView tvCnt = new TextView(requireContext());
        tvCnt.setText(count + " de " + total + " cuentas");
        tvCnt.setTextSize(11f);
        tvCnt.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
        body.addView(tvCnt);

        card.addView(body);
        return card;
    }

    private View chartHeader(String title, String sub) {
        LinearLayout header = new LinearLayout(requireContext());
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(0, 0, 0, dp(8));

        TextView tvT = new TextView(requireContext());
        tvT.setText(title.toUpperCase(Locale.ROOT));
        tvT.setTextSize(11.5f);
        tvT.setTypeface(null, android.graphics.Typeface.BOLD);
        tvT.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));

        TextView tvS = new TextView(requireContext());
        tvS.setText(sub);
        tvS.setTextSize(11f);
        tvS.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));

        header.addView(tvT);
        header.addView(tvS);
        return header;
    }

    private View legendRow(String[][] items) {
        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(0, dp(6), 0, 0);
        for (int i = 0; i < items.length; i++) {
            View swatch = new View(requireContext());
            LinearLayout.LayoutParams swLp = new LinearLayout.LayoutParams(dp(10), dp(8));
            swLp.rightMargin = dp(4);
            swatch.setLayoutParams(swLp);
            swatch.setBackgroundColor(Color.parseColor(items[i][0]));

            TextView lbl = new TextView(requireContext());
            lbl.setText(items[i][1]);
            lbl.setTextSize(10.5f);
            lbl.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            LinearLayout.LayoutParams lblLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i < items.length - 1) lblLp.rightMargin = dp(12);
            lbl.setLayoutParams(lblLp);

            row.addView(swatch);
            row.addView(lbl);
        }
        return row;
    }

    private List<MonthPoint> parseSerie(@Nullable JSONArray arr) {
        List<MonthPoint> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            MonthPoint p = new MonthPoint();
            p.label = UiFormatters.safeStr(o, "label", "");
            p.presupuestos = o.optInt("presupuestos", 0);
            p.asistencias = o.optInt("asistencias", 0);
            p.altas = o.optInt("altas", 0);
            p.pagos = o.optInt("pagos_aprobados", 0);
            list.add(p);
        }
        return list;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private static class MonthPoint {
        String label;
        int presupuestos;
        int asistencias;
        int altas;
        int pagos;
    }

    private static class GaugeArcView extends View {
        private final int pct;
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF oval = new RectF();

        GaugeArcView(Context ctx, int pct, int accentColor) {
            super(ctx);
            this.pct = Math.max(0, Math.min(100, pct));
            float d = ctx.getResources().getDisplayMetrics().density;
            trackPaint.setStyle(Paint.Style.STROKE);
            trackPaint.setStrokeWidth(9f * d);
            trackPaint.setColor(Color.parseColor("#E2E8F0"));

            fillPaint.setStyle(Paint.Style.STROKE);
            fillPaint.setStrokeWidth(9f * d);
            fillPaint.setColor(accentColor);

            textPaint.setColor(Color.parseColor("#0F172A"));
            textPaint.setTextSize(17f * d);
            textPaint.setFakeBoldText(true);
            textPaint.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            float pad = trackPaint.getStrokeWidth() * 0.7f;
            float size = Math.min(getWidth(), getHeight()) - pad * 2f;
            float left = (getWidth() - size) / 2f;
            float top = pad;
            oval.set(left, top, left + size, top + size);

            canvas.drawArc(oval, 145f, 250f, false, trackPaint);
            if (pct > 0) {
                canvas.drawArc(oval, 145f, 250f * (pct / 100f), false, fillPaint);
            }
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            float cy = oval.centerY() - (fm.ascent + fm.descent) / 2f;
            canvas.drawText(pct + "%", oval.centerX(), cy, textPaint);
        }
    }

    private static class StackedActivityChartView extends View {
        private final List<MonthPoint> data;
        private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint trendPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float d;

        StackedActivityChartView(Context ctx, List<MonthPoint> data) {
            super(ctx);
            this.data = data;
            this.d = ctx.getResources().getDisplayMetrics().density;
            gridPaint.setColor(Color.parseColor("#E2E8F0"));
            gridPaint.setStrokeWidth(1f * d);

            labelPaint.setColor(Color.parseColor("#64748B"));
            labelPaint.setTextSize(10f * d);

            trendPaint.setStyle(Paint.Style.STROKE);
            trendPaint.setColor(Color.parseColor("#475569"));
            trendPaint.setStrokeWidth(1.5f * d);
            trendPaint.setPathEffect(new DashPathEffect(new float[]{4f * d, 4f * d}, 0f));
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            int maxVal = 4;
            for (MonthPoint p : data) {
                maxVal = Math.max(maxVal, p.presupuestos + p.asistencias + p.altas);
            }
            int step = (int) Math.ceil(maxVal / 2.0);
            int yMax = step * 2;

            float padL = 28f * d;
            float padR = 10f * d;
            float padT = 10f * d;
            float padB = 22f * d;
            float plotW = getWidth() - padL - padR;
            float plotH = getHeight() - padT - padB;
            if (plotW <= 0 || plotH <= 0) return;

            labelPaint.setTextAlign(Paint.Align.RIGHT);
            int[] ticks = {0, step, yMax};
            for (int t : ticks) {
                float y = padT + plotH - (t / (float) yMax) * plotH;
                canvas.drawLine(padL, y, getWidth() - padR, y, gridPaint);
                canvas.drawText(String.valueOf(t), padL - 5f * d, y + 3.5f * d, labelPaint);
            }

            float colW = plotW / Math.max(1, data.size());
            float barW = Math.min(22f * d, colW * 0.48f);
            Path trend = new Path();
            labelPaint.setTextAlign(Paint.Align.CENTER);

            for (int i = 0; i < data.size(); i++) {
                MonthPoint p = data.get(i);
                float cx = padL + colW * i + colW / 2f;
                float left = cx - barW / 2f;

                float pH = (p.presupuestos / (float) yMax) * plotH;
                float aH = (p.asistencias / (float) yMax) * plotH;
                float uH = (p.altas / (float) yMax) * plotH;

                float yBase = padT + plotH;
                float yP = yBase - pH;
                float yA = yP - aH;
                float yU = yA - uH;

                barPaint.setColor(Color.parseColor("#0C2D57"));
                canvas.drawRect(left, yP, left + barW, yBase, barPaint);

                barPaint.setColor(Color.parseColor("#0284C7"));
                canvas.drawRect(left, yA, left + barW, yP, barPaint);

                barPaint.setColor(Color.parseColor("#06B6D4"));
                canvas.drawRect(left, yU, left + barW, yA, barPaint);

                if (i == 0) trend.moveTo(cx, yU);
                else trend.lineTo(cx, yU);

                canvas.drawText(p.label, cx, getHeight() - 5f * d, labelPaint);
            }
            if (data.size() > 1) {
                canvas.drawPath(trend, trendPaint);
            }
        }
    }

    private static class GrowthLineChartView extends View {
        private final List<MonthPoint> data;
        private final double avg;
        private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint avgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotFill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint dotStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float d;

        GrowthLineChartView(Context ctx, List<MonthPoint> data, double avg) {
            super(ctx);
            this.data = data;
            this.avg = avg;
            this.d = ctx.getResources().getDisplayMetrics().density;

            gridPaint.setColor(Color.parseColor("#E2E8F0"));
            gridPaint.setStrokeWidth(1f * d);

            labelPaint.setColor(Color.parseColor("#64748B"));
            labelPaint.setTextSize(10f * d);

            linePaint.setStyle(Paint.Style.STROKE);
            linePaint.setColor(Color.parseColor("#84A92C"));
            linePaint.setStrokeWidth(2.4f * d);

            avgPaint.setStyle(Paint.Style.STROKE);
            avgPaint.setColor(Color.parseColor("#475569"));
            avgPaint.setStrokeWidth(1.3f * d);
            avgPaint.setPathEffect(new DashPathEffect(new float[]{4f * d, 4f * d}, 0f));

            dotFill.setStyle(Paint.Style.FILL);
            dotFill.setColor(Color.parseColor("#84A92C"));

            dotStroke.setStyle(Paint.Style.STROKE);
            dotStroke.setColor(Color.WHITE);
            dotStroke.setStrokeWidth(1.5f * d);
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            super.onDraw(canvas);
            int maxVal = 4;
            for (MonthPoint p : data) {
                maxVal = Math.max(maxVal, p.altas + p.pagos);
            }
            int step = (int) Math.ceil(maxVal / 2.0);
            int yMax = step * 2;

            float padL = 28f * d;
            float padR = 10f * d;
            float padT = 10f * d;
            float padB = 22f * d;
            float plotW = getWidth() - padL - padR;
            float plotH = getHeight() - padT - padB;
            if (plotW <= 0 || plotH <= 0) return;

            labelPaint.setTextAlign(Paint.Align.RIGHT);
            int[] ticks = {0, step, yMax};
            for (int t : ticks) {
                float y = padT + plotH - (t / (float) yMax) * plotH;
                canvas.drawLine(padL, y, getWidth() - padR, y, gridPaint);
                canvas.drawText(String.valueOf(t), padL - 5f * d, y + 3.5f * d, labelPaint);
            }

            float colW = plotW / Math.max(1, data.size());
            if (data.size() > 1) {
                float avgY = padT + plotH - ((float) avg / yMax) * plotH;
                canvas.drawLine(padL + colW / 2f, avgY, padL + colW * (data.size() - 0.5f), avgY, avgPaint);
            }

            Path line = new Path();
            for (int i = 0; i < data.size(); i++) {
                MonthPoint p = data.get(i);
                float cx = padL + colW * i + colW / 2f;
                float cy = padT + plotH - ((p.altas + p.pagos) / (float) yMax) * plotH;
                if (i == 0) line.moveTo(cx, cy);
                else line.lineTo(cx, cy);
            }
            if (data.size() > 1) {
                canvas.drawPath(line, linePaint);
            }

            labelPaint.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < data.size(); i++) {
                MonthPoint p = data.get(i);
                float cx = padL + colW * i + colW / 2f;
                float cy = padT + plotH - ((p.altas + p.pagos) / (float) yMax) * plotH;
                canvas.drawCircle(cx, cy, 4f * d, dotFill);
                canvas.drawCircle(cx, cy, 4f * d, dotStroke);
                canvas.drawText(p.label, cx, getHeight() - 5f * d, labelPaint);
            }
        }
    }
}
