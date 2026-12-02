module ni.edu.uam.rinkong {

    requires javafx.controls;
    requires javafx.fxml;
    requires jakarta.persistence;
    requires org.hibernate.orm.core;
    requires java.naming;
    requires jasperreports;
    requires java.desktop;
    // Recordar la preferencia de modo oscuro
    requires java.prefs;
    // Servicio web de Supabase: peticiones HTTP + JSON
    requires java.net.http;
    requires com.fasterxml.jackson.databind;

    opens ni.edu.uam.rinkong to javafx.fxml;
    opens ni.edu.uam.rinkong.controller to javafx.fxml;
    opens ni.edu.uam.rinkong.model to org.hibernate.orm.core, javafx.base;
    // JasperReports lee las filas del reporte por reflexión (getters)
    opens ni.edu.uam.rinkong.reporte;

    exports ni.edu.uam.rinkong;
    exports ni.edu.uam.rinkong.model;
    exports ni.edu.uam.rinkong.service;
    // Componentes propios (SelectorHora se usa desde FXML)
    exports ni.edu.uam.rinkong.componentes;
}
