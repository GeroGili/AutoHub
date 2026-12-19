package com.autohub.mobile.data;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import com.autohub.mobile.model.NotificacionMantenimiento;
import com.autohub.mobile.model.OrdenTrabajo;
import com.autohub.mobile.model.SolicitudAsistencia;
import com.autohub.mobile.model.Taller;
import com.autohub.mobile.model.User;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * Persists per-user notification inbox items and tracks backend state deltas
 * to trigger Android system notifications without duplicates.
 */
public class NotificationCenter {
    public static final String ACTION_NOTIFICATIONS_UPDATED = "com.autohub.mobile.NOTIFICATIONS_UPDATED";
    private static final String KEY_ITEMS = "items_json";
    private static final String KEY_STATES = "states_json";
    private static final String KEY_INITIALIZED = "initialized";
    private static final int MAX_ITEMS = 50;

    public static class NotifItem {
        public String id;
        public String title;
        public String message;
        public String category;
        public String targetTab;
        public long timestampMs;
        public boolean read;
        public boolean highPriority;

        public JSONObject toJson() {
            JSONObject o = new JSONObject();
            try {
                o.put("id", id);
                o.put("title", title);
                o.put("message", message);
                o.put("category", category);
                o.put("target_tab", targetTab != null ? targetTab : "");
                o.put("timestamp_ms", timestampMs);
                o.put("read", read);
                o.put("high_priority", highPriority);
            } catch (Exception ignored) {}
            return o;
        }

        public static NotifItem fromJson(JSONObject o) {
            NotifItem item = new NotifItem();
            item.id = o.optString("id", "");
            item.title = o.optString("title", "");
            item.message = o.optString("message", "");
            item.category = o.optString("category", "General");
            item.targetTab = o.optString("target_tab", "");
            item.timestampMs = o.optLong("timestamp_ms", System.currentTimeMillis());
            item.read = o.optBoolean("read", false);
            item.highPriority = o.optBoolean("high_priority", false);
            return item;
        }
    }

    private static SharedPreferences prefsFor(Context context, int userId) {
        return context.getApplicationContext()
                .getSharedPreferences("autohub_notif_" + userId, Context.MODE_PRIVATE);
    }

