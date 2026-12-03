package com.autohub.mobile.model;

import com.autohub.mobile.data.UiFormatters;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class OrdenTrabajo {
    public int id;
    public String numeroOrden;
    public int vehiculoId;
    public String vehiculoInfo;
    public String propietarioNombre;
    public String propietarioTelefono;
    public int tallerId;
    public String tallerNombre;
    public Integer mecanicoId;
    public String mecanicoNombre;
    public String descripcionProblema;
    public String diagnostico;
    public String estado;
    public double costoManoObra;
    public double costoRepuestos;
    public double costoTotal;
    public String repuestosUsados;
    public String fechaIngreso;
    public String fechaEstimada;
    public String fechaFinalizacion;

    public static OrdenTrabajo fromJson(JSONObject o) {
        OrdenTrabajo ot = new OrdenTrabajo();
        ot.id = o.optInt("id", 0);
        ot.numeroOrden = UiFormatters.safeStr(o, "numero_orden", "");
        ot.vehiculoId = o.optInt("vehiculo_id", 0);
        ot.vehiculoInfo = UiFormatters.safeStr(o, "vehiculo_info", "");
        ot.propietarioNombre = UiFormatters.safeStr(o, "propietario_nombre", "N/A");
        ot.propietarioTelefono = UiFormatters.safeStr(o, "propietario_telefono", "");
        ot.tallerId = o.optInt("taller_id", 0);
        ot.tallerNombre = UiFormatters.safeStr(o, "taller_nombre", "Taller");
        ot.mecanicoId = o.isNull("mecanico_id") ? null : o.optInt("mecanico_id");
        ot.mecanicoNombre = UiFormatters.safeStr(o, "mecanico_nombre", "Sin asignar");
        ot.descripcionProblema = UiFormatters.safeStr(o, "descripcion_problema", "");
        ot.diagnostico = UiFormatters.safeStr(o, "diagnostico", "");
        ot.estado = UiFormatters.safeStr(o, "estado", "Ingresado");
        ot.costoManoObra = o.optDouble("costo_mano_obra", 0.0);
        ot.costoRepuestos = o.optDouble("costo_repuestos", 0.0);
        ot.costoTotal = o.optDouble("costo_total", 0.0);
        ot.repuestosUsados = UiFormatters.safeStr(o, "repuestos_usados", "");
        ot.fechaIngreso = UiFormatters.safeStr(o, "fecha_ingreso", "");
        ot.fechaEstimada = UiFormatters.safeStr(o, "fecha_estimada", "");
        ot.fechaFinalizacion = UiFormatters.safeStr(o, "fecha_finalizacion", "");
        return ot;
    }

    public static List<OrdenTrabajo> listFromJson(JSONArray arr) {
        List<OrdenTrabajo> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) list.add(fromJson(o));
        }
        return list;
    }
}
