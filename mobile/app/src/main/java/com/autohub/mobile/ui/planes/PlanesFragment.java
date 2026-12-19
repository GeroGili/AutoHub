package com.autohub.mobile.ui.planes;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.data.SessionManager;
import com.autohub.mobile.data.UiFormatters;
import com.autohub.mobile.model.PagoSuscripcion;
import com.autohub.mobile.model.SuscripcionPlan;
import com.autohub.mobile.model.User;
import com.autohub.mobile.ui.common.MercadoPagoCheckoutActivity;
import com.autohub.mobile.ui.common.Refreshable;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Subscription plans and Mercado Pago Checkout Pro screen for Propietario and Super Admin.
 */
public class PlanesFragment extends Fragment implements Refreshable {
    private ApiClient api;
    private SessionManager session;
    private User user;
    private boolean esSuperAdmin;
    private boolean esPropietario;

    private SwipeRefreshLayout swipe;
    private TextView tvTitle;
    private TextView tvSubtitle;
    private TextView tvError;
    private LinearLayout headerActions;
    private LinearLayout container;

    private final List<SuscripcionPlan> allPlanes = new ArrayList<>();
    private final List<PagoSuscripcion> pagos = new ArrayList<>();
    private final List<User> allUsers = new ArrayList<>();

    private SuscripcionPlan planVigente;
    private int vehiculosActuales = 0;
    private int eventosMes = 0;
    private boolean mpConfigured = false;
    private String segmento = "propietario";
    private Integer selectedTargetUserId = null;

    private String bannerTipo = null; // "success" | "error" | "info"
    private String bannerMsg = null;