    public static synchronized List<NotifItem> getItems(Context context, int userId) {
        List<NotifItem> out = new ArrayList<>();
        if (context == null || userId <= 0) return out;
        String raw = prefsFor(context, userId).getString(KEY_ITEMS, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) out.add(NotifItem.fromJson(o));
            }
        } catch (Exception ignored) {}
        return out;
    }

    public static synchronized int getUnreadCount(Context context, int userId) {
        int count = 0;
        for (NotifItem item : getItems(context, userId)) {
            if (!item.read) count++;
        }
        return count;
    }

    public static synchronized void markRead(Context context, int userId, String itemId) {
        if (context == null || userId <= 0 || itemId == null) return;
        List<NotifItem> items = getItems(context, userId);
        boolean changed = false;
        for (NotifItem item : items) {
            if (itemId.equals(item.id) && !item.read) {
                item.read = true;
                changed = true;
            }
        }
        if (changed) saveItems(context, userId, items);
    }

    public static synchronized void markAllRead(Context context, int userId) {
        if (context == null || userId <= 0) return;
        List<NotifItem> items = getItems(context, userId);
        boolean changed = false;
        for (NotifItem item : items) {
            if (!item.read) {
                item.read = true;
                changed = true;
            }
        }
        if (changed) saveItems(context, userId, items);
    }

    public static synchronized void clearAll(Context context, int userId) {
        if (context == null || userId <= 0) return;
        saveItems(context, userId, new ArrayList<>());
    }

    private static void saveItems(Context context, int userId, List<NotifItem> items) {
        JSONArray arr = new JSONArray();
        int limit = Math.min(items.size(), MAX_ITEMS);
        for (int i = 0; i < limit; i++) {
            arr.put(items.get(i).toJson());
        }
        prefsFor(context, userId).edit().putString(KEY_ITEMS, arr.toString()).apply();
        notifyUiUpdated(context);
    }

    private static void notifyUiUpdated(Context context) {
        Intent intent = new Intent(ACTION_NOTIFICATIONS_UPDATED);
        intent.setPackage(context.getPackageName());
        context.sendBroadcast(intent);
    }

    /**
     * Synchronizes backend endpoints for the currently logged-in user, stores new inbox items,
     * and dispatches Android OS notifications for newly detected alerts or transitions.
     * Must be called off the main thread.
     */
    public static int syncNowSync(Context context) {
        if (context == null) return 0;
        ApiClient api = new ApiClient(context);
        User user = api.getSession().getUser();
        if (user == null || user.id <= 0) return 0;

        String role = user.normalizedRole();
        List<NotifItem> generated = new ArrayList<>();

        synchronized (NotificationCenter.class) {
            SharedPreferences prefs = prefsFor(context, user.id);
            boolean initialized = prefs.getBoolean(KEY_INITIALIZED, false);
            JSONObject prevStates = loadStates(prefs);
            JSONObject nextStates = new JSONObject();

            if ("propietario".equals(role)) {
                collectPropietarioMant(api, user, prevStates, nextStates, generated);
                collectPropietarioSos(api, user, prevStates, nextStates, generated);
            } else if ("asistencia".equals(role)) {
                collectProveedorSos(api, user, prevStates, nextStates, generated);
            } else if ("admin_taller".equals(role) || "mecanico".equals(role)) {
                collectTallerOrdenes(api, user, initialized, prevStates, nextStates, generated);
            } else if ("super_admin".equals(role)) {
                collectSuperAdminTalleres(api, prevStates, nextStates, generated);
            }

            if (!generated.isEmpty()) {
                List<NotifItem> existing = getItems(context, user.id);
                List<NotifItem> merged = new ArrayList<>(generated);
                merged.addAll(existing);
                saveItems(context, user.id, merged);
            } else if (!initialized) {
                notifyUiUpdated(context);
            }

            prefs.edit()
                    .putString(KEY_STATES, nextStates.toString())
                    .putBoolean(KEY_INITIALIZED, true)
                    .apply();
        }

        // Dispatch Android OS notifications outside lock; cap burst on first sync
        int osCap = Math.min(generated.size(), 3);
        for (int i = 0; i < osCap; i++) {
            NotifItem item = generated.get(i);
            int notifId = item.id.hashCode();
            NotificationHelper.showSystemNotification(
                    context,
                    notifId,
                    item.title,
                    item.message,
                    item.highPriority,
                    item.targetTab
            );
        }
        if (generated.size() > 3) {
            NotificationHelper.showSystemNotification(
                    context,
                    "summary".hashCode(),
                    "AutoHub: " + generated.size() + " alertas nuevas",
                    "Tocá para ver todas las notificaciones en tu bandeja.",
                    false,
                    ""
            );
        }
        return generated.size();
    }

    private static JSONObject loadStates(SharedPreferences prefs) {
        try {
            return new JSONObject(prefs.getString(KEY_STATES, "{}"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private static void collectPropietarioMant(
            ApiClient api, User user, JSONObject prevStates, JSONObject nextStates, List<NotifItem> out) {
        JSONArray arr = api.fetchArraySync("/notificaciones-mantenimiento?usuario_id=" + user.id);
        if (arr == null) {
            copyPrefix(prevStates, nextStates, "mant_");
            return;
        }
        List<NotificacionMantenimiento> list = NotificacionMantenimiento.listFromJson(arr);
        long now = System.currentTimeMillis();
        for (NotificacionMantenimiento n : list) {
            for (NotificacionMantenimiento.Item m : n.mantenimientos) {
                String key = "mant_" + m.mantenimientoId;
                String cur = m.estado != null ? m.estado : "proximo";
                putSafe(nextStates, key, cur);
                String prev = prevStates.optString(key, "");
                if (!cur.equals(prev)) {
                    String title;
                    boolean urgent = "vencido".equals(cur) || "urgente".equals(cur);
                    if ("vencido".equals(cur)) {
                        title = "Service vencido: " + n.vehiculo;
                    } else if ("urgente".equals(cur)) {
                        title = "Service urgente: " + n.vehiculo;
                    } else {
                        title = "Próximo mantenimiento: " + n.vehiculo;
                    }
                    String detail = m.tipoServicio + " (" + n.patente + ") • "
                            + (m.kilometrosRestantes <= 0
                            ? "Vencido por " + UiFormatters.formatKm(Math.abs(m.kilometrosRestantes))
                            : "Faltan " + UiFormatters.formatKm(m.kilometrosRestantes));
                    out.add(makeItem(key + "_" + cur + "_" + now, title, detail, "Mantenimiento", "garage", urgent, now));
                }
            }
        }
    }

    private static void collectPropietarioSos(
            ApiClient api, User user, JSONObject prevStates, JSONObject nextStates, List<NotifItem> out) {
        JSONArray arr = api.fetchArraySync("/asistencias?usuario_id=" + user.id);
        if (arr == null) {
            copyPrefix(prevStates, nextStates, "sos_");
            return;
        }
        List<SolicitudAsistencia> list = SolicitudAsistencia.listFromJson(arr);
        long now = System.currentTimeMillis();
        for (SolicitudAsistencia a : list) {
            String key = "sos_" + a.id;
            String cur = a.estado != null ? a.estado : "solicitada";
            putSafe(nextStates, key, cur);
            String prev = prevStates.optString(key, "");
            boolean firstActive = prev.isEmpty() && a.isActiva();
            boolean changed = !prev.isEmpty() && !prev.equals(cur);
            if (firstActive || changed) {
                String title;
                String msg;
                if ("asignada".equals(cur)) {
                    title = "Auxilio aceptado";
                    msg = a.proveedorNombre + " tomó tu pedido (" + a.tipoAsistencia + "). ETA ~" + a.tiempoEstimadoMin + " min.";
                } else if ("en_camino".equals(cur)) {
                    title = "Móvil de auxilio en camino";
                    msg = a.proveedorNombre + " está yendo hacia " + a.direccionIncidente + " (~" + a.tiempoEstimadoMin + " min).";
                } else if ("en_lugar".equals(cur)) {
                    title = "El auxilio llegó al lugar";
                    msg = a.proveedorNombre + " arribó a " + a.direccionIncidente + ".";
                } else if ("finalizada".equals(cur)) {
                    title = "Auxilio finalizado";
                    msg = "Se cerró la asistencia para " + a.vehiculoInfo + ".";
                } else if ("cancelada".equals(cur)) {
                    title = "Solicitud SOS cancelada";
                    msg = "Tu pedido de " + a.tipoAsistencia + " fue cancelado.";
                } else {
                    title = "Emergencia SOS activa";
                    msg = "Aguardando confirmación de móvil para " + a.vehiculoInfo + ".";
                }
                out.add(makeItem(key + "_" + cur + "_" + now, title, msg, "SOS", "sos", true, now));
            }
        }
    }

    private static void collectProveedorSos(
            ApiClient api, User user, JSONObject prevStates, JSONObject nextStates, List<NotifItem> out) {
        int provId = user.proveedorId != null && user.proveedorId > 0 ? user.proveedorId : 1;
        JSONArray arr = api.fetchArraySync("/asistencias?proveedor_id=" + provId);
        if (arr == null) {
            copyPrefix(prevStates, nextStates, "prov_sos_");
            return;
        }
        List<SolicitudAsistencia> list = SolicitudAsistencia.listFromJson(arr);
        long now = System.currentTimeMillis();
        for (SolicitudAsistencia a : list) {
            String key = "prov_sos_" + a.id;
            String cur = a.estado != null ? a.estado : "solicitada";
            putSafe(nextStates, key, cur);
            String prev = prevStates.optString(key, "");
            boolean newPending = prev.isEmpty() && a.isActiva();
            boolean changed = !prev.isEmpty() && !prev.equals(cur);
            if (newPending || changed) {
                String title = "solicitada".equals(cur)
                        ? "Nueva emergencia SOS: " + a.tipoAsistencia
                        : "SOS #" + a.id + ": " + UiFormatters.formatAsistenciaEstado(cur);
                String msg = a.vehiculoInfo + " • " + a.direccionIncidente + " (" + a.usuarioNombre + ")";
                out.add(makeItem(key + "_" + cur + "_" + now, title, msg, "SOS", "", true, now));
            }
        }
    }

    private static void collectTallerOrdenes(
            ApiClient api, User user, boolean initialized, JSONObject prevStates, JSONObject nextStates, List<NotifItem> out) {
        int tallerId = user.tallerId != null && user.tallerId > 0 ? user.tallerId : 1;
        JSONArray arr = api.fetchArraySync("/ordenes?taller_id=" + tallerId);
        if (arr == null) {
            copyPrefix(prevStates, nextStates, "orden_");
            return;
        }
        List<OrdenTrabajo> list = OrdenTrabajo.listFromJson(arr);
        long now = System.currentTimeMillis();
        int initialCount = 0;
        for (OrdenTrabajo o : list) {
            String key = "orden_" + o.id;
            String cur = o.estado != null ? o.estado : "Ingresado";
            putSafe(nextStates, key, cur);
            String prev = prevStates.optString(key, "");
            boolean isActive = !"Entregado".equalsIgnoreCase(cur) && !"Finalizado".equalsIgnoreCase(cur);

            if (!initialized) {
                if (isActive && initialCount < 3) {
                    initialCount++;
                    out.add(makeItem(
                            key + "_" + cur + "_" + now,
                            "Orden activa " + o.numeroOrden,
                            o.vehiculoInfo + " • Estado: " + cur,
                            "Taller",
                            "",
                            false,
                            now
                    ));
                }
            } else if (!cur.equals(prev)) {
                String title = prev.isEmpty()
                        ? "Nueva orden " + o.numeroOrden
                        : "Orden " + o.numeroOrden + " → " + cur;
                String msg = o.vehiculoInfo + " • " + o.descripcionProblema;
                out.add(makeItem(key + "_" + cur + "_" + now, title, msg, "Taller", "", false, now));
            }
        }
    }

    private static void collectSuperAdminTalleres(
            ApiClient api, JSONObject prevStates, JSONObject nextStates, List<NotifItem> out) {
        JSONArray arr = api.fetchArraySync("/talleres?estado=pendiente");
        if (arr == null) {
            copyPrefix(prevStates, nextStates, "taller_pend_");
            return;
        }
        List<Taller> list = Taller.listFromJson(arr);
        long now = System.currentTimeMillis();
        for (Taller t : list) {
            String key = "taller_pend_" + t.id;
            putSafe(nextStates, key, "pendiente");
            String prev = prevStates.optString(key, "");
            if (prev.isEmpty()) {
                out.add(makeItem(
                        key + "_" + now,
                        "Taller pendiente de aprobación",
                        t.nombre + (t.rubroNombre.isEmpty() ? "" : " • " + t.rubroNombre),
                        "Red",
                        "talleres",
                        false,
                        now
                ));
            }
        }
    }

    private static NotifItem makeItem(
            String id, String title, String message, String category, String targetTab, boolean highPriority, long ts) {
        NotifItem item = new NotifItem();
        item.id = id;
        item.title = title;
        item.message = message;
        item.category = category;
        item.targetTab = targetTab;
        item.timestampMs = ts;
        item.read = false;
        item.highPriority = highPriority;
        return item;
    }

    private static void putSafe(JSONObject obj, String key, String val) {
        try {
            obj.put(key, val);
        } catch (Exception ignored) {}
    }

    private static void copyPrefix(JSONObject src, JSONObject dst, String prefix) {
        Iterator<String> keys = src.keys();
        while (keys.hasNext()) {
            String k = keys.next();
            if (k.startsWith(prefix)) {
                putSafe(dst, k, src.optString(k, ""));
            }
        }
    }

    public static String formatRelativeTime(long tsMs) {
        long diffSec = Math.max(0L, (System.currentTimeMillis() - tsMs) / 1000L);
        if (diffSec < 60) return "Ahora";
        if (diffSec < 3600) return String.format(Locale.ROOT, "Hace %d min", diffSec / 60);
        if (diffSec < 86400) return String.format(Locale.ROOT, "Hace %d h", diffSec / 3600);
        return String.format(Locale.ROOT, "Hace %d d", diffSec / 86400);
    }
}
