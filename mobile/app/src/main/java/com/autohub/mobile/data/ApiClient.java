package com.autohub.mobile.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ApiClient {
    public interface Callback<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    public static class HealthInfo {
        public String baseUrl;
        public String engine;
        public boolean isPostgres;
    }

    private final SessionManager session;
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public ApiClient(Context context) {
        this.session = new SessionManager(context);
    }

    public SessionManager getSession() {
        return session;
    }

    public void healthCheck(Callback<JSONObject> cb) {
        requestObject("GET", "/health", null, cb);
    }

    public void checkHealthAndDiscover(Callback<HealthInfo> cb) {
        executor.execute(() -> {
            String current = session.getBaseUrl();
            int firstTimeout = current.startsWith("https://") ? 7000 : 2500;
            HealthInfo info = probeSingle(current, firstTimeout);
            if (info != null) {
                postSuccess(cb, info);
                return;
            }
            String discovered = discoverWorkingBaseUrl();
            if (discovered != null) {
                session.setBaseUrl(discovered);
                HealthInfo found = probeSingle(discovered, 6000);
                if (found != null) {
                    postSuccess(cb, found);
                    return;
                }
            }
            postError(cb, "No se pudo conectar con " + current + ". Verificá tu conexión a internet o configurá otro servidor.");
        });
    }

    // ---------------- AUTH & USERS ----------------
    public void login(String email, String password, Callback<JSONObject> cb) {
        JSONObject body = new JSONObject();
        try {
            body.put("email", email);
            body.put("password", password);
        } catch (Exception ignored) {}
        requestObject("POST", "/auth/login", body, cb);
    }

    public void register(JSONObject body, Callback<JSONObject> cb) {
        requestObject("POST", "/auth/register", body, cb);
    }

    public void loginWithGoogle(String credential, Callback<JSONObject> cb) {
        JSONObject body = new JSONObject();
        try {
            body.put("credential", credential != null ? credential : JSONObject.NULL);
        } catch (Exception ignored) {}
        requestObject("POST", "/auth/google", body, cb);
    }

    public void cambiarPassword(String email, String actual, String nueva, Callback<JSONObject> cb) {
        JSONObject body = new JSONObject();
        try {
            body.put("email", email);
            body.put("password_actual", actual);
            body.put("password_nueva", nueva);
        } catch (Exception ignored) {}
        requestObject("POST", "/auth/cambiar-password", body, cb);
    }

    public void getUser(int userId, Callback<JSONObject> cb) {
        requestObject("GET", "/users/" + userId, null, cb);
    }

    public void updateUser(int userId, JSONObject body, Callback<JSONObject> cb) {
        requestObject("PUT", "/users/" + userId, body, cb);
    }

    public void getUsers(String rol, Integer tallerId, Callback<JSONArray> cb) {
        StringBuilder path = new StringBuilder("/users");
        String sep = "?";
        if (rol != null && !rol.isEmpty()) {
            path.append(sep).append("rol=").append(encode(rol));
            sep = "&";
        }
        if (tallerId != null) {
            path.append(sep).append("taller_id=").append(tallerId);
        }
        requestArray("GET", path.toString(), null, cb);
    }

    public void addMecanico(JSONObject body, Callback<JSONObject> cb) {
        requestObject("POST", "/mecanicos", body, cb);
    }

    // ---------------- VEHICULOS & HISTORIAL & MANTENIMIENTOS ----------------
    public void getVehiculos(Integer propietarioId, Callback<JSONArray> cb) {
        String path = propietarioId != null ? "/vehiculos?propietario_id=" + propietarioId : "/vehiculos";
        requestArray("GET", path, null, cb);
    }

    public void addVehiculo(JSONObject body, Callback<JSONObject> cb) {
        requestObject("POST", "/vehiculos", body, cb);
    }

    public void updateVehiculo(int id, JSONObject body, Callback<JSONObject> cb) {
        requestObject("PUT", "/vehiculos/" + id, body, cb);
    }

    public void deleteVehiculo(int id, Callback<JSONObject> cb) {
        requestObject("DELETE", "/vehiculos/" + id, null, cb);
    }

    public void getHistorial(int vehiculoId, Callback<JSONObject> cb) {
        requestObject("GET", "/historial/" + vehiculoId, null, cb);
    }

    public void getMantenimientos(Integer vehiculoId, Callback<JSONArray> cb) {
        String path = vehiculoId != null ? "/mantenimientos?vehiculo_id=" + vehiculoId : "/mantenimientos";
        requestArray("GET", path, null, cb);
    }

    public void addMantenimiento(JSONObject body, Callback<JSONObject> cb) {
        requestObject("POST", "/mantenimientos", body, cb);
    }

    public void getNotificacionesMantenimiento(int usuarioId, Callback<JSONArray> cb) {
        requestArray("GET", "/notificaciones-mantenimiento?usuario_id=" + usuarioId, null, cb);
    }

    public void confirmarNotificacionesMantenimiento(int usuarioId, int vehiculoId, JSONArray ids, Callback<JSONObject> cb) {
        JSONObject body = new JSONObject();
        try {
            body.put("usuario_id", usuarioId);
            body.put("vehiculo_id", vehiculoId);
            body.put("mantenimiento_ids", ids);
        } catch (Exception ignored) {}
        requestObject("POST", "/notificaciones-mantenimiento/realizado", body, cb);
    }

    // ---------------- PRESUPUESTOS ----------------
    public void getPresupuestos(Integer tallerId, Integer propietarioId, Callback<JSONArray> cb) {
        StringBuilder path = new StringBuilder("/presupuestos");
        String sep = "?";
        if (tallerId != null) {
            path.append(sep).append("taller_id=").append(tallerId);
            sep = "&";
        }
        if (propietarioId != null) {
            path.append(sep).append("propietario_id=").append(propietarioId);
        }
        requestArray("GET", path.toString(), null, cb);
    }

    public void addPresupuesto(JSONObject body, Callback<JSONObject> cb) {
        requestObject("POST", "/presupuestos", body, cb);
    }

    public void updatePresupuesto(int id, JSONObject body, Callback<JSONObject> cb) {
        requestObject("PUT", "/presupuestos/" + id, body, cb);
    }

    // ---------------- ORDENES DE TRABAJO ----------------
    public void getOrdenes(Integer tallerId, Integer mecanicoId, Callback<JSONArray> cb) {
        StringBuilder path = new StringBuilder("/ordenes");
        String sep = "?";
        if (tallerId != null) {
            path.append(sep).append("taller_id=").append(tallerId);
            sep = "&";
        }
        if (mecanicoId != null) {
            path.append(sep).append("mecanico_id=").append(mecanicoId);
        }
        requestArray("GET", path.toString(), null, cb);
    }

    public void addOrden(JSONObject body, Callback<JSONObject> cb) {
        requestObject("POST", "/ordenes", body, cb);
    }

    public void updateOrden(int id, JSONObject body, Callback<JSONObject> cb) {
        requestObject("PUT", "/ordenes/" + id, body, cb);
    }

    // ---------------- INVENTARIO ----------------
    public void getInventario(Integer tallerId, Callback<JSONArray> cb) {
        String path = tallerId != null ? "/inventario?taller_id=" + tallerId : "/inventario";
        requestArray("GET", path, null, cb);
    }

    public void addInventario(JSONObject body, Callback<JSONObject> cb) {
        requestObject("POST", "/inventario", body, cb);
    }

    public void updateInventario(int id, JSONObject body, Callback<JSONObject> cb) {
        requestObject("PUT", "/inventario/" + id, body, cb);
    }

    // ---------------- ASISTENCIA SOS & PROVEEDORES ----------------
    public void getAsistencias(Integer proveedorId, Integer usuarioId, Callback<JSONArray> cb) {
        StringBuilder path = new StringBuilder("/asistencias");
        String sep = "?";
        if (proveedorId != null) {
            path.append(sep).append("proveedor_id=").append(proveedorId);
            sep = "&";
        }
        if (usuarioId != null) {
            path.append(sep).append("usuario_id=").append(usuarioId);
        }
        requestArray("GET", path.toString(), null, cb);
    }

    public void solicitarAsistencia(JSONObject body, Callback<JSONObject> cb) {
        requestObject("POST", "/asistencias", body, cb);
    }

    public void updateAsistencia(int id, JSONObject body, Callback<JSONObject> cb) {
        requestObject("PUT", "/asistencias/" + id, body, cb);
    }

    public void getProveedores(Callback<JSONArray> cb) {
        requestArray("GET", "/proveedores", null, cb);
    }

    public void addProveedor(JSONObject body, Callback<JSONObject> cb) {
        requestObject("POST", "/proveedores", body, cb);
    }

    public void updateProveedor(int id, JSONObject body, Callback<JSONObject> cb) {
        requestObject("PUT", "/proveedores/" + id, body, cb);
    }

    // ---------------- TALLERES, CALIFICACIONES & STATS ----------------
    public void getTalleres(String estado, Callback<JSONArray> cb) {
        String path = (estado != null && !estado.isEmpty()) ? "/talleres?estado=" + encode(estado) : "/talleres";
        requestArray("GET", path, null, cb);
    }

    public void addTaller(JSONObject body, Callback<JSONObject> cb) {
        requestObject("POST", "/talleres", body, cb);
    }

    public void updateTaller(int id, JSONObject body, Callback<JSONObject> cb) {
        requestObject("PUT", "/talleres/" + id, body, cb);
    }

    // ---------------- RUBROS ----------------
    public void getRubros(boolean soloActivos, String tipo, Callback<JSONArray> cb) {
        StringBuilder path = new StringBuilder("/rubros");
        String sep = "?";
        if (soloActivos) {
            path.append(sep).append("solo_activos=true");
            sep = "&";
        }
        if (tipo != null && !tipo.trim().isEmpty()) {
            path.append(sep).append("tipo=").append(encode(tipo.trim()));
        }
        requestArray("GET", path.toString(), null, cb);
    }

    public void addRubro(JSONObject body, Callback<JSONObject> cb) {
        requestObject("POST", "/rubros", body, cb);
    }

    public void updateRubro(int id, JSONObject body, Callback<JSONObject> cb) {
        requestObject("PUT", "/rubros/" + id, body, cb);
    }

    public void deleteRubro(int id, int adminUserId, Callback<JSONObject> cb) {
        requestObject("DELETE", "/rubros/" + id + "?admin_user_id=" + adminUserId, null, cb);
    }

    public void getCalificaciones(Integer tallerId, Callback<JSONArray> cb) {
        String path = tallerId != null ? "/calificaciones?taller_id=" + tallerId : "/calificaciones";
        requestArray("GET", path, null, cb);
    }

    public void addCalificacion(JSONObject body, Callback<JSONObject> cb) {
        requestObject("POST", "/calificaciones", body, cb);
    }

    public void moderarCalificacion(int id, boolean moderado, Callback<JSONObject> cb) {
        JSONObject body = new JSONObject();
        try {
            body.put("moderado", moderado);
        } catch (Exception ignored) {}
        requestObject("PUT", "/calificaciones/" + id + "/moderar", body, cb);
    }

    public void getStats(Callback<JSONObject> cb) {
        requestObject("GET", "/dashboard/stats", null, cb);
    }

    public void getSuperAdminUsoSuscripciones(int adminUserId, String mes, Callback<JSONObject> cb) {
        StringBuilder path = new StringBuilder("/superadmin/suscripciones-uso?admin_user_id=").append(adminUserId);
        if (mes != null && !mes.trim().isEmpty()) {
            path.append("&mes=").append(encode(mes.trim()));
        }
        requestObject("GET", path.toString(), null, cb);
    }

    // ---------------- PLANES, CONSUMO & MERCADO PAGO ----------------
    public void getSuscripciones(Integer userId, String publico, Callback<JSONArray> cb) {
        StringBuilder path = new StringBuilder("/suscripciones");
        String sep = "?";
        if (userId != null) {
            path.append(sep).append("user_id=").append(userId);
            sep = "&";
        }
        if (publico != null && !publico.trim().isEmpty()) {
            path.append(sep).append("publico=").append(encode(publico.trim()));
        }
        requestArray("GET", path.toString(), null, cb);
    }

    public void getConsumoUsuario(int userId, Callback<JSONObject> cb) {
        requestObject("GET", "/users/" + userId + "/consumo", null, cb);
    }

    public void updateSuscripcionPlan(int planId, JSONObject body, Callback<JSONObject> cb) {
        requestObject("PUT", "/suscripciones/" + planId, body, cb);
    }

    public void updateUserSuscripcion(int userId, JSONObject body, Callback<JSONObject> cb) {
        requestObject("PUT", "/users/" + userId + "/suscripcion", body, cb);
    }

    public void upgradePlanPropietario(int userId, JSONObject body, Callback<JSONObject> cb) {
        requestObject("POST", "/users/" + userId + "/upgrade-plan", body, cb);
    }

    public void crearOrdenMercadoPago(JSONObject body, Callback<JSONObject> cb) {
        requestObject("POST", "/pagos/mercadopago/orden", body, cb);
    }

    public void confirmarOrdenMercadoPago(JSONObject body, Callback<JSONObject> cb) {
        requestObject("POST", "/pagos/mercadopago/confirmar", body, cb);
    }

    public void getHistorialPagos(Integer usuarioId, Integer adminUserId, Callback<JSONObject> cb) {
        StringBuilder path = new StringBuilder("/pagos/historial");
        String sep = "?";
        if (usuarioId != null) {
            path.append(sep).append("usuario_id=").append(usuarioId);
            sep = "&";
        }
        if (adminUserId != null) {
            path.append(sep).append("admin_user_id=").append(adminUserId);
        }
        requestObject("GET", path.toString(), null, cb);
    }

    // ---------------- HTTP CORE + AUTO DISCOVERY ----------------
    /**
     * Executes a synchronous GET returning a JSONArray for background workers.
     * Returns null on network or parse error without throwing.
     */
    public JSONArray fetchArraySync(String path) {
        HttpResult res = executeWithFailover("GET", path, null);
        if (!res.ok || res.body == null) return null;
        try {
            String trimmed = res.body.trim();
            if (trimmed.startsWith("[")) {
                return new JSONArray(trimmed);
            }
        } catch (Exception ignored) {}
        return null;
    }

    private void requestObject(String method, String path, JSONObject body, Callback<JSONObject> cb) {
        executor.execute(() -> {
            HttpResult res = executeWithFailover(method, path, body);
            if (!res.ok) {
                postError(cb, res.error);
                return;
            }
            try {
                JSONObject obj = new JSONObject(res.body);
                if (obj.has("error") && !obj.isNull("error")) {
                    postError(cb, obj.optString("error"));
                } else {
                    postSuccess(cb, obj);
                }
            } catch (Exception e) {
                postError(cb, "El servidor respondió en formato inesperado (¿falta /api en la URL?).");
            }
        });
    }

    private void requestArray(String method, String path, JSONObject body, Callback<JSONArray> cb) {
        executor.execute(() -> {
            HttpResult res = executeWithFailover(method, path, body);
            if (!res.ok) {
                postError(cb, res.error);
                return;
            }
            try {
                String trimmed = res.body != null ? res.body.trim() : "[]";
                if (trimmed.startsWith("{")) {
                    JSONObject obj = new JSONObject(trimmed);
                    if (obj.has("error")) {
                        postError(cb, obj.optString("error"));
                        return;
                    }
                }
                JSONArray arr = new JSONArray(trimmed);
                postSuccess(cb, arr);
            } catch (Exception e) {
                postError(cb, "No se pudo interpretar la lista del servidor.");
            }
        });
    }

    private HttpResult executeWithFailover(String method, String path, JSONObject body) {
        String current = session.getBaseUrl();
        HttpResult res = executeHttp(current, method, path, body, 8000, 11000);
        if (res.networkFailure) {
            String discovered = discoverWorkingBaseUrl();
            if (discovered != null && !discovered.equals(current)) {
                session.setBaseUrl(discovered);
                return executeHttp(discovered, method, path, body, 8000, 11000);
            }
        }
        return res;
    }

    private String discoverWorkingBaseUrl() {
        Set<String> candidates = new LinkedHashSet<>();
        String saved = session.getBaseUrl();
        candidates.add(saved);
        candidates.add(SessionManager.DEFAULT_CLOUD_URL);
        if (SessionManager.isEmulator()) {
            candidates.add(SessionManager.DEFAULT_EMULATOR_URL);
            candidates.add(SessionManager.DEFAULT_EMULATOR_8000_URL);
        }
        candidates.add(SessionManager.DEFAULT_LOCALHOST_URL);
        candidates.add(SessionManager.DEFAULT_LOCALHOST_8000_URL);

        // Also try port swap (5000 <-> 8000) if user entered a LAN IP
        if (saved.contains(":5000/")) candidates.add(saved.replace(":5000/", ":8000/"));
        if (saved.endsWith(":5000/api")) candidates.add(saved.replace(":5000/api", ":8000/api"));
        if (saved.endsWith(":8000/api")) candidates.add(saved.replace(":8000/api", ":5000/api"));

        List<String> list = new ArrayList<>(candidates);
        for (String base : list) {
            int timeout = base.startsWith("https://") ? 6000 : 1800;
            if (probeSingle(base, timeout) != null) {
                return base;
            }
        }
        return null;
    }

    private HealthInfo probeSingle(String baseUrl, int timeoutMs) {
        HttpResult res = executeHttp(baseUrl, "GET", "/health", null, timeoutMs, timeoutMs);
        if (!res.ok || res.body == null) return null;
        try {
            JSONObject obj = new JSONObject(res.body);
            if (!obj.optBoolean("ok", false)) return null;
            HealthInfo info = new HealthInfo();
            info.baseUrl = baseUrl;
            info.engine = obj.optString("engine", "db");
            info.isPostgres = info.engine.toLowerCase(Locale.ROOT).contains("postgres");
            return info;
        } catch (Exception e) {
            return null;
        }
    }

    private static class HttpResult {
        boolean ok;
        boolean networkFailure;
        String body;
        String error;
    }

    private HttpResult executeHttp(String baseUrl, String method, String path, JSONObject body, int connectMs, int readMs) {
        HttpResult out = new HttpResult();
        HttpURLConnection conn = null;
        try {
            String fullUrl = baseUrl + path;
            URL url = new URL(fullUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod(method);
            conn.setConnectTimeout(connectMs);
            conn.setReadTimeout(readMs);
            conn.setRequestProperty("Accept", "application/json");
            if (body != null) {
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setDoOutput(true);
                byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(bytes);
                }
            }

            int code = conn.getResponseCode();
            InputStream stream = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            String raw = readAll(stream);
            if (code >= 200 && code < 300) {
                out.ok = true;
                out.body = raw;
            } else {
                out.ok = false;
                out.error = extractErrorMessage(raw, code);
            }
        } catch (Exception e) {
            out.ok = false;
            out.networkFailure = true;
            out.error = "No pudimos conectarnos con el servidor (" + baseUrl + "). Verificá que el backend esté encendido o tocá ⚙ para configurar la URL.";
        } finally {
            if (conn != null) conn.disconnect();
        }
        return out;
    }

    private String readAll(InputStream is) {
        if (is == null) return "";
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line);
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    private String extractErrorMessage(String raw, int code) {
        if (raw != null && !raw.trim().isEmpty()) {
            try {
                JSONObject obj = new JSONObject(raw);
                if (obj.has("error") && !obj.isNull("error")) {
                    return obj.optString("error");
                }
                if (obj.has("message") && !obj.isNull("message")) {
                    return obj.optString("message");
                }
            } catch (Exception ignored) {}
        }
        return "Error del servidor (HTTP " + code + ")";
    }

    private <T> void postSuccess(Callback<T> cb, T data) {
        if (cb != null) mainHandler.post(() -> cb.onSuccess(data));
    }

    private <T> void postError(Callback<T> cb, String message) {
        if (cb != null) mainHandler.post(() -> cb.onError(message));
    }

    private String encode(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (Exception e) {
            return s;
        }
    }
}
