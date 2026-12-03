package com.autohub.mobile.model;

import org.json.JSONObject;

public class DashboardStats {
    public int totalVehiculos;
    public int totalTalleres;
    public int talleresPendientes;
    public int totalOrdenes;
    public int ordenesActivas;
    public int totalAsistencias;
    public int asistenciasActivas;
    public int totalUsuarios;
    public int totalRepuestos;
    public int repuestosBajoStock;

    public static DashboardStats fromJson(JSONObject o) {
        DashboardStats s = new DashboardStats();
        if (o == null) return s;
        s.totalVehiculos = o.optInt("total_vehiculos", 0);
        s.totalTalleres = o.optInt("total_talleres", 0);
        s.talleresPendientes = o.optInt("talleres_pendientes", 0);
        s.totalOrdenes = o.optInt("total_ordenes", 0);
        s.ordenesActivas = o.optInt("ordenes_activas", 0);
        s.totalAsistencias = o.optInt("total_asistencias", 0);
        s.asistenciasActivas = o.optInt("asistencias_activas", 0);
        s.totalUsuarios = o.optInt("total_usuarios", 0);
        s.totalRepuestos = o.optInt("total_repuestos", 0);
        s.repuestosBajoStock = o.optInt("repuestos_bajo_stock", 0);
        return s;
    }
}
