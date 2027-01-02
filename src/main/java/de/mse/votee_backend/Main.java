package de.mse.votee_backend;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;

import de.mse.votee_backend.abstimmungsverwaltung.application.AbstimmungEingabeValidator;
import de.mse.votee_backend.abstimmungsverwaltung.application.AbstimmungService;
import de.mse.votee_backend.abstimmungsverwaltung.application.BerechtigungsPruefung;
import de.mse.votee_backend.abstimmungsverwaltung.domain.repository.AbstimmungRepository;
import de.mse.votee_backend.abstimmungsverwaltung.infrastructure.DatenbankInitialisierung;
import de.mse.votee_backend.abstimmungsverwaltung.infrastructure.H2AbstimmungRepository;
import de.mse.votee_backend.abstimmungsverwaltung.interfaces.AbstimmungHttpService;
import de.mse.votee_backend.abstimmungsverwaltung.interfaces.AbstimmungUebersichtHttpService;
import de.mse.votee_backend.kontoverwaltung.application.AuthentifizierungsService;
import de.mse.votee_backend.kontoverwaltung.application.PasswortHasher;
import de.mse.votee_backend.kontoverwaltung.application.ZweiFaktorPruefung;
import de.mse.votee_backend.kontoverwaltung.domain.model.NutzerKonto;
import de.mse.votee_backend.kontoverwaltung.domain.model.Rolle;
import de.mse.votee_backend.kontoverwaltung.domain.repository.NutzerKontoRepository;
import de.mse.votee_backend.kontoverwaltung.infrastructure.FesterCodeZweiFaktorPruefung;
import de.mse.votee_backend.kontoverwaltung.infrastructure.KonfigurierteNutzerKonten;
import de.mse.votee_backend.kontoverwaltung.infrastructure.KontoBerechtigungsAdapter;
import de.mse.votee_backend.kontoverwaltung.infrastructure.Pbkdf2PasswortHasher;
import de.mse.votee_backend.kontoverwaltung.interfaces.AuthHttpService;
import de.mse.votee_backend.shared.interfaces.SessionStore;
import de.mse.votee_backend.shared.interfaces.StatischeDateienService;
import de.mse.votee_backend.shared.interfaces.Templates;
import io.helidon.config.Config;
import io.helidon.dbclient.DbClient;
import io.helidon.logging.common.LogConfig;
import io.helidon.service.registry.Services;
import io.helidon.webserver.WebServer;
import io.helidon.webserver.WebServerConfig;

public final class Main {

    private static final long STANDARD_SESSION_MINUTEN = 60L;

    private Main() {
    }

    public static void main(String[] args) {
        LogConfig.configureRuntime();

        Config config = Services.get(Config.class);

        WebServerConfig.Builder builder = WebServer.builder()
                .config(config.get("server"));
        setup(builder, config);
        WebServer server = builder.build().start();

        System.out.println("Votee backend runs at http://localhost:" + server.port() + "/");
    }

    static void setup(WebServerConfig.Builder server, Config config) {
        setup(server, config, Clock.systemDefaultZone());
    }

    public static void setup(WebServerConfig.Builder server, Config config, Clock clock) {
        final var dbClient = DbClient.create(config.get("db"));
        DatenbankInitialisierung.initialisiere(dbClient);

        final AbstimmungRepository abstimmungRepository = new H2AbstimmungRepository(dbClient);
        final PasswortHasher passwortHasher = new Pbkdf2PasswortHasher();
        final NutzerKontoRepository kontoRepository = baueKonten(config.get("votee.auth"), passwortHasher);
        final ZweiFaktorPruefung zweiFaktorPruefung = new FesterCodeZweiFaktorPruefung();

        final var authentifizierungsService =
                new AuthentifizierungsService(kontoRepository, passwortHasher, zweiFaktorPruefung);
        final BerechtigungsPruefung berechtigungsPruefung = new KontoBerechtigungsAdapter(kontoRepository);

        final long sessionMinuten = config.get("votee.auth.session-dauer-minuten")
                .asLong()
                .orElse(STANDARD_SESSION_MINUTEN);
        final var sessionDauer = Duration.ofMinutes(sessionMinuten);
        final var sessionStore = new SessionStore(clock, sessionDauer);

        final var abstimmungService =
                new AbstimmungService(
                        abstimmungRepository,
                        berechtigungsPruefung,
                        clock
                );
        final var validator = new AbstimmungEingabeValidator();
        final var templates = new Templates();

        server.routing(routing -> routing
                .register("/", new StatischeDateienService())
                .register("/", new AbstimmungUebersichtHttpService(templates, abstimmungService, sessionStore))
                .register("/", new AuthHttpService(
                        templates, authentifizierungsService, sessionStore, sessionDauer))
                .register("/", new AbstimmungHttpService(
                        templates, abstimmungService, validator, sessionStore)));
    }

    private static NutzerKontoRepository baueKonten(Config authConfig, PasswortHasher hasher) {
        final var konten = new ArrayList<NutzerKonto>();

        final var adminId = authConfig.get("admin.id").asString().orElse("admin-1");
        final var adminName = authConfig.get("admin.benutzername").asString().orElse("admin");
        final var adminPasswort = authConfig.get("admin.passwort").asString().orElse("admin-dev-password");

        konten.add(new NutzerKonto(adminId, adminName, hasher.hashe(adminPasswort), Rolle.ADMIN));

        final Config buergerConfig = authConfig.get("buerger");
        if (buergerConfig.exists()) {
            String buergerId = buergerConfig.get("id").asString().orElse("buerger-1");
            String buergerName = buergerConfig.get("benutzername").asString().orElse("buerger");
            String buergerPasswort = buergerConfig.get("passwort").asString().orElse("buerger-dev-password");
            konten.add(new NutzerKonto(buergerId, buergerName, hasher.hashe(buergerPasswort), Rolle.BUERGER));
        }

        return new KonfigurierteNutzerKonten(konten);
    }
}
