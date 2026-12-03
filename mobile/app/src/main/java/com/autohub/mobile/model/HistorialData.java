package com.autohub.mobile.model;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class HistorialData {
    public Vehiculo vehiculo;
    public List<TimelineItem> timeline = new ArrayList<>();
    public List<Alerta> alertas = new ArrayList<>();
    public int totalServicios;
    public int totalReparaciones;
    public int totalAsistencias;
    public double gastoTotalAcumulado;

    public static class Alerta {
        public String tipo;
        public String mensaje;
        public boolean urgente;
    }

    public static class TimelineItem {
        public String id;
        public String tipo;
        public String titulo;
        public String descripcion;
        public String fecha;
        public Integer kilometraje;
        public double costo;
        public String entidad;
        public String estado;
        public String repuestos;
        public String mecanicoNombre;
        public Detalles detalles;
    }

    public static class Detalles {
        public String codigoReferencia;
        public String tipoIntervencion;
        public String mecanicoNombre;
        public String mecanicoEmail;
        public String mecanicoTelefono;
        public String tallerNombre;
        public String tallerDireccion;
        public String tallerTelefono;
        public String tallerCuit;
        public String problemaReportado;
        public String trabajoRealizado;
        public String repuestosUsados;
        public Integer kilometraje;
        public Integer proximoKilometraje;
        public Double costoManoObra;
        public Double costoRepuestos;
        public double costoTotal;
        public String estado;
        public String fechaIngreso;
        public String fechaEstimada;
        public String fechaFinalizacion;
    }

    public static HistorialData fromJson(JSONObject o) {
        if (o == null) return null;
        HistorialData data = new HistorialData();
        data.vehiculo = Vehiculo.fromJson(o.optJSONObject("vehiculo"));

        JSONObject resumen = o.optJSONObject("resumen");
        if (resumen != null) {
            data.totalServicios = resumen.optInt("total_servicios", 0);
            data.totalReparaciones = resumen.optInt("total_reparaciones", 0);
            data.totalAsistencias = resumen.optInt("total_asistencias", 0);
            data.gastoTotalAcumulado = resumen.optDouble("gasto_total_acumulado", 0.0);
        }

        JSONArray alArr = o.optJSONArray("alertas");
        if (alArr != null) {
            for (int i = 0; i < alArr.length(); i++) {
                JSONObject aObj = alArr.optJSONObject(i);
                if (aObj != null) {
                    Alerta al = new Alerta();
                    al.tipo = aObj.optString("tipo", "");
                    al.mensaje = aObj.optString("mensaje", "");
                    al.urgente = aObj.optBoolean("urgente", false);
                    data.alertas.add(al);
                }
            }
        }

        JSONArray tlArr = o.optJSONArray("timeline");
        if (tlArr != null) {
            for (int i = 0; i < tlArr.length(); i++) {
                JSONObject tObj = tlArr.optJSONObject(i);
                if (tObj == null) continue;
                TimelineItem item = new TimelineItem();
                item.id = tObj.optString("id", "");
                item.tipo = tObj.optString("tipo", "");
                item.titulo = tObj.optString("titulo", "");
                item.descripcion = tObj.optString("descripcion", "");
                item.fecha = tObj.optString("fecha", "");
                item.kilometraje = tObj.isNull("kilometraje") ? null : tObj.optInt("kilometraje");
                item.costo = tObj.optDouble("costo", 0.0);
                item.entidad = tObj.optString("entidad", "");
                item.estado = tObj.optString("estado", "");
                item.repuestos = tObj.isNull("repuestos") ? null : tObj.optString("repuestos", null);
                item.mecanicoNombre = tObj.isNull("mecanico_nombre") ? null : tObj.optString("mecanico_nombre", null);

                JSONObject dObj = tObj.optJSONObject("detalles");
                if (dObj != null) {
                    Detalles d = new Detalles();
                    d.codigoReferencia = dObj.optString("codigo_referencia", "");
                    d.tipoIntervencion = dObj.optString("tipo_intervencion", "");
                    d.mecanicoNombre = dObj.optString("mecanico_nombre", "");
                    d.mecanicoEmail = dObj.isNull("mecanico_email") ? "" : dObj.optString("mecanico_email", "");
                    d.mecanicoTelefono = dObj.isNull("mecanico_telefono") ? "" : dObj.optString("mecanico_telefono", "");
                    d.tallerNombre = dObj.optString("taller_nombre", "");
                    d.tallerDireccion = dObj.isNull("taller_direccion") ? "" : dObj.optString("taller_direccion", "");
                    d.tallerTelefono = dObj.isNull("taller_telefono") ? "" : dObj.optString("taller_telefono", "");
                    d.tallerCuit = dObj.isNull("taller_cuit") ? "" : dObj.optString("taller_cuit", "");
                    d.problemaReportado = dObj.optString("problema_reportado", "");
                    d.trabajoRealizado = dObj.optString("trabajo_realizado", "");
                    d.repuestosUsados = dObj.optString("repuestos_usados", "");
                    d.kilometraje = dObj.isNull("kilometraje") ? null : dObj.optInt("kilometraje");
                    d.proximoKilometraje = dObj.isNull("proximo_kilometraje") ? null : dObj.optInt("proximo_kilometraje");
                    d.costoManoObra = dObj.isNull("costo_mano_obra") ? null : dObj.optDouble("costo_mano_obra");
                    d.costoRepuestos = dObj.isNull("costo_repuestos") ? null : dObj.optDouble("costo_repuestos");
                    d.costoTotal = dObj.optDouble("costo_total", 0.0);
                    d.estado = dObj.optString("estado", "");
                    d.fechaIngreso = dObj.optString("fecha_ingreso", "");
                    d.fechaEstimada = dObj.isNull("fecha_estimada") ? "" : dObj.optString("fecha_estimada", "");
                    d.fechaFinalizacion = dObj.isNull("fecha_finalizacion") ? "" : dObj.optString("fecha_finalizacion", "");
                    item.detalles = d;
                }
                data.timeline.add(item);
            }
        }
        return data;
    }
}
