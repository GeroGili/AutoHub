package com.autohub.mobile.model;

import com.autohub.mobile.data.UiFormatters;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class Taller {
    public int id;
    public String nombre;
    public String direccion;
    public String telefono;
    public String email;
    public String cuit;
    public Integer rubroId;
    public String rubroNombre;
    public String especialidad;
    public String estado;
    public double calificacionPromedio;
    public int totalCalificaciones;
    public String horarioAtencion;
    public double latitud;
    public double longitud;
    public User adminUsuario;

    public static Taller fromJson(JSONObject o) {
        Taller t = new Taller();
        t.id = o.optInt("id", 0);
        t.nombre = UiFormatters.safeStr(o, "nombre", "");
        t.direccion = UiFormatters.safeStr(o, "direccion", "");
        t.telefono = UiFormatters.safeStr(o, "telefono", "");
        t.email = UiFormatters.safeStr(o, "email", "");
        t.cuit = UiFormatters.safeStr(o, "cuit", "");
        t.rubroId = o.isNull("rubro_id") ? null : o.optInt("rubro_id");
        t.rubroNombre = UiFormatters.safeStr(o, "rubro_nombre", "");
        t.especialidad = UiFormatters.safeStr(o, "especialidad", "Mecánica Integral");
        t.estado = UiFormatters.safeStr(o, "estado", "aprobado");
        t.calificacionPromedio = o.optDouble("calificacion_promedio", 4.8);
        t.totalCalificaciones = o.optInt("total_calificaciones", 0);
        t.horarioAtencion = UiFormatters.safeStr(o, "horario_atencion", "");
        t.latitud = o.optDouble("latitud", -34.6037);
        t.longitud = o.optDouble("longitud", -58.3816);
        if (!o.isNull("admin_usuario")) {
            t.adminUsuario = User.fromJson(o.optJSONObject("admin_usuario"));
        }
        return t;
    }

    public static List<Taller> listFromJson(JSONArray arr) {
        List<Taller> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) list.add(fromJson(o));
        }
        return list;
    }
}
