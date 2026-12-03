package com.autohub.mobile.model;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class SolicitudAsistencia implements Serializable {
    public int id;
    public int vehiculoId;
    public String vehiculoInfo;
    public int usuarioId;
    public String usuarioNombre;
    public Integer proveedorId;
    public String proveedorNombre;
    public String proveedorTelefono;
    public String tipoAsistencia;
    public String descripcion;
    public String direccionIncidente;
    public double latitud;
    public double longitud;
    public String estado;
    public String telefonoContacto;
    public int tiempoEstimadoMin;
    public String fechaSolicitud;
    public String fechaCierre;
    public Double origenLatitud;
    public Double origenLongitud;
    public Integer segundosEnCamino;
    public int duracionTotalSeg;

    public static SolicitudAsistencia fromJson(JSONObject o) {
        SolicitudAsistencia a = new SolicitudAsistencia();
        a.id = o.optInt("id", 0);
        a.vehiculoId = o.optInt("vehiculo_id", 0);
        a.vehiculoInfo = o.optString("vehiculo_info", "");
        a.usuarioId = o.optInt("usuario_id", 0);
        a.usuarioNombre = o.optString("usuario_nombre", "Conductor");
        a.proveedorId = o.isNull("proveedor_id") ? null : o.optInt("proveedor_id");
        a.proveedorNombre = o.optString("proveedor_nombre", "Buscando auxilio cercano...");
        a.proveedorTelefono = o.isNull("proveedor_telefono") ? null : o.optString("proveedor_telefono", null);
        a.tipoAsistencia = o.optString("tipo_asistencia", "Grúa");
        a.descripcion = o.isNull("descripcion") ? "" : o.optString("descripcion", "");
        a.direccionIncidente = o.optString("direccion_incidente", "");
        a.latitud = o.optDouble("latitud", -34.6037);
        a.longitud = o.optDouble("longitud", -58.3816);
        a.estado = o.optString("estado", "solicitada");
        a.telefonoContacto = o.optString("telefono_contacto", "");
        a.tiempoEstimadoMin = o.optInt("tiempo_estimado_min", 25);
        a.fechaSolicitud = o.optString("fecha_solicitud", "");
        a.fechaCierre = o.isNull("fecha_cierre") ? "" : o.optString("fecha_cierre", "");

        JSONObject seg = o.optJSONObject("seguimiento");
        if (seg != null) {
            a.origenLatitud = seg.isNull("origen_latitud") ? null : seg.optDouble("origen_latitud");
            a.origenLongitud = seg.isNull("origen_longitud") ? null : seg.optDouble("origen_longitud");
            a.segundosEnCamino = seg.isNull("segundos_en_camino") ? null : seg.optInt("segundos_en_camino");
            a.duracionTotalSeg = seg.optInt("duracion_total_seg", a.tiempoEstimadoMin * 60);
        } else {
            a.duracionTotalSeg = a.tiempoEstimadoMin * 60;
        }
        return a;
    }

    public static List<SolicitudAsistencia> listFromJson(JSONArray arr) {
        List<SolicitudAsistencia> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) list.add(fromJson(o));
        }
        return list;
    }

    public boolean isActiva() {
        return "solicitada".equals(estado)
                || "asignada".equals(estado)
                || "en_camino".equals(estado)
                || "en_lugar".equals(estado);
    }
}
