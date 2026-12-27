module com.mycompany.server {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.apache.derby.engine;

    opens com.mycompany.server to javafx.fxml;
    exports com.mycompany.server;
}
