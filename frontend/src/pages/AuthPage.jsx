import { useState } from "react";
import { useNavigate } from "react-router-dom";
import Panel from "../components/ui/Panel";
import { api } from "../lib/client";
import { useAuth } from "../context/AuthContext";

export default function AuthPage() {
  const navigate = useNavigate();
  const { auth, login } = useAuth();
  const [mode, setMode] = useState("login");
  const [error, setError] = useState("");
  const [loginForm, setLoginForm] = useState({ email: "admin@eventbrite.com", password: "admin123" });
  const [registerForm, setRegisterForm] = useState({
    email: "",
    password: "",
    firstName: "",
    lastName: "",
    phone: "",
    organizer: false,
    organizationName: ""
  });

  async function submitLogin(event) {
    event.preventDefault();
    try {
      const response = await api.auth.login(loginForm);
      login(response.data);
      navigate("/dashboard");
    } catch (submitError) {
      setError(submitError.message);
    }
  }

  async function submitRegister(event) {
    event.preventDefault();
    try {
      const response = await api.auth.register({
        ...registerForm,
        organizationName: registerForm.organizer ? registerForm.organizationName : null
      });
      login(response.data);
      navigate("/dashboard");
    } catch (submitError) {
      setError(submitError.message);
    }
  }

  return (
    <div className="auth-layout">
      <Panel
        className="auth-copy-panel"
        title="Compte, rôles et accès"
        subtitle="Connexion JWT, onboarding participant ou organisateur, puis redirection vers le cockpit adapté."
      >
        <div className="feature-list">
          <article>
            <strong>Participant</strong>
            <p>Réserve, suit ses paiements et scanne ses QR depuis son espace personnel.</p>
          </article>
          <article>
            <strong>Organisateur</strong>
            <p>Crée ses événements, pilote les tickets et supervise les check-ins.</p>
          </article>
          <article>
            <strong>Admin</strong>
            <p>Gère les comptes, surveille l’activité et intervient sur les opérations critiques.</p>
          </article>
        </div>
      </Panel>

      <Panel
        title={mode === "login" ? "Connexion" : "Créer un compte"}
        subtitle={auth ? "Une session est déjà ouverte. Tu peux te reconnecter avec un autre compte si besoin." : "Accès à la plateforme."}
        actions={(
          <div className="segmented">
            <button className={`segmented-btn ${mode === "login" ? "active" : ""}`} onClick={() => setMode("login")} type="button">Connexion</button>
            <button className={`segmented-btn ${mode === "register" ? "active" : ""}`} onClick={() => setMode("register")} type="button">Inscription</button>
          </div>
        )}
      >
        {mode === "login" ? (
          <form className="stack-form" onSubmit={submitLogin}>
            <input
              onChange={(event) => setLoginForm((current) => ({ ...current, email: event.target.value }))}
              placeholder="Email"
              type="email"
              value={loginForm.email}
            />
            <input
              onChange={(event) => setLoginForm((current) => ({ ...current, password: event.target.value }))}
              placeholder="Mot de passe"
              type="password"
              value={loginForm.password}
            />
            <button className="btn btn-primary" type="submit">Se connecter</button>
          </form>
        ) : (
          <form className="stack-form" onSubmit={submitRegister}>
            <div className="input-grid">
              <input onChange={(event) => setRegisterForm((current) => ({ ...current, firstName: event.target.value }))} placeholder="Prénom" value={registerForm.firstName} />
              <input onChange={(event) => setRegisterForm((current) => ({ ...current, lastName: event.target.value }))} placeholder="Nom" value={registerForm.lastName} />
            </div>
            <input onChange={(event) => setRegisterForm((current) => ({ ...current, email: event.target.value }))} placeholder="Email" type="email" value={registerForm.email} />
            <div className="input-grid">
              <input onChange={(event) => setRegisterForm((current) => ({ ...current, phone: event.target.value }))} placeholder="Téléphone" value={registerForm.phone} />
              <input onChange={(event) => setRegisterForm((current) => ({ ...current, password: event.target.value }))} placeholder="Mot de passe" type="password" value={registerForm.password} />
            </div>
            <label className="toggle-row">
              <span>Créer un compte organisateur</span>
              <input
                checked={registerForm.organizer}
                onChange={(event) => setRegisterForm((current) => ({ ...current, organizer: event.target.checked }))}
                type="checkbox"
              />
            </label>
            {registerForm.organizer ? (
              <input
                onChange={(event) => setRegisterForm((current) => ({ ...current, organizationName: event.target.value }))}
                placeholder="Nom de l’organisation"
                value={registerForm.organizationName}
              />
            ) : null}
            <button className="btn btn-primary" type="submit">Créer mon compte</button>
          </form>
        )}
        {error ? <p className="error-text">{error}</p> : null}
      </Panel>
    </div>
  );
}
