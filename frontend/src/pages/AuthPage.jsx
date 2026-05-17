import { useState } from "react";
import { useNavigate } from "react-router-dom";
import Panel from "../components/ui/Panel";
import { api } from "../lib/client";
import { useAuth } from "../context/AuthContext";
import { Users, Paintbrush, ShieldCheck, Mail, Lock, UserPlus, Building2 } from "lucide-react";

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
        subtitle="Connexion sécurisée, onboarding participant ou organisateur."
      >
        <div className="feature-list">
          <article>
            <Users size={22} strokeWidth={2.2} style={{ marginBottom: 8, color: "var(--accent)" }} />
            <strong>Participant</strong>
            <p>Réserve, suit ses paiements et scanne ses QR depuis son espace personnel.</p>
          </article>
          <article>
            <Paintbrush size={22} strokeWidth={2.2} style={{ marginBottom: 8, color: "var(--accent)" }} />
            <strong>Organisateur</strong>
            <p>Crée ses événements, pilote les tickets et supervise les check-ins.</p>
          </article>
          <article>
            <ShieldCheck size={22} strokeWidth={2.2} style={{ marginBottom: 8, color: "var(--accent)" }} />
            <strong>Admin</strong>
            <p>Gère les comptes, surveille l’activité et intervient sur les opérations critiques.</p>
          </article>
        </div>
      </Panel>

      <Panel
        title={mode === "login" ? "Connexion" : "Créer un compte"}
        subtitle={auth ? "Une session est déjà ouverte." : "Accès à la plateforme."}
        actions={(
          <div className="segmented">
            <button className={`segmented-btn ${mode === "login" ? "active" : ""}`} onClick={() => setMode("login")} type="button">Connexion</button>
            <button className={`segmented-btn ${mode === "register" ? "active" : ""}`} onClick={() => setMode("register")} type="button">Inscription</button>
          </div>
        )}
      >
        {mode === "login" ? (
          <form className="stack-form" onSubmit={submitLogin}>
            <div>
              <label className="field-label">Email</label>
              <input
                onChange={(event) => setLoginForm((current) => ({ ...current, email: event.target.value }))}
                placeholder="Email"
                type="email"
                value={loginForm.email}
              />
            </div>
            <div>
              <label className="field-label">Mot de passe</label>
              <input
                onChange={(event) => setLoginForm((current) => ({ ...current, password: event.target.value }))}
                placeholder="Mot de passe"
                type="password"
                value={loginForm.password}
              />
            </div>
            <button className="btn btn-primary icon-btn" type="submit">
              <Mail size={16} /> Se connecter
            </button>
          </form>
        ) : (
          <form className="stack-form" onSubmit={submitRegister}>
            <div className="input-grid">
              <div>
                <label className="field-label">Prénom</label>
                <input onChange={(event) => setRegisterForm((current) => ({ ...current, firstName: event.target.value }))} placeholder="Prénom" value={registerForm.firstName} />
              </div>
              <div>
                <label className="field-label">Nom</label>
                <input onChange={(event) => setRegisterForm((current) => ({ ...current, lastName: event.target.value }))} placeholder="Nom" value={registerForm.lastName} />
              </div>
            </div>
            <div>
              <label className="field-label">Email</label>
              <input onChange={(event) => setRegisterForm((current) => ({ ...current, email: event.target.value }))} placeholder="Email" type="email" value={registerForm.email} />
            </div>
            <div className="input-grid">
              <div>
                <label className="field-label">Téléphone</label>
                <input onChange={(event) => setRegisterForm((current) => ({ ...current, phone: event.target.value }))} placeholder="Téléphone" value={registerForm.phone} />
              </div>
              <div>
                <label className="field-label">Mot de passe</label>
                <input onChange={(event) => setRegisterForm((current) => ({ ...current, password: event.target.value }))} placeholder="Mot de passe" type="password" value={registerForm.password} />
              </div>
            </div>
            <label className="toggle-row">
              <span><Building2 size={15} style={{ verticalAlign: "middle", marginRight: 6 }} />Créer un compte organisateur</span>
              <input
                checked={registerForm.organizer}
                onChange={(event) => setRegisterForm((current) => ({ ...current, organizer: event.target.checked }))}
                type="checkbox"
              />
            </label>
            {registerForm.organizer ? (
              <div>
                <label className="field-label">Nom de l’organisation</label>
                <input
                  onChange={(event) => setRegisterForm((current) => ({ ...current, organizationName: event.target.value }))}
                  placeholder="Nom de l’organisation"
                  value={registerForm.organizationName}
                />
              </div>
            ) : null}
            <button className="btn btn-primary icon-btn" type="submit">
              <UserPlus size={16} /> Créer mon compte
            </button>
          </form>
        )}
        {error ? <p className="error-text">{error}</p> : null}
      </Panel>
    </div>
  );
}
