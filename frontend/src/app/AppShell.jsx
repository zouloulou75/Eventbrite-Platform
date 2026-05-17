import { NavLink, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import { useMemo, useState } from "react";
import { Compass, LayoutDashboard, Paintbrush, User, LogOut, Menu, X } from "lucide-react";

export default function AppShell({ children }) {
  const { auth, profile, logout, hasRole, booting } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [menuOpen, setMenuOpen] = useState(false);

  const links = useMemo(() => {
    const base = [
      { to: "/", label: "Explorer", icon: Compass },
      { to: "/dashboard", label: "Dashboard", icon: LayoutDashboard, auth: true }
    ];

    if (hasRole("ROLE_ORGANIZER") || hasRole("ROLE_ADMIN")) {
      base.push({ to: "/studio", label: "Studio", icon: Paintbrush, auth: true });
    }

    return base;
  }, [hasRole]);

  const isAuthPage = location.pathname === "/auth";

  return (
    <div className="platform-shell">
      <div className="platform-backdrop platform-backdrop-a" />
      <div className="platform-backdrop platform-backdrop-b" />

      <header className="site-header">
        <div className="brand-lockup" onClick={() => navigate("/")} role="button" tabIndex={0}>
          <span className="brand-mark">E</span>
          <div>
            <span className="eyebrow">Eventbrite Platform</span>
            <strong>Live experiences</strong>
          </div>
        </div>

        <nav className={`site-nav ${menuOpen ? "open" : ""}`}>
          {links.map((link) => (
            <NavLink
              key={link.to}
              className={({ isActive }) => `site-link ${isActive ? "active" : ""}`}
              to={link.to}
              onClick={() => setMenuOpen(false)}
            >
              <link.icon size={16} strokeWidth={2.2} />
              {link.label}
            </NavLink>
          ))}
        </nav>

        <div className="site-account">
          {booting ? (
            <div className="account-pill muted-pill">Chargement…</div>
          ) : auth ? (
            <>
              <div className="account-pill">
                <span className="identity-avatar small">
                  {profile?.firstName?.[0] || auth.firstName?.[0] || "E"}
                </span>
                <div>
                  <strong>{profile ? `${profile.firstName} ${profile.lastName}` : `${auth.firstName} ${auth.lastName}`}</strong>
                  <span>{auth.email}</span>
                </div>
              </div>
              <button
                className="btn btn-secondary inline icon-btn"
                type="button"
                onClick={() => {
                  logout();
                  navigate("/");
                }}
                title="Déconnexion"
              >
                <LogOut size={16} />
              </button>
            </>
          ) : !isAuthPage ? (
            <button className="btn btn-primary inline icon-btn" type="button" onClick={() => navigate("/auth")}>
              <User size={16} />
              Connexion
            </button>
          ) : null}

          <button
            type="button"
            className="mobile-menu-btn"
            onClick={() => setMenuOpen((v) => !v)}
            aria-label="Menu"
          >
            {menuOpen ? <X size={20} /> : <Menu size={20} />}
          </button>
        </div>
      </header>

      <main className="platform-main">
        <section className="page-intro">
          <div>
            <span className="eyebrow">{pageEyebrow(location.pathname)}</span>
            <h2>{pageTitle(location.pathname)}</h2>
          </div>
        </section>

        <div className="page-stage">{children}</div>
      </main>
    </div>
  );
}

function pageEyebrow(pathname) {
  if (pathname.startsWith("/events/")) return "Événement";
  if (pathname === "/dashboard") return "Participant";
  if (pathname === "/studio") return "Organisateur";
  if (pathname === "/auth") return "Accès";
  return "Découverte";
}

function pageTitle(pathname) {
  if (pathname.startsWith("/events/")) return "Détail événement";
  if (pathname === "/dashboard") return "Espace utilisateur";
  if (pathname === "/studio") return "Studio organisateur";
  if (pathname === "/auth") return "Compte et accès";
  return "Plateforme événementielle";
}
