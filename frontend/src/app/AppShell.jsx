import { NavLink, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { useMemo } from "react";

export default function AppShell({ children }) {
  const { auth, profile, logout, hasRole, booting } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const links = useMemo(() => {
    const base = [
      { to: "/", label: "Explorer" },
      { to: "/dashboard", label: "Dashboard", auth: true }
    ];

    if (hasRole("ROLE_ORGANIZER") || hasRole("ROLE_ADMIN")) {
      base.push({ to: "/studio", label: "Studio", auth: true });
    }

    base.push({ to: "/auth", label: auth ? "Compte" : "Connexion" });
    return base;
  }, [auth, hasRole]);

  return (
    <div className="platform-shell">
      <div className="platform-backdrop platform-backdrop-a" />
      <div className="platform-backdrop platform-backdrop-b" />

      <header className="site-header">
        <div className="brand-lockup" onClick={() => navigate("/")} role="button" tabIndex={0}>
          <span className="brand-mark">E</span>
          <div>
            <span className="eyebrow">Eventbrite Platform</span>
            <strong>Live experiences, minus the friction.</strong>
          </div>
        </div>

        <nav className="site-nav">
          {links.map((link) => (
            <NavLink
              key={link.to}
              className={({ isActive }) => `site-link ${isActive ? "active" : ""}`}
              to={link.to}
            >
              {link.label}
            </NavLink>
          ))}
        </nav>

        <div className="site-account">
          {booting ? (
            <div className="account-pill muted-pill">Chargement...</div>
          ) : auth ? (
            <>
              <div className="account-pill">
                <span className="identity-avatar small">{profile?.firstName?.[0] || auth.firstName?.[0] || "E"}</span>
                <div>
                  <strong>{profile ? `${profile.firstName} ${profile.lastName}` : `${auth.firstName} ${auth.lastName}`}</strong>
                  <span>{auth.email}</span>
                </div>
              </div>
              <button
                className="btn btn-secondary inline"
                type="button"
                onClick={() => {
                  logout();
                  navigate("/");
                }}
              >
                Déconnexion
              </button>
            </>
          ) : (
            <button className="btn btn-primary inline" type="button" onClick={() => navigate("/auth")}>
              Connexion
            </button>
          )}
        </div>
      </header>

      <main className="platform-main">
        <section className="page-intro">
          <div>
            <span className="eyebrow">Application</span>
            <h2>{pageTitle(location.pathname)}</h2>
          </div>
          <div className="intro-meta">
            <span className="badge-pill">Spring Boot API</span>
            <span className="badge-pill">JWT Secure</span>
            <span className="badge-pill">React SPA</span>
          </div>
        </section>

        {auth ? (
          <section className="live-strip">
            <div className="live-strip-copy">
              <strong>{profile?.organizer?.organizationName || "Compte connecté"}</strong>
              <span>{(auth.roles || []).map((role) => role.replace("ROLE_", "")).join(" · ")}</span>
            </div>
            <div className="chip-row">
              {(auth.roles || []).map((role) => (
                <span key={role} className="chip">{role.replace("ROLE_", "")}</span>
              ))}
            </div>
          </section>
        ) : null}

        <div className="page-stage">{children}</div>
      </main>
    </div>
  );
}

function pageTitle(pathname) {
  if (pathname.startsWith("/events/")) {
    return "Détail événement";
  }
  if (pathname === "/dashboard") {
    return "Espace utilisateur";
  }
  if (pathname === "/studio") {
    return "Studio organisateur";
  }
  if (pathname === "/auth") {
    return "Compte et accès";
  }
  return "Plateforme événementielle";
}
