package com.autohub.mobile.ui.main;

import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.data.SessionManager;
import com.autohub.mobile.data.UiFormatters;
import com.autohub.mobile.model.SolicitudAsistencia;
import com.autohub.mobile.model.User;
import com.autohub.mobile.ui.asistencia.AsistenciaDispatchFragment;
import com.autohub.mobile.ui.auth.AuthActivity;
import com.autohub.mobile.ui.common.ComparativaBottomSheet;
import com.autohub.mobile.ui.common.PerfilBottomSheet;
import com.autohub.mobile.ui.common.Refreshable;
import com.autohub.mobile.ui.mecanico.MecanicoRampaFragment;
import com.autohub.mobile.ui.propietario.PropietarioGarageFragment;
import com.autohub.mobile.ui.propietario.PropietarioPresupuestosFragment;
import com.autohub.mobile.ui.propietario.PropietarioSosFragment;
import com.autohub.mobile.ui.propietario.PropietarioTalleresFragment;
import com.autohub.mobile.ui.superadmin.SuperAdminResenasFragment;
import com.autohub.mobile.ui.superadmin.SuperAdminResumenFragment;
import com.autohub.mobile.ui.superadmin.SuperAdminTalleresFragment;
import com.autohub.mobile.ui.taller.AdminEquipoFragment;
import com.autohub.mobile.ui.taller.AdminInventarioFragment;
import com.autohub.mobile.ui.taller.AdminOrdenesFragment;
import com.autohub.mobile.ui.taller.AdminPresupuestosFragment;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.json.JSONArray;

import java.util.List;

public class MainActivity extends AppCompatActivity {
    private ApiClient api;
    private SessionManager session;
    private User user;
    private BottomNavigationView bottomNav;
    private TextView tvRoleSubtitle;
    private TextView btnProfile;
    private Fragment currentFragment;
    private Integer pendingSosVehiculoId;
    private int homeTabId = R.id.nav_prop_garage;
    private long lastBackPressMs = 0L;

