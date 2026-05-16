# Eventbrite-Platform — Backend

Guide rapide pour tester le backend localement.

Prérequis
- Java 21
- Maven 3.9+
- PostgreSQL 14+ (optionnel: utiliser H2 via le profil `dev`)

Cloner le repo
```bash
git clone https://github.com/zouloulou75/Eventbrite-Platform.git
cd Eventbrite-Platform
```

Postgres (si vous voulez utiliser Postgres)
```bash
sudo -u postgres psql
# dans psql
ALTER USER postgres WITH PASSWORD 'postgres';
CREATE DATABASE eventbrite_db;
\q
```

Configurer
- Le fichier principal de config est `src/main/resources/application.yml` (par défaut configuré pour Postgres et `server.port: 8080`).
- Un profil de développement est disponible: `src/main/resources/application-dev.yml` (utilise H2 mémoire).

Builder et lancer
- Utiliser Postgres (si configuré correctement):
```bash
mvn clean package
mvn spring-boot:run
# ou
java -jar target/eventbrite-0.0.1-SNAPSHOT.jar
```

- Utiliser H2 (si vous n'avez pas Postgres) — démarre avec profil `dev` :
```bash
mvn -DskipTests package
java -jar target/eventbrite-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
```

Vérifier
- UI servie: `http://localhost:8080/` (si port 8080)
- Swagger: `http://localhost:8080/swagger-ui/index.html`

Compte admin de test
- email: `admin@eventbrite.com`
- mot de passe: `admin123`

Remarques
- J'ai ajouté `application-dev.yml` (H2) pour pouvoir lancer l'app sans Postgres.
- `pom.xml` inclut `h2` en runtime pour le profil `dev`.

Si tu veux que je :
- restaure définitivement Postgres par défaut et supprime H2, ou
- ajoute un `application-local.yml` + instructions plus détaillées,
fais-moi signe et je l'ajoute.