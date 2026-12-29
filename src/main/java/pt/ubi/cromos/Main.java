/*
 * G18 — Programação Orientada a Objetos — 2026/2027
 * Tema T06: Os meus cromos
 * 51455 – Pedro Oliveira
 * 51829 – Francisco Branco
 * 55848 – Tomás Marques
 */
package pt.ubi.cromos;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Ponto de entrada da aplicação. Carrega a janela principal a partir do FXML e aplica a folha de estilos. */
public class Main extends Application {
    private Controlador controlador;

    @Override public void start(Stage palco) throws Exception {
        FXMLLoader loader=new FXMLLoader(Main.class.getResource("principal.fxml"));
        Parent raiz=loader.load();
        controlador=loader.getController();
        Scene cena=new Scene(raiz,1180,780);
        cena.getStylesheets().add(Main.class.getResource("estilo.css").toExternalForm());
        palco.setTitle("G18 · Os meus cromos"); 
        palco.setMinWidth(980); 
        palco.setMinHeight(680);
        palco.setScene(cena); 
        palco.show();
    }
    
    @Override public void stop() throws Exception {
        if (controlador != null) controlador.fecharSessao();
    }

    public static void main(String[] args) { launch(args); }
}