    private final Handler badgeHandler = new Handler(Looper.getMainLooper());
    private final Runnable badgePoll = new Runnable() {
        @Override
        public void run() {
            refreshSosBadge();
            badgeHandler.postDelayed(this, 10000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        api = new ApiClient(this);
        session = api.getSession();
        user = session.getUser();
        if (user == null) {
            goToAuth();
            return;
        }

        setContentView(R.layout.activity_main);
        View rootLayout = findViewById(R.id.mainRootLayout);
        View bottomDivider = findViewById(R.id.bottomNavDivider);
        tvRoleSubtitle = findViewById(R.id.tvTopRoleSubtitle);
        btnProfile = findViewById(R.id.btnTopProfile);
        bottomNav = findViewById(R.id.bottomNav);

        ViewCompat.setOnApplyWindowInsetsListener(rootLayout, (v, windowInsets) -> {
            Insets sysBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            boolean imeVisible = windowInsets.isVisible(WindowInsetsCompat.Type.ime());

            int bottomPad = imeVisible ? Math.max(sysBars.bottom, ime.bottom) : sysBars.bottom;
            v.setPadding(sysBars.left, sysBars.top, sysBars.right, bottomPad);

            bottomNav.setVisibility(imeVisible ? View.GONE : View.VISIBLE);
            bottomDivider.setVisibility(imeVisible ? View.GONE : View.VISIBLE);

            if (imeVisible) {
                View focused = getCurrentFocus();
                if (focused != null) {
                    focused.postDelayed(() -> {
                        Rect r = new Rect(0, 0, focused.getWidth(), focused.getHeight());
                        focused.requestRectangleOnScreen(r, false);
                    }, 80);
                }
            }
            return WindowInsetsCompat.CONSUMED;
        });

        updateHeaderUser();

        findViewById(R.id.btnTopRefresh).setOnClickListener(v -> {
            if (currentFragment instanceof Refreshable) {
                ((Refreshable) currentFragment).refreshData();
            }
        });

        findViewById(R.id.btnTopComparativa).setOnClickListener(v ->
                new ComparativaBottomSheet().show(getSupportFragmentManager(), "comparativa"));

        btnProfile.setOnClickListener(v -> {
            PerfilBottomSheet sheet = new PerfilBottomSheet();
            sheet.setListener(new PerfilBottomSheet.Listener() {
                @Override
                public void onUserUpdated(User updated) {
                    user = updated;
                    updateHeaderUser();
                }

                @Override
                public void onLogoutRequested() {
                    session.clearSession();
                    goToAuth();
                }
            });
            sheet.show(getSupportFragmentManager(), "perfil");
        });

        setupNavigationForRole();
        refreshSosBadge();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (bottomNav != null && bottomNav.getSelectedItemId() != homeTabId) {
                    bottomNav.setSelectedItemId(homeTabId);
                    return;
                }
                long now = System.currentTimeMillis();
                if (now - lastBackPressMs < 2000L) {
                    finish();
                } else {
                    lastBackPressMs = now;
                    Toast.makeText(MainActivity.this, "Tocá atrás de nuevo para salir", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        badgeHandler.postDelayed(badgePoll, 10000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        badgeHandler.removeCallbacks(badgePoll);
    }

    private void refreshSosBadge() {
        if (user == null || bottomNav == null) return;
        String role = user.normalizedRole();
        if (!"propietario".equals(role) && !"asistencia".equals(role)) return;

        Integer provId = "asistencia".equals(role) ? (user.proveedorId != null ? user.proveedorId : 1) : null;
        Integer userId = "propietario".equals(role) ? user.id : null;
        int itemId = "asistencia".equals(role) ? R.id.nav_asis_despacho : R.id.nav_prop_sos;

        api.getAsistencias(provId, userId, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (isFinishing() || isDestroyed()) return;
                List<SolicitudAsistencia> list = SolicitudAsistencia.listFromJson(data);
                int count = 0;
                for (SolicitudAsistencia a : list) {
                    if (a.isActiva()) count++;
                }
                if (count > 0) {
                    BadgeDrawable badge = bottomNav.getOrCreateBadge(itemId);
                    badge.setBackgroundColor(ContextCompat.getColor(MainActivity.this, R.color.sos_red));
                    badge.setBadgeTextColor(ContextCompat.getColor(MainActivity.this, R.color.white));
                    badge.setNumber(count);
                    badge.setVisible(true);
                } else {
                    bottomNav.removeBadge(itemId);
                }
            }

            @Override
            public void onError(String message) {}
        });
    }

    private void updateHeaderUser() {
        tvRoleSubtitle.setText(UiFormatters.roleLabel(user.rol) + " • " + user.nombreCompleto);
        btnProfile.setText(UiFormatters.initials(user.nombreCompleto));
    }

    private void setupNavigationForRole() {
        String role = user.normalizedRole();
        bottomNav.getMenu().clear();

        if ("admin_taller".equals(role)) {
            homeTabId = R.id.nav_taller_ordenes;
            bottomNav.inflateMenu(R.menu.menu_admin_taller);
            bottomNav.setOnItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id == R.id.nav_taller_ordenes) showFragment(new AdminOrdenesFragment());
                else if (id == R.id.nav_taller_cotizar) showFragment(new AdminPresupuestosFragment());
                else if (id == R.id.nav_taller_inventario) showFragment(AdminInventarioFragment.newInstance(false));
                else if (id == R.id.nav_taller_equipo) showFragment(new AdminEquipoFragment());
                return true;
            });
            bottomNav.setSelectedItemId(R.id.nav_taller_ordenes);
        } else if ("mecanico".equals(role)) {
            homeTabId = R.id.nav_mec_rampa;
            bottomNav.inflateMenu(R.menu.menu_mecanico);
            bottomNav.setOnItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id == R.id.nav_mec_rampa) showFragment(new MecanicoRampaFragment());
                else if (id == R.id.nav_mec_inventario) showFragment(AdminInventarioFragment.newInstance(true));
                return true;
            });
            bottomNav.setSelectedItemId(R.id.nav_mec_rampa);
        } else if ("asistencia".equals(role)) {
            homeTabId = R.id.nav_asis_despacho;
            bottomNav.inflateMenu(R.menu.menu_asistencia);
            bottomNav.setOnItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id == R.id.nav_asis_despacho) showFragment(AsistenciaDispatchFragment.newInstance(false));
                else if (id == R.id.nav_asis_historial) showFragment(AsistenciaDispatchFragment.newInstance(true));
                return true;
            });
            bottomNav.setSelectedItemId(R.id.nav_asis_despacho);
        } else if ("super_admin".equals(role)) {
            homeTabId = R.id.nav_sa_resumen;
            bottomNav.inflateMenu(R.menu.menu_super_admin);
            bottomNav.setOnItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id == R.id.nav_sa_resumen) showFragment(new SuperAdminResumenFragment());
                else if (id == R.id.nav_sa_talleres) showFragment(new SuperAdminTalleresFragment());
                else if (id == R.id.nav_sa_resenas) showFragment(new SuperAdminResenasFragment());
                return true;
            });
            bottomNav.setSelectedItemId(R.id.nav_sa_resumen);
        } else {
            homeTabId = R.id.nav_prop_garage;
            bottomNav.inflateMenu(R.menu.menu_propietario);
            bottomNav.setOnItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id == R.id.nav_prop_garage) showFragment(new PropietarioGarageFragment());
                else if (id == R.id.nav_prop_presupuestos) showFragment(new PropietarioPresupuestosFragment());
                else if (id == R.id.nav_prop_talleres) showFragment(new PropietarioTalleresFragment());
                else if (id == R.id.nav_prop_sos) {
                    PropietarioSosFragment f = new PropietarioSosFragment();
                    if (pendingSosVehiculoId != null) {
                        f.setPreselectedVehiculoId(pendingSosVehiculoId);
                        pendingSosVehiculoId = null;
                    }
                    showFragment(f);
                }
                return true;
            });
            bottomNav.setSelectedItemId(R.id.nav_prop_garage);
        }
    }

    public void openPropietarioSosTab(int vehiculoId) {
        this.pendingSosVehiculoId = vehiculoId;
        bottomNav.setSelectedItemId(R.id.nav_prop_sos);
    }

    private void showFragment(Fragment fragment) {
        this.currentFragment = fragment;
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    private void goToAuth() {
        startActivity(new Intent(this, AuthActivity.class));
        finish();
    }
}
