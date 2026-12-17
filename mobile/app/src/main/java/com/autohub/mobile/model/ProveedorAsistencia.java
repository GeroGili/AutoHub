package com.autohub.mobile.model;

import com.autohub.mobile.data.UiFormatters;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class ProveedorAsistencia {
    public int id;
    public String nombre;
    public String telefono;
    public String email;
    public Integer rubroId;
    public String rubroNombre;
    public String tiposServicio;
    public String coberturaZona;
    public String estado;
    public double latitud;
    public double longitud;
    public double calificacionPromedio;
    public int unidadesDisponibles;
    public User adminUsuario;

    public static ProveedorAsistencia fromJson(JSONObject o) {
        ProveedorAsistencia p = new ProveedorAsistencia();
        p.id = o.optInt("id", 0);
        p.nombre = UiFormatters.safeStr(o, "nombre", "");
        p.telefono = UiFormatters.safeStr(o, "telefono", "");
        p.email = UiFormatters.safeStr(o, "email", "");
        p.rubroId = o.isNull("rubro_id") ? null : o.optInt("rubro_id");
        p.rubroNombre = UiFormatters.safeStr(o, "rubro_nombre", "");
        p.tiposServicio = UiFormatters.safeStr(o, "tipos_servicio", "");
        p.coberturaZona = UiFormatters.safeStr(o, "cobertura_zona", "");
        p.estado = UiFormatters.safeStr(o, "estado", "disponible");
        p.latitud = o.optDouble("latitud", -34.6080);
        p.longitud = o.optDouble("longitud", -58.3750);
        p.calificacionPromedio = o.optDouble("calificacion_promedio", 4.9);
        p.unidadesDisponibles = o.optInt("unidades_disponibles", 4);
        if (!o.isNull("admin_usuario")) {
            p.adminUsuario = User.fromJson(o.optJSONObject("admin_usuario"));
        }
        return p;
    }

    public static List<ProveedorAsistencia> listFromJson(JSONArray arr) {
        List<ProveedorAsistencia> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) list.add(fromJson(o));
        }
        return list;
    }
}
