package hospital;

import hospital.auth.AccountService;
import hospital.auth.Session;
import hospital.ui.Navigator;
import javafx.application.Application;
import javafx.stage.Stage;

public final class HospitalApp extends Application {
    @Override
    public void start(Stage stage) {
        Session session = new Session();
        AccountService accounts = new AccountService(session);
        Navigator navigation = new Navigator(stage, session, accounts);
        navigation.showLogin();
        stage.setMinWidth(760);
        stage.setMinHeight(450);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