    private final ActivityResultLauncher<Intent> mpCheckoutLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getData() != null) {
                    int pagoId = result.getData().getIntExtra(MercadoPagoCheckoutActivity.EXTRA_PAGO_ID, 0);
                    String orderId = result.getData().getStringExtra(MercadoPagoCheckoutActivity.EXTRA_ORDER_ID);
                    String mpStatus = result.getData().getStringExtra(MercadoPagoCheckoutActivity.EXTRA_MP_STATUS);
                    if (pagoId > 0 || (orderId != null && !orderId.isEmpty())) {
                        confirmarPagoMercadoPago(pagoId, orderId, mpStatus);
                        return;
                    }
                }
                if (result.getResultCode() == Activity.RESULT_CANCELED) {
                    setBanner("info", "Cerraste el checkout antes de confirmar el pago.");
                    refreshData();
                }
            }
    );

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_list_with_header, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        api = new ApiClient(requireContext());
        session = api.getSession();
        user = session.getUser();
        String role = user != null ? user.normalizedRole() : "";
        esSuperAdmin = "super_admin".equals(role);
        esPropietario = "propietario".equals(role);

        swipe = view.findViewById(R.id.swipeListRoot);
        tvTitle = view.findViewById(R.id.tvListHeaderTitle);
        tvSubtitle = view.findViewById(R.id.tvListHeaderSubtitle);
        tvError = view.findViewById(R.id.tvListError);
        headerActions = view.findViewById(R.id.layoutHeaderActions);
        container = view.findViewById(R.id.containerListCards);

        tvTitle.setText("Planes AutoHub");
        tvSubtitle.setText(esSuperAdmin
                ? "Configurá precios mensuales y asigná suscripciones a cualquier usuario."
                : "Elegí el plan ideal para tus vehículos y pagá al instante con Mercado Pago.");

        swipe.setOnRefreshListener(this::refreshData);
        refreshData();
    }

    @Override
    public void refreshData() {
        if (!isAdded() || user == null) return;
        swipe.setRefreshing(true);
        tvError.setVisibility(View.GONE);

        api.getSuscripciones(user.id, null, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                allPlanes.clear();
                for (SuscripcionPlan p : SuscripcionPlan.listFromJson(data)) {
                    if (!p.soloSuperAdmin) allPlanes.add(p);
                }
                render();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                swipe.setRefreshing(false);
                tvError.setVisibility(View.VISIBLE);
                tvError.setText(message);
            }
        });

        if (esPropietario) {
            api.getConsumoUsuario(user.id, new ApiClient.Callback<JSONObject>() {
                @Override
                public void onSuccess(JSONObject data) {
                    if (!isAdded()) return;
                    JSONObject planObj = data.optJSONObject("plan");
                    if (planObj != null) {
                        planVigente = SuscripcionPlan.fromJson(planObj);
                    }
                    vehiculosActuales = data.optInt("vehiculos_actuales", 0);
                    eventosMes = data.optInt("eventos_mes", 0);
                    render();
                }

                @Override
                public void onError(String message) {}
            });
        }

        api.getHistorialPagos(esPropietario ? user.id : null, esSuperAdmin ? user.id : null,
                new ApiClient.Callback<JSONObject>() {
                    @Override
                    public void onSuccess(JSONObject data) {
                        if (!isAdded()) return;
                        mpConfigured = data.optBoolean("mp_configured", false);
                        String warn = UiFormatters.safeStr(data, "db_warning", "");
                        if (!warn.isEmpty() && bannerMsg == null) {
                            setBanner("error", warn);
                        }
                        pagos.clear();
                        pagos.addAll(PagoSuscripcion.listFromJson(data.optJSONArray("pagos")));
                        render();
                    }

                    @Override
                    public void onError(String message) {}
                });

        if (esSuperAdmin) {
            api.getUsers(null, null, new ApiClient.Callback<JSONArray>() {
                @Override
                public void onSuccess(JSONArray data) {
                    if (!isAdded()) return;
                    allUsers.clear();
                    for (int i = 0; i < data.length(); i++) {
                        JSONObject o = data.optJSONObject(i);
                        if (o != null) {
                            User u = User.fromJson(o);
                            if (u != null && !"super_admin".equals(u.normalizedRole())) {
                                allUsers.add(u);
                            }
                        }
                    }
                    render();
                }

                @Override
                public void onError(String message) {}
            });
        }
    }

    private void render() {
        if (!isAdded()) return;
        float d = getResources().getDisplayMetrics().density;

        renderHeaderSummary(d);
        container.removeAllViews();

        if (!esPropietario && !esSuperAdmin) {
            TextView tv = new TextView(requireContext());
            tv.setText("Esta sección está disponible únicamente para propietarios y administradores generales.");
            tv.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            tv.setPadding(0, (int) (16 * d), 0, 0);
            container.addView(tv);
            return;
        }

        if (bannerMsg != null && !bannerMsg.isEmpty()) {
            container.addView(buildBannerCard(d));
        }

        if (esSuperAdmin) {
            container.addView(buildSuperAdminControls(d));
        }

        List<SuscripcionPlan> visibles = new ArrayList<>();
        for (SuscripcionPlan p : allPlanes) {
            if (esSuperAdmin) {
                if (segmento.equals(p.publico)) visibles.add(p);
            } else if ("propietario".equals(p.publico)) {
                visibles.add(p);
            }
        }

        if (visibles.isEmpty()) {
            TextView tvEmpty = new TextView(requireContext());
            tvEmpty.setText("Cargando catálogo de planes...");
            tvEmpty.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
            tvEmpty.setPadding(0, (int) (16 * d), 0, (int) (16 * d));
            container.addView(tvEmpty);
        } else {
            for (SuscripcionPlan plan : visibles) {
                container.addView(buildPlanCard(plan, d));
            }
        }

        if (!pagos.isEmpty()) {
            container.addView(buildPagosHistorySection(d));
        }
    }

    private void renderHeaderSummary(float d) {
        headerActions.removeAllViews();
        if (esPropietario && planVigente != null) {
            headerActions.setVisibility(View.VISIBLE);
            headerActions.setOrientation(LinearLayout.VERTICAL);

            String limVeh = planVigente.limiteVehiculos == null ? "Ilim." : String.valueOf(planVigente.limiteVehiculos);
            String limEv = planVigente.limiteEventosMes == null ? "Ilim." : String.valueOf(planVigente.limiteEventosMes);

            TextView pill = new TextView(requireContext());
            pill.setText("Plan vigente: " + planVigente.nombre
                    + "  •  Vehículos: " + vehiculosActuales + "/" + limVeh
                    + "  •  Eventos mes: " + eventosMes + "/" + limEv);
            pill.setTextSize(11.5f);
            pill.setTypeface(null, Typeface.BOLD);
            pill.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_blue_dark));
            pill.setBackgroundResource(R.drawable.bg_pill_blue);
            pill.setPadding((int) (12 * d), (int) (6 * d), (int) (12 * d), (int) (6 * d));
            headerActions.addView(pill);
        } else if (esSuperAdmin) {
            headerActions.setVisibility(View.VISIBLE);
            TextView mpBadge = new TextView(requireContext());
            mpBadge.setText(mpConfigured ? "● Mercado Pago Orders conectado" : "⚠ MP_ACCESS_TOKEN pendiente");
            mpBadge.setTextSize(11f);
            mpBadge.setTypeface(null, Typeface.BOLD);
            mpBadge.setBackgroundResource(mpConfigured ? R.drawable.bg_pill_emerald : R.drawable.bg_pill_amber);
            mpBadge.setTextColor(ContextCompat.getColor(requireContext(),
                    mpConfigured ? R.color.success_emerald : R.color.warning_amber_dark));
            mpBadge.setPadding((int) (10 * d), (int) (5 * d), (int) (10 * d), (int) (5 * d));
            headerActions.addView(mpBadge);
        } else {
            headerActions.setVisibility(View.GONE);
        }
    }

    private View buildBannerCard(float d) {
        MaterialCardView card = new MaterialCardView(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = (int) (10 * d);
        card.setLayoutParams(lp);
        card.setRadius(14 * d);
        card.setStrokeWidth((int) d);

        int bgColor = R.color.success_soft;
        int strokeColor = R.color.success_border;
        int textColor = R.color.success_emerald;
        if ("error".equals(bannerTipo)) {
            bgColor = R.color.sos_red_soft;
            strokeColor = R.color.sos_red_border;
            textColor = R.color.sos_red_dark;
        } else if ("info".equals(bannerTipo)) {
            bgColor = R.color.warning_soft;
            strokeColor = R.color.warning_border;
            textColor = R.color.warning_amber_dark;
        }
        card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), bgColor));
        card.setStrokeColor(ContextCompat.getColor(requireContext(), strokeColor));

        LinearLayout row = new LinearLayout(requireContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int pad = (int) (12 * d);
        row.setPadding(pad, pad, pad, pad);

        TextView tv = new TextView(requireContext());
        tv.setText(bannerMsg);
        tv.setTextSize(12f);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(requireContext(), textColor));
        tv.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tv);

        TextView close = new TextView(requireContext());
        close.setText("✕");
        close.setTextSize(14f);
        close.setTypeface(null, Typeface.BOLD);
        close.setTextColor(ContextCompat.getColor(requireContext(), textColor));
        close.setPadding((int) (10 * d), (int) (4 * d), (int) (4 * d), (int) (4 * d));
        close.setOnClickListener(v -> {
            bannerMsg = null;
            bannerTipo = null;
            render();
        });
        row.addView(close);

        card.addView(row);
        return card;
    }

    private View buildSuperAdminControls(float d) {
        MaterialCardView card = new MaterialCardView(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = (int) (12 * d);
        card.setLayoutParams(lp);
        card.setRadius(14 * d);
        card.setStrokeWidth((int) d);
        card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.border_slate));
        card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_card));

        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (14 * d);
        box.setPadding(pad, pad, pad, pad);

        LinearLayout segRow = new LinearLayout(requireContext());
        segRow.setOrientation(LinearLayout.HORIZONTAL);
        String[][] tabs = {
                {"propietario", "Propietarios"},
                {"prestador", "Prestadores"},
                {"enterprise", "Enterprise"}
        };
        for (int i = 0; i < tabs.length; i++) {
            final String segId = tabs[i][0];
            MaterialButton btn = new MaterialButton(requireContext());
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            if (i < tabs.length - 1) bp.setMarginEnd((int) (6 * d));
            btn.setLayoutParams(bp);
            btn.setText(tabs[i][1]);
            btn.setTextSize(11f);
            btn.setAllCaps(false);
            btn.setCornerRadius((int) (10 * d));
            boolean active = segmento.equals(segId);
            btn.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(
                    requireContext(), active ? R.color.ink_primary : R.color.surface_subtle)));
            btn.setTextColor(ContextCompat.getColor(
                    requireContext(), active ? R.color.white : R.color.ink_secondary));
            btn.setOnClickListener(v -> {
                segmento = segId;
                selectedTargetUserId = null;
                render();
            });
            segRow.addView(btn);
        }
        box.addView(segRow);

        TextView lbl = new TextView(requireContext());
        lbl.setText("Asignar plan directo a usuario (opcional):");
        lbl.setTextSize(11.5f);
        lbl.setTypeface(null, Typeface.BOLD);
        lbl.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
        lbl.setPadding(0, (int) (10 * d), 0, (int) (4 * d));
        box.addView(lbl);

        final List<User> compatibles = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        labels.add("Elegir usuario para asignar plan...");
        for (User u : allUsers) {
            boolean match = "enterprise".equals(segmento)
                    || ("propietario".equals(segmento) && "propietario".equals(u.normalizedRole()))
                    || ("prestador".equals(segmento) && !"propietario".equals(u.normalizedRole()));
            if (match) {
                compatibles.add(u);
                labels.add(u.nombreCompleto + " (" + u.email + ")");
            }
        }

        Spinner spUser = new Spinner(requireContext());
        spUser.setAdapter(new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_dropdown_item, labels));
        if (selectedTargetUserId != null) {
            for (int i = 0; i < compatibles.size(); i++) {
                if (compatibles.get(i).id == selectedTargetUserId) {
                    spUser.setSelection(i + 1, false);
                    break;
                }
            }
        }
        spUser.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                Integer next = position == 0 ? null : compatibles.get(position - 1).id;
                boolean changed = (next == null && selectedTargetUserId != null)
                        || (next != null && !next.equals(selectedTargetUserId));
                selectedTargetUserId = next;
                if (changed) render();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
        box.addView(spUser);

        card.addView(box);
        return card;
    }

    private View buildPlanCard(SuscripcionPlan plan, float d) {
        String actualCodigo = planVigente != null ? planVigente.codigo : (user != null ? user.suscripcionCodigo : "");
        boolean esActual = esPropietario && plan.codigo.equals(actualCodigo);
        boolean esDestacado = plan.isFeatured();

        MaterialCardView card = new MaterialCardView(requireContext());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = (int) (12 * d);
        card.setLayoutParams(lp);
        card.setRadius(16 * d);
        card.setStrokeWidth((int) ((esActual || esDestacado ? 2 : 1) * d));

        if (esActual) {
            card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        } else if (esDestacado) {
            card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.brand_blue));
        } else {
            card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.border_slate));
        }
        card.setCardBackgroundColor(ContextCompat.getColor(
                requireContext(), esDestacado ? R.color.brand_blue_soft : R.color.surface_card));

        LinearLayout box = new LinearLayout(requireContext());
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * d);
        box.setPadding(pad, pad, pad, pad);

        LinearLayout top = new LinearLayout(requireContext());
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView tvName = new TextView(requireContext());
        tvName.setText(plan.nombre.toUpperCase(Locale.ROOT));
        tvName.setTextSize(14f);
        tvName.setTypeface(null, Typeface.BOLD);
        tvName.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        tvName.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(tvName);

        if (esActual) {
            TextView badge = new TextView(requireContext());
            badge.setText("ACTUAL");
            badge.setTextSize(10f);
            badge.setTypeface(null, Typeface.BOLD);
            badge.setTextColor(ContextCompat.getColor(requireContext(), R.color.white));
            badge.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
            badge.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));
            top.addView(badge);
        } else if (esDestacado) {
            TextView badge = new TextView(requireContext());
            badge.setText("RECOMENDADO");
            badge.setTextSize(10f);
            badge.setTypeface(null, Typeface.BOLD);
            badge.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_blue_dark));
            badge.setBackgroundResource(R.drawable.bg_pill_blue);
            badge.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));
            top.addView(badge);
        }
        box.addView(top);

        TextView tvPrice = new TextView(requireContext());
        tvPrice.setText(formatPlanPrice(plan));
        tvPrice.setTextSize(26f);
        tvPrice.setTypeface(null, Typeface.BOLD);
        tvPrice.setTextColor(ContextCompat.getColor(requireContext(), R.color.brand_blue));
        tvPrice.setPadding(0, (int) (6 * d), 0, 0);
        box.addView(tvPrice);

        TextView tvPriceSub = new TextView(requireContext());
        tvPriceSub.setText(plan.isFreePropietario()
                ? "Gratis / Por Mes"
                : (plan.precioMensual <= 0 ? "Importe a definir" : "ARS / Por Mes"));
        tvPriceSub.setTextSize(11.5f);
        tvPriceSub.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_muted));
        box.addView(tvPriceSub);

        for (String feat : plan.buildFeatures()) {
            TextView tvF = new TextView(requireContext());
            tvF.setText("✓ " + feat);
            tvF.setTextSize(13f);
            tvF.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
            tvF.setPadding(0, (int) (5 * d), 0, 0);
            box.addView(tvF);
        }

        if (!plan.descripcion.isEmpty()) {
            TextView tvDesc = new TextView(requireContext());
            tvDesc.setText(plan.descripcion);
            tvDesc.setTextSize(11.5f);
            tvDesc.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            tvDesc.setPadding(0, (int) (6 * d), 0, 0);
            box.addView(tvDesc);
        }

        if (esPropietario) {
            MaterialButton btn = new MaterialButton(requireContext());
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            bp.topMargin = (int) (12 * d);
            btn.setLayoutParams(bp);
            btn.setCornerRadius((int) (12 * d));
            btn.setText(esActual ? "Plan Actual" : (plan.isFreePropietario() ? "Cambiar a Free" : "Mejorar Plan"));
            btn.setEnabled(!esActual);
            btn.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(
                    requireContext(), esActual ? R.color.ink_light : R.color.ink_primary)));
            btn.setOnClickListener(v -> showPropietarioConfirmDialog(plan));
            box.addView(btn);
        } else if (esSuperAdmin) {
            LinearLayout row = new LinearLayout(requireContext());
            row.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rp.topMargin = (int) (12 * d);
            row.setLayoutParams(rp);

            MaterialButton btnEdit = new MaterialButton(requireContext());
            LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            btnEdit.setLayoutParams(ep);
            btnEdit.setCornerRadius((int) (10 * d));
            btnEdit.setText("Editar precio");
            btnEdit.setTextSize(12f);
            btnEdit.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.ink_primary)));
            btnEdit.setOnClickListener(v -> showEditPrecioDialog(plan));
            row.addView(btnEdit);

            if (selectedTargetUserId != null) {
                ep.setMarginEnd((int) (8 * d));
                MaterialButton btnAssign = new MaterialButton(requireContext(), null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle);
                btnAssign.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                btnAssign.setCornerRadius((int) (10 * d));
                btnAssign.setText("Asignar usuario");
                btnAssign.setTextSize(12f);
                btnAssign.setOnClickListener(v -> asignarPlanSuperAdmin(plan, btnAssign));
                row.addView(btnAssign);
            }
            box.addView(row);
        }

        card.addView(box);
        return card;
    }

    private View buildPagosHistorySection(float d) {
        LinearLayout section = new LinearLayout(requireContext());
        section.setOrientation(LinearLayout.VERTICAL);

        TextView header = new TextView(requireContext());
        header.setText(esSuperAdmin ? "Últimos movimientos de pagos y upgrades" : "Mis pagos y cambios de plan");
        header.setTextSize(15f);
        header.setTypeface(null, Typeface.BOLD);
        header.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        header.setPadding(0, (int) (8 * d), 0, (int) (8 * d));
        section.addView(header);

        int limit = Math.min(pagos.size(), 10);
        for (int i = 0; i < limit; i++) {
            PagoSuscripcion p = pagos.get(i);
            MaterialCardView card = new MaterialCardView(requireContext());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = (int) (8 * d);
            card.setLayoutParams(lp);
            card.setRadius(14 * d);
            card.setStrokeWidth((int) d);
            card.setStrokeColor(ContextCompat.getColor(requireContext(), R.color.border_slate));
            card.setCardBackgroundColor(ContextCompat.getColor(requireContext(), R.color.surface_card));

            LinearLayout col = new LinearLayout(requireContext());
            col.setOrientation(LinearLayout.VERTICAL);
            int pad = (int) (13 * d);
            col.setPadding(pad, pad, pad, pad);

            LinearLayout top = new LinearLayout(requireContext());
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);

            TextView tvPlan = new TextView(requireContext());
            String titleTxt = (!p.planNombre.isEmpty() ? p.planNombre : p.planCodigo);
            if (esSuperAdmin && !p.usuarioNombre.isEmpty()) {
                titleTxt = p.usuarioNombre + " → " + titleTxt;
            }
            tvPlan.setText(titleTxt);
            tvPlan.setTextSize(13.5f);
            tvPlan.setTypeface(null, Typeface.BOLD);
            tvPlan.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
            tvPlan.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            top.addView(tvPlan);

            TextView st = new TextView(requireContext());
            st.setText(p.estado.toUpperCase(Locale.ROOT) + (p.esSimulacion ? " (DEMO)" : ""));
            st.setTextSize(10f);
            st.setTypeface(null, Typeface.BOLD);
            boolean approved = "aprobado".equals(p.estado);
            boolean pending = "pendiente".equals(p.estado) || "en_proceso".equals(p.estado);
            st.setBackgroundResource(approved ? R.drawable.bg_pill_emerald
                    : (pending ? R.drawable.bg_pill_amber : R.drawable.bg_pill_red));
            st.setTextColor(ContextCompat.getColor(requireContext(),
                    approved ? R.color.success_emerald : (pending ? R.color.warning_amber_dark : R.color.sos_red_dark)));
            st.setPadding((int) (8 * d), (int) (3 * d), (int) (8 * d), (int) (3 * d));
            top.addView(st);
            col.addView(top);

            String meta = UiFormatters.formatCurrency(p.monto) + " " + p.moneda
                    + (p.fechaCreacion.isEmpty() ? "" : " • " + p.fechaCreacion)
                    + (p.mpOrderId.isEmpty() ? "" : "\nMP Order: " + p.mpOrderId);
            TextView tvMeta = new TextView(requireContext());
            tvMeta.setText(meta);
            tvMeta.setTextSize(11.5f);
            tvMeta.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
            tvMeta.setPadding(0, (int) (4 * d), 0, 0);
            col.addView(tvMeta);

            if (esPropietario && pending && !p.mpOrderId.isEmpty()) {
                MaterialButton btnCheck = new MaterialButton(requireContext(), null,
                        com.google.android.material.R.attr.materialButtonOutlinedStyle);
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                cp.topMargin = (int) (8 * d);
                btnCheck.setLayoutParams(cp);
                btnCheck.setText("Verificar pago");
                btnCheck.setTextSize(11f);
                btnCheck.setOnClickListener(v -> confirmarPagoMercadoPago(p.id, p.mpOrderId, null));
                col.addView(btnCheck);
            }

            card.addView(col);
            section.addView(card);
        }
        return section;
    }

    private void showPropietarioConfirmDialog(SuscripcionPlan plan) {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout col = new LinearLayout(requireContext());
        col.setOrientation(LinearLayout.VERTICAL);
        int p = (int) (20 * d);
        col.setPadding(p, (int) (10 * d), p, (int) (8 * d));

        String actualName = planVigente != null ? planVigente.nombre : "Actual";
        TextView tvSummary = new TextView(requireContext());
        tvSummary.setText("Plan actual: " + actualName
                + "\nNuevo plan: " + plan.nombre
                + "\nImporte mensual: " + formatPlanPrice(plan));
        tvSummary.setTextSize(13f);
        tvSummary.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_primary));
        col.addView(tvSummary);

        StringBuilder feats = new StringBuilder();
        for (String f : plan.buildFeatures()) {
            feats.append("• ").append(f).append("\n");
        }
        TextView tvFeats = new TextView(requireContext());
        tvFeats.setText(feats.toString().trim());
        tvFeats.setTextSize(12f);
        tvFeats.setTextColor(ContextCompat.getColor(requireContext(), R.color.ink_secondary));
        tvFeats.setPadding(0, (int) (10 * d), 0, 0);
        col.addView(tvFeats);

        boolean canUseMp = !plan.isFreePropietario() && mpConfigured && plan.precioMensual > 0;
        if (!plan.isFreePropietario() && !canUseMp) {
            TextView tvWarn = new TextView(requireContext());
            tvWarn.setText(plan.precioMensual <= 0
                    ? "Este plan figura con precio A definir. Podés activarlo en Modo Demo."
                    : "Pasarela Mercado Pago pendiente en servidor. Podés activarlo en Modo Demo.");
            tvWarn.setTextSize(11.5f);
            tvWarn.setTextColor(ContextCompat.getColor(requireContext(), R.color.warning_amber_dark));
            tvWarn.setBackgroundResource(R.drawable.bg_pill_amber);
            tvWarn.setPadding((int) (10 * d), (int) (8 * d), (int) (10 * d), (int) (8 * d));
            LinearLayout.LayoutParams wp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            wp.topMargin = (int) (10 * d);
            tvWarn.setLayoutParams(wp);
            col.addView(tvWarn);
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Cambiar a Plan " + plan.nombre)
                .setView(col)
                .setNegativeButton("Cancelar", null)
                .create();

        MaterialButton btnAction = new MaterialButton(requireContext());
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        bp.topMargin = (int) (14 * d);
        btnAction.setLayoutParams(bp);
        btnAction.setCornerRadius((int) (12 * d));

        if (plan.isFreePropietario()) {
            btnAction.setText("Confirmar cambio a Plan Free");
            btnAction.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.ink_primary)));
            btnAction.setOnClickListener(v -> {
                btnAction.setEnabled(false);
                aplicarUpgradeDirecto(plan, false, dialog, btnAction);
            });
        } else if (canUseMp) {
            btnAction.setText("Pagar con Mercado Pago");
            btnAction.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#009EE3")));
            btnAction.setOnClickListener(v -> {
                btnAction.setEnabled(false);
                btnAction.setText("Conectando con Mercado Pago...");
                iniciarCheckoutMercadoPago(plan, dialog, btnAction);
            });
        } else {
            btnAction.setText("Activar Plan en Modo Demo");
            btnAction.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.ink_primary)));
            btnAction.setOnClickListener(v -> {
                btnAction.setEnabled(false);
                aplicarUpgradeDirecto(plan, true, dialog, btnAction);
            });
        }
        col.addView(btnAction);
        dialog.show();
    }

    private void aplicarUpgradeDirecto(SuscripcionPlan plan, boolean simularDemo, AlertDialog dialog, MaterialButton btn) {
        JSONObject body = new JSONObject();
        try {
            body.put("suscripcion_id", plan.id);
            body.put("simular_demo", simularDemo);
        } catch (Exception ignored) {}

        api.upgradePlanPropietario(user.id, body, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (!isAdded()) return;
                dialog.dismiss();
                User updated = User.fromJson(data.optJSONObject("user"));
                if (updated != null && updated.id > 0) {
                    user = updated;
                    session.updateUser(updated);
                }
                String msg = UiFormatters.safeStr(data, "message", "Tu cuenta pasó al Plan " + plan.nombre + ".");
                setBanner("success", msg);
                refreshData();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                btn.setEnabled(true);
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void iniciarCheckoutMercadoPago(SuscripcionPlan plan, AlertDialog dialog, MaterialButton btn) {
        String base = session.getBaseUrl();
        String origin = base.endsWith("/api") ? base.substring(0, base.length() - 4) : "https://autohub-4fpi.vercel.app";
        if (!origin.startsWith("http")) origin = "https://autohub-4fpi.vercel.app";

        JSONObject body = new JSONObject();
        try {
            body.put("usuario_id", user.id);
            body.put("suscripcion_id", plan.id);
            body.put("origin_url", origin);
        } catch (Exception ignored) {}

        api.crearOrdenMercadoPago(body, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (!isAdded()) return;
                String checkoutUrl = UiFormatters.safeStr(data, "checkout_url", "");
                String orderId = UiFormatters.safeStr(data, "order_id", "");
                JSONObject pagoObj = data.optJSONObject("pago");
                int pagoId = pagoObj != null ? pagoObj.optInt("id", 0) : 0;

                if (checkoutUrl.isEmpty()) {
                    btn.setEnabled(true);
                    btn.setText("Pagar con Mercado Pago");
                    Toast.makeText(requireContext(), "Mercado Pago no devolvió una URL de pago válida.", Toast.LENGTH_LONG).show();
                    return;
                }

                dialog.dismiss();
                Intent intent = new Intent(requireContext(), MercadoPagoCheckoutActivity.class);
                intent.putExtra(MercadoPagoCheckoutActivity.EXTRA_CHECKOUT_URL, checkoutUrl);
                intent.putExtra(MercadoPagoCheckoutActivity.EXTRA_PAGO_ID, pagoId);
                intent.putExtra(MercadoPagoCheckoutActivity.EXTRA_ORDER_ID, orderId);
                intent.putExtra(MercadoPagoCheckoutActivity.EXTRA_PLAN_NOMBRE, plan.nombre);
                mpCheckoutLauncher.launch(intent);
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                btn.setEnabled(true);
                btn.setText("Pagar con Mercado Pago");
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void confirmarPagoMercadoPago(int pagoId, String orderId, String mpStatus) {
        if (!isAdded() || user == null) return;
        setBanner("info", "Verificando estado del pago con Mercado Pago...");
        render();

        JSONObject body = new JSONObject();
        try {
            if (pagoId > 0) body.put("pago_id", pagoId);
            if (orderId != null && !orderId.isEmpty()) body.put("order_id", orderId);
            body.put("usuario_id", user.id);
        } catch (Exception ignored) {}

        api.confirmarOrdenMercadoPago(body, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (!isAdded()) return;
                String estado = UiFormatters.safeStr(data, "estado", "");
                User updated = User.fromJson(data.optJSONObject("user"));
                if (updated != null && updated.id > 0) {
                    user = updated;
                    session.updateUser(updated);
                }
                if ("aprobado".equals(estado)) {
                    String pName = user.suscripcionNombre != null && !user.suscripcionNombre.isEmpty()
                            ? user.suscripcionNombre : "seleccionado";
                    setBanner("success", "¡Pago aprobado! Tu cuenta ya tiene activo el Plan " + pName + ".");
                } else if ("pendiente".equals(estado) || "en_proceso".equals(estado) || "pending".equals(mpStatus)) {
                    setBanner("info", "El pago quedó pendiente de confirmación. Podés volver a verificar desde tu historial.");
                } else {
                    JSONObject pago = data.optJSONObject("pago");
                    String detail = pago != null ? UiFormatters.safeStr(pago, "detalle_estado", "") : "";
                    setBanner("error", detail.isEmpty() ? "El pago no fue aprobado (" + estado + ")." : detail);
                }
                refreshData();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                setBanner("error", message);
                refreshData();
            }
        });
    }

    private void showEditPrecioDialog(SuscripcionPlan plan) {
        float d = getResources().getDisplayMetrics().density;
        LinearLayout form = new LinearLayout(requireContext());
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * d);
        form.setPadding(pad, (int) (10 * d), pad, (int) (4 * d));

        TextView l1 = new TextView(requireContext());
        l1.setText("Precio mensual (ARS)");
        l1.setTextSize(12f);
        l1.setTypeface(null, Typeface.BOLD);
        form.addView(l1);

        EditText etPrecio = new EditText(requireContext());
        etPrecio.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        etPrecio.setText(String.valueOf((long) Math.round(plan.precioMensual)));
        form.addView(etPrecio);

        TextView l2 = new TextView(requireContext());
        l2.setText("Descripción del plan");
        l2.setTextSize(12f);
        l2.setTypeface(null, Typeface.BOLD);
        l2.setPadding(0, (int) (8 * d), 0, 0);
        form.addView(l2);

        EditText etDesc = new EditText(requireContext());
        etDesc.setText(plan.descripcion);
        etDesc.setMinLines(2);
        form.addView(etDesc);

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Editar precio — " + plan.nombre)
                .setView(form)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", (dialog, which) -> {
                    double nuevoPrecio = UiFormatters.parseDouble(etPrecio.getText().toString(), plan.precioMensual);
                    if (nuevoPrecio < 0) nuevoPrecio = 0;
                    JSONObject body = new JSONObject();
                    try {
                        body.put("admin_user_id", user.id);
                        body.put("precio_mensual", nuevoPrecio);
                        body.put("descripcion", etDesc.getText().toString().trim());
                    } catch (Exception ignored) {}
                    api.updateSuscripcionPlan(plan.id, body, new ApiClient.Callback<JSONObject>() {
                        @Override
                        public void onSuccess(JSONObject data) {
                            if (!isAdded()) return;
                            setBanner("success", UiFormatters.safeStr(data, "message", "Precio actualizado correctamente."));
                            refreshData();
                        }

                        @Override
                        public void onError(String message) {
                            if (!isAdded()) return;
                            setBanner("error", message);
                            render();
                        }
                    });
                })
                .show();
    }

    private void asignarPlanSuperAdmin(SuscripcionPlan plan, MaterialButton btn) {
        if (selectedTargetUserId == null) return;
        btn.setEnabled(false);
        JSONObject body = new JSONObject();
        try {
            body.put("admin_user_id", user.id);
            body.put("suscripcion_id", plan.id);
        } catch (Exception ignored) {}

        api.updateUserSuscripcion(selectedTargetUserId, body, new ApiClient.Callback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject data) {
                if (!isAdded()) return;
                btn.setEnabled(true);
                setBanner("success", UiFormatters.safeStr(data, "message", "Suscripción asignada al usuario."));
                refreshData();
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                btn.setEnabled(true);
                setBanner("error", message);
                render();
            }
        });
    }

    private void setBanner(String tipo, String msg) {
        this.bannerTipo = tipo;
        this.bannerMsg = msg;
    }

    private String formatPlanPrice(SuscripcionPlan plan) {
        if (plan.isFreePropietario()) return "$0";
        if (plan.precioMensual <= 0) return "A definir";
        return UiFormatters.formatCurrency(plan.precioMensual);
    }
}
