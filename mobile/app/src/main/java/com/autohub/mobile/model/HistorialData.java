package com.autohub.mobile.model;

import com.autohub.mobile.data.UiFormatters;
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
                    al.tipo = UiFormatters.safeStr(aObj, "tipo", "");
                    al.mensaje = UiFormatters.safeStr(aObj, "mensaje", "");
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
                item.id = UiFormatters.safeStr(tObj, "id", "");
                item.tipo = UiFormatters.safeStr(tObj, "tipo", "");
                item.titulo = UiFormatters.safeStr(tObj, "titulo", "");
                item.descripcion = UiFormatters.safeStr(tObj, "descripcion", "");
                item.fecha = UiFormatters.safeStr(tObj, "fecha", "");
                item.kilometraje = tObj.isNull("kilometraje") ? null : tObj.optInt("kilometraje");
                item.costo = tObj.optDouble("costo", 0.0);
                item.entidad = UiFormatters.safeStr(tObj, "entidad", "");
                item.estado = UiFormatters.safeStr(tObj, "estado", "");
                item.repuestos = UiFormatters.safeStr(tObj, "repuestos", null);
                item.mecanicoNombre = UiFormatters.safeStr(tObj, "mecanico_nombre", null);

                JSONObject dObj = tObj.optJSONObject("detalles");
                if (dObj != null) {
                    Detalles d = new Detalles();
                    d.codigoReferencia = UiFormatters.safeStr(dObj, "codigo_referencia", "");
                    d.tipoIntervencion = UiFormatters.safeStr(dObj, "tipo_intervencion", "");
                    d.mecanicoNombre = UiFormatters.safeStr(dObj, "mecanico_nombre", "");
                    d.mecanicoEmail = UiFormatters.safeStr(dObj, "mecanico_email", "");
                    d.mecanicoTelefono = UiFormatters.safeStr(dObj, "mecanico_telefono", "");
                    d.tallerNombre = UiFormatters.safeStr(dObj, "taller_nombre", "");
                    d.tallerDireccion = UiFormatters.safeStr(dObj, "taller_direccion", "");
                    d.tallerTelefono = UiFormatters.safeStr(dObj, "taller_telefono", "");
                    d.tallerCuit = UiFormatters.safeStr(dObj, "taller_cuit", "");
                    d.problemaReportado = UiFormatters.safeStr(dObj, "problema_reportado", "");
                    d.trabajoRealizado = UiFormatters.safeStr(dObj, "trabajo_realizado", "");
                    d.repuestosUsados = UiFormatters.safeStr(dObj, "repuestos_usados", "");
                    d.kilometraje = dObj.isNull("kilometraje") ? null : dObj.optInt("kilometraje");
                    d.proximoKilometraje = dObj.isNull("proximo_kilometraje") ? null : dObj.optInt("proximo_kilometraje");
                    d.costoManoObra = dObj.isNull("costo_mano_obra") ? null : dObj.optDouble("costo_mano_obra");
                    d.costoRepuestos = dObj.isNull("costo_repuestos") ? null : dObj.optDouble("costo_repuestos");
                    d.costoTotal = dObj.optDouble("costo_total", 0.0);
                    d.estado = UiFormatters.safeStr(dObj, "estado", "");
                    d.fechaIngreso = UiFormatters.safeStr(dObj, "fecha_ingreso", "");
                    d.fechaEstimada = UiFormatters.safeStr(dObj, "fecha_estimada", "");
                    d.fechaFinalizacion = UiFormatters.safeStr(dObj, "fecha_finalizacion", "");
                    item.detalles = d;
                }
                data.timeline.add(item);
            }
        }
        return data;
    }
}
