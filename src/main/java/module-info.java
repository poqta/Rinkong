module ni.edu.uam.rinkong {

    requires javafx.controls;
    requires javafx.fxml;
    requires jakarta.persistence;
    requires org.hibernate.orm.core;
    requires java.naming;
    requires jasperreports;
    requires java.desktop;

    opens ni.edu.uam.rinkong to javafx.fxml;
    opens ni.edu.uam.rinkong.controller to javafx.fxml;
    opens ni.edu.uam.rinkong.model to org.hibernate.orm.core, javafx.base;
    // JasperReports lee las filas del reporte por reflexión (getters)
    opens ni.edu.uam.rinkong.reporte;

    exports ni.edu.uam.rinkong;
    exports ni.edu.uam.rinkong.model;
    exports ni.edu.uam.rinkong.service;
}
