package com.autohub.mobile.ui.main;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import com.autohub.mobile.R;
import com.autohub.mobile.data.ApiClient;
import com.autohub.mobile.data.NotificationCenter;
import com.autohub.mobile.data.NotificationHelper;
import com.autohub.mobile.data.NotificationSyncWorker;
import com.autohub.mobile.data.SessionManager;
import com.autohub.mobile.data.UiFormatters;
import com.autohub.mobile.model.SolicitudAsistencia;
import com.autohub.mobile.model.User;
import com.autohub.mobile.ui.asistencia.AsistenciaDashboardFragment;
import com.autohub.mobile.ui.auth.AuthActivity;
import com.autohub.mobile.ui.common.NotificationsBottomSheet;
import com.autohub.mobile.ui.common.PerfilBottomSheet;
import com.autohub.mobile.ui.common.Refreshable;
import com.autohub.mobile.ui.planes.PlanesFragment;
import com.autohub.mobile.ui.propietario.PropietarioGarageFragment;
import com.autohub.mobile.ui.propietario.PropietarioSosFragment;
import com.autohub.mobile.ui.superadmin.SuperAdminEstadisticasFragment;
import com.autohub.mobile.ui.superadmin.SuperAdminProveedoresFragment;
import com.autohub.mobile.ui.superadmin.SuperAdminTalleresFragment;
import com.autohub.mobile.ui.taller.OrdenesTrabajoFragment;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.json.JSONArray;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    private ApiClient api;
    private SessionManager session;
    private User user;
    private BottomNavigationView bottomNav;
    private View bottomDivider;
    private TextView tvRoleSubtitle;
    private TextView btnProfile;
    private TextView tvNotifBadge;
    private Fragment currentFragment;
    private Integer pendingSosVehiculoId;
    private boolean showBottomNav = true;
    private int homeTabId = R.id.nav_prop_garage;
    private long lastBackPressMs = 0L;

    private final ExecutorService notifSyncExecutor = Executors.newSingleThreadExecutor();
    private final ActivityResultLauncher<String> notifPermLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                updateBellBadge();
                if (granted) {
                    triggerNotificationSync();
                }
            });

    private final BroadcastReceiver notifReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateBellBadge();
        }
    };

    private final Handler badgeHandler = new Handler(Looper.getMainLooper());
    private final Runnable badgePoll = new Runnable() {
        @Override
        public void run() {
            refreshSosBadge();
            badgeHandler.postDelayed(this, 10000);
        }
    };
    private final Runnable notifPoll = new Runnable() {
        @Override
        public void run() {
            triggerNotificationSync();
            badgeHandler.postDelayed(this, 15000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        api = new ApiClient(this);
        session = api.getSession();
        user = session.getUser();
        if (user == null || !isSupportedMobileRole(user.normalizedRole())) {
            session.clearSession();
            goToAuth();
            return;
        }

        setContentView(R.layout.activity_main);
        View rootLayout = findViewById(R.id.mainRootLayout);
        bottomDivider = findViewById(R.id.bottomNavDivider);
        tvRoleSubtitle = findViewById(R.id.tvTopRoleSubtitle);
        btnProfile = findViewById(R.id.btnTopProfile);
        tvNotifBadge = findViewById(R.id.tvNotifBadge);
        bottomNav = findViewById(R.id.bottomNav);

        ViewCompat.setOnApplyWindowInsetsListener(rootLayout, (v, windowInsets) -> {
            Insets sysBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            boolean imeVisible = windowInsets.isVisible(WindowInsetsCompat.Type.ime());

            int bottomPad = imeVisible ? Math.max(sysBars.bottom, ime.bottom) : sysBars.bottom;
            v.setPadding(sysBars.left, sysBars.top, sysBars.right, bottomPad);

            int navVis = (showBottomNav && !imeVisible) ? View.VISIBLE : View.GONE;
            bottomNav.setVisibility(navVis);
            bottomDivider.setVisibility(navVis);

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
            triggerNotificationSync();
        });

        findViewById(R.id.btnTopNotifications).setOnClickListener(v -> openNotificationsSheet());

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
                    NotificationSyncWorker.cancel(MainActivity.this);
                    session.clearSession();
                    goToAuth();
                }
            });
            sheet.show(getSupportFragmentManager(), "perfil");
        });

        NotificationHelper.ensureChannels(this);
        requestNotificationPermissionIfNeeded();
        NotificationSyncWorker.schedulePeriodic(this);

        setupNavigationForRole();
        refreshSosBadge();
        updateBellBadge();
        triggerNotificationSync();
        handleNotificationLaunchIntent(getIntent());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (showBottomNav && bottomNav != null && bottomNav.getSelectedItemId() != homeTabId) {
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

    private boolean isSupportedMobileRole(String role) {
        return "propietario".equals(role)
                || "admin_taller".equals(role)
                || "mecanico".equals(role)
                || "asistencia".equals(role)
                || "super_admin".equals(role);
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleNotificationLaunchIntent(intent);
    }

    @Override
    protected void onResume() {
        super.onResume();
        ContextCompat.registerReceiver(
                this,
                notifReceiver,
                new IntentFilter(NotificationCenter.ACTION_NOTIFICATIONS_UPDATED),
                ContextCompat.RECEIVER_NOT_EXPORTED
        );
        updateBellBadge();
        if ("propietario".equals(user != null ? user.normalizedRole() : "")) {
            badgeHandler.postDelayed(badgePoll, 10000);
        }
        badgeHandler.postDelayed(notifPoll, 15000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            unregisterReceiver(notifReceiver);
        } catch (IllegalArgumentException ignored) {}
        badgeHandler.removeCallbacks(badgePoll);
        badgeHandler.removeCallbacks(notifPoll);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        notifSyncExecutor.shutdownNow();
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    private void triggerNotificationSync() {
        if (user == null || isFinishing() || isDestroyed()) return;
        notifSyncExecutor.execute(() -> {
            NotificationCenter.syncNowSync(getApplicationContext());
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    updateBellBadge();
                }
            });
        });
    }

    private void updateBellBadge() {
        if (tvNotifBadge == null || user == null) return;
        int unread = NotificationCenter.getUnreadCount(this, user.id);
        if (unread > 0) {
            tvNotifBadge.setText(unread > 99 ? "99+" : String.valueOf(unread));
            tvNotifBadge.setVisibility(View.VISIBLE);
        } else {
            tvNotifBadge.setVisibility(View.GONE);
        }
    }

    private void openNotificationsSheet() {
        NotificationsBottomSheet sheet = new NotificationsBottomSheet();
        sheet.setListener(new NotificationsBottomSheet.Listener() {
            @Override
            public void onInboxChanged() {
                updateBellBadge();
            }

            @Override
            public void onNotificationClicked(NotificationCenter.NotifItem item) {
                navigateToTargetTab(item.targetTab);
            }

            @Override
            public void onEnableSystemNotificationsRequested() {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        && ContextCompat.checkSelfPermission(MainActivity.this, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED
                        && shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                } else {
                    Intent settingsIntent = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
                    try {
                        startActivity(settingsIntent);
                    } catch (Exception e) {
                        Intent appInfo = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:" + getPackageName()));
                        startActivity(appInfo);
                    }
                }
            }
        });
        sheet.show(getSupportFragmentManager(), "notifications_inbox");
    }

    private void handleNotificationLaunchIntent(Intent intent) {
        if (intent == null) return;
        if (intent.getBooleanExtra(NotificationHelper.EXTRA_OPEN_NOTIFICATIONS, false)) {
            String tab = intent.getStringExtra(NotificationHelper.EXTRA_TARGET_TAB);
            intent.removeExtra(NotificationHelper.EXTRA_OPEN_NOTIFICATIONS);
            if (tab != null && !tab.isEmpty()) {
                navigateToTargetTab(tab);
            } else {
                openNotificationsSheet();
            }
        }
    }

    private void navigateToTargetTab(String targetTab) {
        if (targetTab == null || targetTab.isEmpty() || bottomNav == null || !showBottomNav) return;
        String role = user != null ? user.normalizedRole() : "";
        if ("propietario".equals(role)) {
            if ("sos".equals(targetTab)) {
                bottomNav.setSelectedItemId(R.id.nav_prop_sos);
            } else if ("garage".equals(targetTab)) {
                bottomNav.setSelectedItemId(R.id.nav_prop_garage);
            }
        } else if ("super_admin".equals(role) && "talleres".equals(targetTab)) {
            bottomNav.setSelectedItemId(R.id.nav_sa_talleres);
        }
    }

    private void refreshSosBadge() {
        if (user == null || bottomNav == null || !showBottomNav) return;
        if (!"propietario".equals(user.normalizedRole())) return;

        api.getAsistencias(null, user.id, new ApiClient.Callback<JSONArray>() {
            @Override
            public void onSuccess(JSONArray data) {
                if (isFinishing() || isDestroyed()) return;
                List<SolicitudAsistencia> list = SolicitudAsistencia.listFromJson(data);
                int count = 0;
                for (SolicitudAsistencia a : list) {
                    if (a.isActiva()) count++;
                }
                if (count > 0) {
                    BadgeDrawable badge = bottomNav.getOrCreateBadge(R.id.nav_prop_sos);
                    badge.setBackgroundColor(ContextCompat.getColor(MainActivity.this, R.color.sos_red));
                    badge.setBadgeTextColor(ContextCompat.getColor(MainActivity.this, R.color.white));
                    badge.setNumber(count);
                    badge.setVisible(true);
                } else {
                    bottomNav.removeBadge(R.id.nav_prop_sos);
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
            showBottomNav = false;
            bottomNav.setVisibility(View.GONE);
            bottomDivider.setVisibility(View.GONE);
            showFragment(OrdenesTrabajoFragment.newInstance(true));
        } else if ("mecanico".equals(role)) {
            showBottomNav = false;
            bottomNav.setVisibility(View.GONE);
            bottomDivider.setVisibility(View.GONE);
            showFragment(OrdenesTrabajoFragment.newInstance(false));
        } else if ("asistencia".equals(role)) {
            showBottomNav = false;
            bottomNav.setVisibility(View.GONE);
            bottomDivider.setVisibility(View.GONE);
            showFragment(new AsistenciaDashboardFragment());
        } else if ("super_admin".equals(role)) {
            showBottomNav = true;
            bottomNav.setVisibility(View.VISIBLE);
            bottomDivider.setVisibility(View.VISIBLE);
            homeTabId = R.id.nav_sa_talleres;
            bottomNav.inflateMenu(R.menu.menu_super_admin);
            bottomNav.setOnItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id == R.id.nav_sa_talleres) {
                    showFragment(new SuperAdminTalleresFragment());
                } else if (id == R.id.nav_sa_proveedores) {
                    showFragment(new SuperAdminProveedoresFragment());
                } else if (id == R.id.nav_sa_planes) {
                    showFragment(new PlanesFragment());
                } else if (id == R.id.nav_sa_estadisticas) {
                    showFragment(new SuperAdminEstadisticasFragment());
                }
                return true;
            });
            bottomNav.setSelectedItemId(R.id.nav_sa_talleres);
        } else {
            showBottomNav = true;
            bottomNav.setVisibility(View.VISIBLE);
            bottomDivider.setVisibility(View.VISIBLE);
            homeTabId = R.id.nav_prop_garage;
            bottomNav.inflateMenu(R.menu.menu_propietario);
            bottomNav.setOnItemSelectedListener(item -> {
                int id = item.getItemId();
                if (id == R.id.nav_prop_garage) {
                    showFragment(new PropietarioGarageFragment());
                } else if (id == R.id.nav_prop_planes) {
                    showFragment(new PlanesFragment());
                } else if (id == R.id.nav_prop_sos) {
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
        if (bottomNav != null) {
            bottomNav.setSelectedItemId(R.id.nav_prop_sos);
        }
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
