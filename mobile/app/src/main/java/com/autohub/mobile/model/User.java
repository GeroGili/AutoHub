package com.autohub.mobile.model;

import org.json.JSONObject;

public class User {
    public int id;
    public String username;
    public String nombreCompleto;
    public String email;
    public String telefono;
    public String rol;
    public Integer tallerId;
    public Integer proveedorId;
    public String fechaCreacion;

    public static User fromJson(JSONObject o) {
        if (o == null) return null;
        User u = new User();
        u.id = o.optInt("id", 0);
        u.username = o.optString("username", "");
        u.nombreCompleto = o.optString("nombre_completo", "");
        u.email = o.optString("email", "");
        u.telefono = o.isNull("telefono") ? "" : o.optString("telefono", "");
        u.rol = o.optString("rol", "propietario");
        u.tallerId = o.isNull("taller_id") ? null : o.optInt("taller_id");
        u.proveedorId = o.isNull("proveedor_id") ? null : o.optInt("proveedor_id");
        u.fechaCreacion = o.isNull("fecha_creacion") ? "" : o.optString("fecha_creacion", "");
        return u;
    }

    public JSONObject toJson() {
        JSONObject o = new JSONObject();
        try {
            o.put("id", id);
            o.put("username", username);
            o.put("nombre_completo", nombreCompleto);
            o.put("email", email);
            o.put("telefono", telefono);
            o.put("rol", rol);
            if (tallerId != null) o.put("taller_id", tallerId);
            if (proveedorId != null) o.put("proveedor_id", proveedorId);
            o.put("fecha_creacion", fechaCreacion);
        } catch (Exception ignored) {
        }
        return o;
    }

    public String normalizedRole() {
        if ("provedor_asistencia".equals(rol) || "proveedor_asistencia".equals(rol)) {
            return "asistencia";
        }
        return rol != null ? rol : "propietario";
    }
}
